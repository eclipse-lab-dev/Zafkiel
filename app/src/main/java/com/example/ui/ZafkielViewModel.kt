package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CsvExporter
import com.example.data.local.AppRoles
import com.example.data.local.MegaOfferCoinEntity
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.local.WithdrawalSources
import com.example.data.local.WithdrawalStatuses
import com.example.data.local.ZafkielDatabase
import com.example.data.local.ZafkielPrefsState
import com.example.data.local.ZafkielPreferences
import com.example.data.repository.ZafkielRepository
import com.example.notifications.PayoutSuggestion
import com.example.notifications.PayoutSuggestionHub
import com.example.notifications.ZafkielNotificationListener
import com.example.scanner.InstalledAppInfo
import com.example.scanner.LaunchResult
import com.example.scanner.MultiProfileAppScanner
import com.example.scanner.PlayStoreMetadataFetcher
import com.example.scanner.ProfileDiagnostics
import com.example.scanner.RayoleClassifier
import com.example.security.PayoutVaultProfile
import com.example.security.PayoutVaultRepository
import com.example.ui.components.ZafkielTab
import com.example.ui.sheets.WithdrawalPrefill
import com.example.updater.UpdateCheckResult
import com.example.updater.UpdateDownloadState
import com.example.updater.UpdateInfo
import com.example.updater.ZafkielApkUpdater
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ZafkielUiState(
  val selectedTab: ZafkielTab = ZafkielTab.HOME,
  val profileFilter: String = PROFILE_ALL,
  val methodFilter: String = METHOD_ALL,
  val appsRoleTab: String = AppRoles.MAIN_PAYOUT,
  val showExcludedApps: Boolean = false,
  val ledgerStatusFilter: String = STATUS_ALL,
  val ledgerSearchQuery: String = "",
  val allAppsSearchQuery: String = "",
  val trackedApps: List<TrackedAppEntity> = emptyList(),
  val installedApps: List<InstalledAppInfo> = emptyList(),
  val withdrawals: List<WithdrawalEntity> = emptyList(),
  val megaOfferCoins: List<MegaOfferCoinEntity> = emptyList(),
  val diagnostics: ProfileDiagnostics = ProfileDiagnostics(),
  val prefs: ZafkielPrefsState = ZafkielPrefsState(),
  val isScanning: Boolean = false,
  val showSplash: Boolean = true,
  val replaySplashTrigger: Int = 0,
  val showLogSheet: Boolean = false,
  val logPrefill: WithdrawalPrefill? = null,
  val editingWithdrawal: WithdrawalEntity? = null,
  val editingApp: TrackedAppEntity? = null,
  val offerCoinTargetApp: TrackedAppEntity? = null,
  val showAddAllAppsSheet: Boolean = false,
  val showHiddenAppsSheet: Boolean = false,
) {
  val activeApps: List<TrackedAppEntity>
    get() = trackedApps.filter { !it.isExcluded }

  val hiddenApps: List<TrackedAppEntity>
    get() = trackedApps.filter { it.isExcluded }

  val filteredAppsByProfile: List<TrackedAppEntity>
    get() =
      activeApps.filter { profileFilter == PROFILE_ALL || it.profileKey == profileFilter }

  val filteredWithdrawalsByProfile: List<WithdrawalEntity>
    get() =
      withdrawals.filter { profileFilter == PROFILE_ALL || it.appProfileKey == profileFilter }

  val availableMethods: List<String>
    get() {
      val base = listOf(METHOD_ALL) + RayoleClassifier.DEFAULT_UNIVERSAL_METHODS
      val fromWithdrawals = withdrawals.map { it.method }
      val fromPrefs = prefs.customMethods
      return (base + fromPrefs + fromWithdrawals)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
    }

  val totalReceived: Double
    get() =
      filteredWithdrawalsByProfile
        .filter { it.status == WithdrawalStatuses.RECEIVED }
        .sumOf { it.amount }

  val totalPending: Double
    get() =
      filteredWithdrawalsByProfile
        .filter { it.status == WithdrawalStatuses.PENDING }
        .sumOf { it.amount }

  val mainAppsCount: Int
    get() = filteredAppsByProfile.count { it.appRole == AppRoles.MAIN_PAYOUT }

  val megaOffersCount: Int
    get() = filteredAppsByProfile.count { it.appRole == AppRoles.COMPANION_OFFERWALL }

  val islandDualCount: Int
    get() =
      activeApps.count { it.profileKey == ProfileKeys.ISLAND || it.profileKey == ProfileKeys.DUAL_APP }

  val dashboardRecentWithdrawals: List<WithdrawalEntity>
    get() =
      filteredWithdrawalsByProfile
        .filter {
          methodFilter == METHOD_ALL || it.method.equals(methodFilter, ignoreCase = true)
        }
        .take(20)

  val appsHubList: List<TrackedAppEntity>
    get() =
      trackedApps
        .filter { if (showExcludedApps) it.isExcluded else !it.isExcluded }
        .filter { profileFilter == PROFILE_ALL || it.profileKey == profileFilter }
        .filter { it.appRole == appsRoleTab }

  val filteredLedgerWithdrawals: List<WithdrawalEntity>
    get() {
      val q = ledgerSearchQuery.trim().lowercase()
      val appsByKey = trackedApps.associateBy { it.compositeKey }
      return filteredWithdrawalsByProfile.filter { w ->
        val statusOk = ledgerStatusFilter == STATUS_ALL || w.status == ledgerStatusFilter
        val app = appsByKey[w.appCompositeKey]
        val appName = app?.appName.orEmpty().lowercase()
        val companyName = app?.companyName.orEmpty().lowercase()
        val queryOk =
          q.isEmpty() ||
            appName.contains(q) ||
            companyName.contains(q) ||
            w.method.lowercase().contains(q) ||
            w.note.lowercase().contains(q) ||
            w.appPackageName.lowercase().contains(q)
        statusOk && queryOk
      }
    }

  val untrackedInstalledApps: List<InstalledAppInfo>
    get() {
      val trackedKeys = trackedApps.filter { !it.isExcluded }.map { it.compositeKey }.toSet()
      val q = allAppsSearchQuery.trim().lowercase()
      return installedApps
        .filter { !trackedKeys.contains(it.compositeKey) }
        .filter { profileFilter == PROFILE_ALL || it.profileKey == profileFilter }
        .filter {
          q.isEmpty() ||
            it.appName.lowercase().contains(q) ||
            it.packageName.lowercase().contains(q)
        }
    }

  companion object {
    const val PROFILE_ALL = "ALL"
    const val METHOD_ALL = "All Methods"
    const val STATUS_ALL = "ALL"
  }
}

private data class LocalNavState(
  val selectedTab: ZafkielTab = ZafkielTab.HOME,
  val profileFilter: String = ZafkielUiState.PROFILE_ALL,
  val methodFilter: String = ZafkielUiState.METHOD_ALL,
  val appsRoleTab: String = AppRoles.MAIN_PAYOUT,
  val showExcludedApps: Boolean = false,
  val ledgerStatusFilter: String = ZafkielUiState.STATUS_ALL,
  val ledgerSearchQuery: String = "",
  val allAppsSearchQuery: String = "",
)

private data class ModalState(
  val isScanning: Boolean = false,
  val showSplash: Boolean = true,
  val replaySplashTrigger: Int = 0,
  val showLogSheet: Boolean = false,
  val logPrefill: WithdrawalPrefill? = null,
  val editingWithdrawal: WithdrawalEntity? = null,
  val editingApp: TrackedAppEntity? = null,
  val offerCoinTargetApp: TrackedAppEntity? = null,
  val showAddAllAppsSheet: Boolean = false,
  val showHiddenAppsSheet: Boolean = false,
)

class ZafkielViewModel(application: Application) : AndroidViewModel(application) {
  private val db = ZafkielDatabase.getInstance(application)
  private val preferences = ZafkielPreferences(application)
  private val scanner = MultiProfileAppScanner(application)
  private val playStoreFetcher = PlayStoreMetadataFetcher()
  private val vaultRepository = PayoutVaultRepository(application)
  private val apkUpdater = ZafkielApkUpdater(application)

  private val repository =
    ZafkielRepository(
      trackedAppDao = db.trackedAppDao(),
      withdrawalDao = db.withdrawalDao(),
      playStoreMetaDao = db.playStoreMetaDao(),
      megaOfferCoinDao = db.megaOfferCoinDao(),
      scanner = scanner,
      playStoreFetcher = playStoreFetcher,
      preferences = preferences,
    )

  private val navState = MutableStateFlow(LocalNavState())
  private val modalState =
    MutableStateFlow(
      ModalState(showSplash = preferences.state.value.appOpenAnimationEnabled),
    )

  private val _notificationListenerGranted =
    MutableStateFlow(ZafkielNotificationListener.isListenerPermissionGranted(application))
  val notificationListenerGranted: StateFlow<Boolean> = _notificationListenerGranted.asStateFlow()

  private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
  val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()

  private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
  val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()

  private val _isCheckingUpdates = MutableStateFlow(false)
  val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

  private var downloadedApkFile: File? = null
  private var startupUpdateCheckDone = false

  val vaultProfiles: StateFlow<Map<String, PayoutVaultProfile>> = vaultRepository.profiles
  val suggestions: StateFlow<List<PayoutSuggestion>> = PayoutSuggestionHub.suggestions

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  private var autoRefreshJob: Job? = null

  val uiState: StateFlow<ZafkielUiState> =
    combine(
        navState,
        modalState,
        repository.allTrackedApps,
        combine(repository.allWithdrawals, repository.allMegaOfferCoins) { w, c -> w to c },
        combine(repository.installedApps, repository.diagnostics, preferences.state) { a, b, c ->
          Triple(a, b, c)
        },
      ) { nav, modal, tracked, ledgerPair, extra ->
        PayoutSuggestionHub.trackedPackages =
          tracked.filter { !it.isExcluded }.map { it.packageName }.toSet()

        ZafkielUiState(
          selectedTab = nav.selectedTab,
          profileFilter = nav.profileFilter,
          methodFilter = nav.methodFilter,
          appsRoleTab = nav.appsRoleTab,
          showExcludedApps = nav.showExcludedApps,
          ledgerStatusFilter = nav.ledgerStatusFilter,
          ledgerSearchQuery = nav.ledgerSearchQuery,
          allAppsSearchQuery = nav.allAppsSearchQuery,
          trackedApps = tracked,
          installedApps = extra.first,
          withdrawals = ledgerPair.first,
          megaOfferCoins = ledgerPair.second,
          diagnostics = extra.second,
          prefs = extra.third,
          isScanning = modal.isScanning,
          showSplash = modal.showSplash,
          replaySplashTrigger = modal.replaySplashTrigger,
          showLogSheet = modal.showLogSheet,
          logPrefill = modal.logPrefill,
          editingWithdrawal = modal.editingWithdrawal,
          editingApp = modal.editingApp,
          offerCoinTargetApp = modal.offerCoinTargetApp,
          showAddAllAppsSheet = modal.showAddAllAppsSheet,
          showHiddenAppsSheet = modal.showHiddenAppsSheet,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue =
          ZafkielUiState(
            showSplash = preferences.state.value.appOpenAnimationEnabled,
            prefs = preferences.state.value,
          ),
      )

  init {
    rescanApps(userInitiated = false)
    if (!startupUpdateCheckDone) {
      startupUpdateCheckDone = true
      checkForUpdates(manual = false)
    }
    repository.registerPackageCallback {
      autoRefreshJob?.cancel()
      autoRefreshJob =
        viewModelScope.launch {
          delay(600)
          rescanApps(userInitiated = false)
        }
    }
  }

  override fun onCleared() {
    super.onCleared()
    repository.unregisterPackageCallback()
  }

  fun showMessage(message: String) {
    _snackbarEvents.tryEmit(message)
  }

  fun refreshNotificationPermission() {
    _notificationListenerGranted.value =
      ZafkielNotificationListener.isListenerPermissionGranted(getApplication())
  }

  fun openListenerSettings() {
    ZafkielNotificationListener.openListenerSettings(getApplication())
  }

  fun setNotificationAutoCaptureEnabled(enabled: Boolean) {
    preferences.setNotificationAutoCaptureEnabled(enabled)
  }

  fun checkForUpdates(manual: Boolean) {
    if (_isCheckingUpdates.value) return
    viewModelScope.launch {
      _isCheckingUpdates.value = true
      val result = apkUpdater.checkForUpdates()
      _isCheckingUpdates.value = false
      when (result) {
        is UpdateCheckResult.UpdateAvailable -> {
          _updateDownloadState.value = UpdateDownloadState.Idle
          _availableUpdate.value = result.info
        }
        is UpdateCheckResult.UpToDate -> {
          if (manual) {
            _snackbarEvents.tryEmit(
              "Already up to date (v${result.currentVersionName})",
            )
          }
        }
        is UpdateCheckResult.OfflineOrError -> {
          if (manual) {
            _snackbarEvents.tryEmit(result.message)
          }
        }
      }
    }
  }

  fun downloadAndInstallUpdate() {
    val info = _availableUpdate.value ?: return
    if (_updateDownloadState.value is UpdateDownloadState.Downloading ||
      _updateDownloadState.value is UpdateDownloadState.Verifying
    ) {
      return
    }
    viewModelScope.launch {
      _updateDownloadState.value = UpdateDownloadState.Downloading(0f, "Downloading update…")
      val result =
        apkUpdater.downloadAndVerifyApk(info) { progress ->
          _updateDownloadState.value =
            UpdateDownloadState.Downloading(progress, "Downloading Zafkiel v${info.latestVersionName}…")
        }
      result
        .onSuccess { apkFile ->
          downloadedApkFile = apkFile
          _updateDownloadState.value = UpdateDownloadState.Verifying
          val launchState = apkUpdater.launchInstaller(apkFile)
          _updateDownloadState.value = launchState
          if (launchState is UpdateDownloadState.InstallerLaunched) {
            _snackbarEvents.tryEmit(launchState.message)
          }
        }
        .onFailure { err ->
          _updateDownloadState.value =
            UpdateDownloadState.Error(err.message ?: "Update verification failed.")
        }
    }
  }

  fun retryInstallDownloadedApk() {
    val apkFile = downloadedApkFile
    if (apkFile == null || !apkFile.exists()) {
      downloadAndInstallUpdate()
      return
    }
    val launchState = apkUpdater.launchInstaller(apkFile)
    _updateDownloadState.value = launchState
    if (launchState is UpdateDownloadState.InstallerLaunched) {
      _snackbarEvents.tryEmit(launchState.message)
    }
  }

  fun dismissUpdateSheet() {
    _availableUpdate.value = null
    _updateDownloadState.value = UpdateDownloadState.Idle
  }

  fun saveVaultProfile(profileKey: String, data: PayoutVaultProfile) {
    viewModelScope.launch {
      val ok = vaultRepository.saveProfile(profileKey, data)
      if (ok) {
        _snackbarEvents.tryEmit("${ProfileKeys.defaultLabel(profileKey)} vault saved securely")
      } else {
        _snackbarEvents.tryEmit("Unable to encrypt vault on this device")
      }
    }
  }

  fun exportWithdrawalsCsv(uri: Uri) {
    viewModelScope.launch {
      val snapshot = uiState.value
      val appsByKey = snapshot.trackedApps.associateBy { it.compositeKey }
      val csv = CsvExporter.buildWithdrawalsCsv(snapshot.withdrawals, appsByKey)
      val success =
        withContext(Dispatchers.IO) {
          runCatching {
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
              out.write(csv.toByteArray(Charsets.UTF_8))
              out.flush()
            } ?: return@runCatching false
            true
          }.getOrDefault(false)
        }
      _snackbarEvents.tryEmit(
        if (success) "Exported ${snapshot.withdrawals.size} ledger entries to CSV"
        else "CSV export failed",
      )
    }
  }

  fun acceptSuggestion(suggestion: PayoutSuggestion) {
    val active = uiState.value.activeApps
    val matchedApp =
      active.firstOrNull {
        it.packageName == suggestion.packageName && it.profileKey == suggestion.profileKey
      } ?: active.firstOrNull { it.packageName == suggestion.packageName }

    modalState.value =
      modalState.value.copy(
        showLogSheet = true,
        editingWithdrawal = null,
        logPrefill =
          WithdrawalPrefill(
            app = matchedApp,
            amount = suggestion.detectedAmount,
            method = suggestion.detectedMethod,
            note = suggestion.title.take(60),
            source = WithdrawalSources.NOTIFICATION,
            suggestionId = suggestion.id,
          ),
      )
  }

  fun dismissSuggestion(id: String) {
    PayoutSuggestionHub.dismiss(id)
  }

  fun selectTab(tab: ZafkielTab) {
    navState.value = navState.value.copy(selectedTab = tab)
  }

  fun setProfileFilter(profileKey: String) {
    navState.value = navState.value.copy(profileFilter = profileKey)
  }

  fun setMethodFilter(method: String) {
    navState.value = navState.value.copy(methodFilter = method)
  }

  fun setAppsRoleTab(role: String) {
    navState.value = navState.value.copy(appsRoleTab = role)
  }

  fun toggleShowExcludedApps(showExcluded: Boolean) {
    navState.value = navState.value.copy(showExcludedApps = showExcluded)
  }

  fun setLedgerStatusFilter(status: String) {
    navState.value = navState.value.copy(ledgerStatusFilter = status)
  }

  fun setLedgerSearchQuery(query: String) {
    navState.value = navState.value.copy(ledgerSearchQuery = query)
  }

  fun setAllAppsSearchQuery(query: String) {
    navState.value = navState.value.copy(allAppsSearchQuery = query)
  }

  fun dismissSplash() {
    modalState.value = modalState.value.copy(showSplash = false)
  }

  fun replaySplash() {
    modalState.value =
      modalState.value.copy(
        showSplash = true,
        replaySplashTrigger = modalState.value.replaySplashTrigger + 1,
      )
  }

  fun setAppOpenAnimationEnabled(enabled: Boolean) {
    preferences.setAppOpenAnimationEnabled(enabled)
  }

  fun setReduceMotion(enabled: Boolean) {
    preferences.setReduceMotion(enabled)
  }

  fun saveCustomKeywords(rawCsv: String) {
    val parsed = rawCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
    preferences.setCustomKeywords(parsed)
    _snackbarEvents.tryEmit("Keywords updated. Rescanning apps…")
    rescanApps(userInitiated = false)
  }

  fun rescanApps(userInitiated: Boolean = true) {
    if (modalState.value.isScanning) return
    viewModelScope.launch {
      modalState.value = modalState.value.copy(isScanning = true)
      val added =
        runCatching { repository.scanAndClassifyApps(enrichPlayStore = true) }.getOrDefault(0)
      modalState.value = modalState.value.copy(isScanning = false)
      if (userInitiated) {
        val msg =
          if (added > 0) "Scan complete • Added $added new earning app(s)"
          else "Scan complete • All profiles up to date"
        _snackbarEvents.tryEmit(msg)
      }
    }
  }

  fun openLogSheet(targetApp: TrackedAppEntity? = null) {
    modalState.value =
      modalState.value.copy(
        showLogSheet = true,
        editingWithdrawal = null,
        logPrefill = WithdrawalPrefill(app = targetApp),
      )
  }

  fun openEditWithdrawal(withdrawal: WithdrawalEntity) {
    modalState.value =
      modalState.value.copy(
        showLogSheet = true,
        editingWithdrawal = withdrawal,
        logPrefill = null,
      )
  }

  fun closeLogSheet() {
    modalState.value =
      modalState.value.copy(
        showLogSheet = false,
        editingWithdrawal = null,
        logPrefill = null,
      )
  }

  fun openEditApp(app: TrackedAppEntity) {
    modalState.value = modalState.value.copy(editingApp = app)
  }

  fun closeEditApp() {
    modalState.value = modalState.value.copy(editingApp = null)
  }

  fun openLogOfferCoins(companionApp: TrackedAppEntity) {
    modalState.value = modalState.value.copy(offerCoinTargetApp = companionApp)
  }

  fun closeLogOfferCoins() {
    modalState.value = modalState.value.copy(offerCoinTargetApp = null)
  }

  fun logOfferCoins(
    parentApp: TrackedAppEntity,
    companionApp: TrackedAppEntity,
    shownCoins: Int,
    actualCoins: Int,
    offerType: String,
    note: String,
    timestamp: Long,
  ) {
    viewModelScope.launch {
      repository.logOfferCoins(
        parentApp = parentApp,
        companionApp = companionApp,
        shownCoins = shownCoins,
        actualCoins = actualCoins,
        offerType = offerType,
        note = note,
        timestamp = timestamp,
      )
      _snackbarEvents.tryEmit("Logged $actualCoins coins for ${companionApp.appName}")
      closeLogOfferCoins()
    }
  }

  fun deleteOfferCoinLog(id: Long) {
    viewModelScope.launch {
      repository.deleteOfferCoinLog(id)
      _snackbarEvents.tryEmit("Coin log removed")
    }
  }

  fun openAddAllAppsSheet() {
    modalState.value = modalState.value.copy(showAddAllAppsSheet = true)
  }

  fun closeAddAllAppsSheet() {
    modalState.value = modalState.value.copy(showAddAllAppsSheet = false)
    navState.value = navState.value.copy(allAppsSearchQuery = "")
  }

  fun openHiddenAppsSheet() {
    modalState.value = modalState.value.copy(showHiddenAppsSheet = true)
  }

  fun closeHiddenAppsSheet() {
    modalState.value = modalState.value.copy(showHiddenAppsSheet = false)
  }

  fun trackInstalledApp(app: InstalledAppInfo, asExcluded: Boolean = false) {
    viewModelScope.launch {
      repository.trackInstalledApp(app, asExcluded = asExcluded)
      val action = if (asExcluded) "Excluded" else "Added"
      _snackbarEvents.tryEmit("$action ${app.appName} (${app.profileLabel})")
    }
  }

  fun addDualAppCopy(source: TrackedAppEntity) {
    viewModelScope.launch {
      val added = repository.addDualAppCopy(source)
      if (added) {
        _snackbarEvents.tryEmit("Added Dual App copy for ${source.appName}")
      } else {
        _snackbarEvents.tryEmit("${source.appName} already has a Dual App copy")
      }
    }
  }

  fun updateApp(app: TrackedAppEntity) {
    viewModelScope.launch {
      repository.updateApp(app)
      closeEditApp()
      _snackbarEvents.tryEmit("Saved ${app.appName}")
    }
  }

  fun setAppExcluded(app: TrackedAppEntity, excluded: Boolean) {
    viewModelScope.launch {
      repository.setAppExcluded(app.packageName, app.profileKey, excluded)
      val msg = if (excluded) "Hidden ${app.appName}" else "Restored ${app.appName}"
      _snackbarEvents.tryEmit(msg)
    }
  }

  fun logWithdrawal(
    app: TrackedAppEntity,
    amount: Double,
    method: String,
    status: String,
    note: String,
    timestamp: Long,
    source: String,
  ) {
    val suggestionId = modalState.value.logPrefill?.suggestionId
    viewModelScope.launch {
      repository.logWithdrawal(
        appPackageName = app.packageName,
        appProfileKey = app.profileKey,
        amount = amount,
        method = method,
        status = status,
        note = note,
        timestamp = timestamp,
        source = source,
      )
      suggestionId?.let { PayoutSuggestionHub.dismiss(it) }
      closeLogSheet()
      _snackbarEvents.tryEmit("Logged ₹${amount.toInt()} payout for ${app.appName}")
    }
  }

  fun updateWithdrawal(withdrawal: WithdrawalEntity) {
    viewModelScope.launch {
      repository.updateWithdrawal(withdrawal)
      closeLogSheet()
      _snackbarEvents.tryEmit("Updated payout entry")
    }
  }

  fun updateWithdrawalStatus(id: Long, status: String) {
    viewModelScope.launch {
      repository.updateWithdrawalStatus(id, status)
      if (status == WithdrawalStatuses.RECEIVED) {
        _snackbarEvents.tryEmit("Marked as Received")
      }
    }
  }

  fun deleteWithdrawal(id: Long) {
    viewModelScope.launch {
      repository.deleteWithdrawal(id)
      closeLogSheet()
      _snackbarEvents.tryEmit("Withdrawal deleted")
    }
  }

  fun launchApp(app: TrackedAppEntity) {
    when (val result = repository.launchApp(app.packageName, app.profileKey)) {
      is LaunchResult.Success -> Unit
      is LaunchResult.RestrictedOrMissing -> _snackbarEvents.tryEmit(result.message)
    }
  }

  fun getAppIcon(packageName: String, profileKey: String): Bitmap? =
    repository.getAppIcon(packageName, profileKey)
}
