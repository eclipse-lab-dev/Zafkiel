package com.example.data.repository

import android.graphics.Bitmap
import com.example.data.local.MegaOfferCoinDao
import com.example.data.local.MegaOfferCoinEntity
import com.example.data.local.PlayStoreMetaCacheEntity
import com.example.data.local.PlayStoreMetaDao
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppDao
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalDao
import com.example.data.local.WithdrawalEntity
import com.example.data.local.WithdrawalSources
import com.example.data.local.ZafkielPreferences
import com.example.scanner.InstalledAppInfo
import com.example.scanner.LaunchResult
import com.example.scanner.MultiProfileAppScanner
import com.example.scanner.PlayStoreMetadataFetcher
import com.example.scanner.ProfileDiagnostics
import com.example.scanner.RayoleClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class ZafkielRepository(
  private val trackedAppDao: TrackedAppDao,
  private val withdrawalDao: WithdrawalDao,
  private val playStoreMetaDao: PlayStoreMetaDao,
  private val megaOfferCoinDao: MegaOfferCoinDao,
  private val scanner: MultiProfileAppScanner,
  private val playStoreFetcher: PlayStoreMetadataFetcher,
  val preferences: ZafkielPreferences,
) {
  val allTrackedApps: Flow<List<TrackedAppEntity>> = trackedAppDao.observeAllApps()
  val allWithdrawals: Flow<List<WithdrawalEntity>> = withdrawalDao.observeAllWithdrawals()
  val allMegaOfferCoins: Flow<List<MegaOfferCoinEntity>> = megaOfferCoinDao.observeAllLogs()

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

  private val _diagnostics = MutableStateFlow(ProfileDiagnostics())
  val diagnostics: StateFlow<ProfileDiagnostics> = _diagnostics.asStateFlow()

  suspend fun scanAndClassifyApps(enrichPlayStore: Boolean = true): Int =
    withContext(Dispatchers.IO) {
      val scanned = scanner.scanAllProfiles()
      _installedApps.value = scanned
      _diagnostics.value = scanner.lastDiagnostics

      val existingApps = trackedAppDao.getAllAppsOnce()
      // One-time v1 -> v2 backfill so pre-existing Rayole/CashCraft apps get exact rates & roles
      // without overriding subsequent user edits in EditAppSheet.
      if (!preferences.state.value.rayolePresetV2Applied) {
        for (existing in existingApps) {
          val preset = RayoleClassifier.matchPresetByName(existing.appName) ?: continue
          val updated =
            existing.copy(
              companyName = preset.companyName,
              appRole = preset.appRole,
              coinsPerPayoutUnit = preset.coinsPerPayoutUnit,
              payoutUnitRupees = preset.payoutUnitRupees,
            )
          if (updated != existing) {
            trackedAppDao.updateApp(updated)
          }
        }
        preferences.markRayolePresetV2Applied()
      }

      val existingMap = trackedAppDao.getAllAppsOnce().associateBy { it.compositeKey }
      val customKeywords = preferences.state.value.customKeywords
      val now = System.currentTimeMillis()
      val newEntities = mutableListOf<TrackedAppEntity>()

      for (app in scanned) {
        if (existingMap.containsKey(app.compositeKey)) continue
        val cachedMeta = playStoreMetaDao.getByPackage(app.packageName)
        val classification = RayoleClassifier.classify(app, cachedMeta, customKeywords)
        if (classification.isEarningMatch) {
          newEntities.add(
            TrackedAppEntity(
              packageName = app.packageName,
              profileKey = app.profileKey,
              profileLabel = app.profileLabel,
              appName = app.appName,
              companyName = classification.companyName,
              appRole = classification.appRole,
              linkedParentKey = null,
              supportedMethodsCsv = classification.supportedMethods.joinToString(", "),
              defaultMethod = classification.defaultMethod,
              lastScannedAt = now,
              coinsPerPayoutUnit = classification.coinsPerPayoutUnit,
              payoutUnitRupees = classification.payoutUnitRupees,
            ),
          )
        }
      }

      if (newEntities.isNotEmpty()) {
        trackedAppDao.insertIgnoreAll(newEntities)
      }

      // Optional non-blocking background Play Store enrichment for up to 12 uncached likely apps
      if (enrichPlayStore) {
        val candidates =
          scanned
            .filter { !existingMap.containsKey(it.compositeKey) }
            .distinctBy { it.packageName }
            .filter { info ->
              val pkg = info.packageName.lowercase()
              pkg.contains("rayole") ||
                pkg.contains("cash") ||
                pkg.contains("earn") ||
                pkg.contains("reward") ||
                pkg.contains("quiz") ||
                pkg.contains("coin")
            }
            .take(12)

        val refreshedEntities = mutableListOf<TrackedAppEntity>()
        for (app in candidates) {
          val cached = playStoreMetaDao.getByPackage(app.packageName)
          val isFresh =
            cached != null && (now - cached.fetchedAt) < PlayStoreMetadataFetcher.CACHE_TTL_MS
          if (isFresh) continue
          val fetched: PlayStoreMetaCacheEntity =
            playStoreFetcher.fetchMetadata(app.packageName) ?: continue
          playStoreMetaDao.upsert(fetched)
          val cls = RayoleClassifier.classify(app, fetched, customKeywords)
          if (cls.isEarningMatch) {
            refreshedEntities.add(
              TrackedAppEntity(
                packageName = app.packageName,
                profileKey = app.profileKey,
                profileLabel = app.profileLabel,
                appName = app.appName,
                companyName = cls.companyName,
                appRole = cls.appRole,
                linkedParentKey = null,
                supportedMethodsCsv = cls.supportedMethods.joinToString(", "),
                defaultMethod = cls.defaultMethod,
                lastScannedAt = now,
                coinsPerPayoutUnit = cls.coinsPerPayoutUnit,
                payoutUnitRupees = cls.payoutUnitRupees,
              ),
            )
          }
        }
        if (refreshedEntities.isNotEmpty()) {
          trackedAppDao.insertIgnoreAll(refreshedEntities)
        }
      }

      newEntities.size
    }

  suspend fun trackInstalledApp(app: InstalledAppInfo, asExcluded: Boolean = false) {
    val cachedMeta = playStoreMetaDao.getByPackage(app.packageName)
    val cls = RayoleClassifier.classify(app, cachedMeta, preferences.state.value.customKeywords)
    trackedAppDao.upsertApp(
      TrackedAppEntity(
        packageName = app.packageName,
        profileKey = app.profileKey,
        profileLabel = app.profileLabel,
        appName = app.appName,
        companyName = cls.companyName,
        appRole = cls.appRole,
        supportedMethodsCsv = cls.supportedMethods.joinToString(", "),
        defaultMethod = cls.defaultMethod,
        isExcluded = asExcluded,
        isManualAdd = !asExcluded,
        lastScannedAt = System.currentTimeMillis(),
        coinsPerPayoutUnit = cls.coinsPerPayoutUnit,
        payoutUnitRupees = cls.payoutUnitRupees,
      ),
    )
  }

  /**
   * 1-tap helper duplicating any tracked Main Space app into DUAL_APP profile
   * for independent withdrawal tracking when OEM Dual Apps are hidden from LauncherApps.
   */
  suspend fun addDualAppCopy(source: TrackedAppEntity): Boolean {
    val existing = trackedAppDao.getApp(source.packageName, ProfileKeys.DUAL_APP)
    if (existing != null) {
      if (existing.isExcluded) {
        trackedAppDao.setExcluded(source.packageName, ProfileKeys.DUAL_APP, false)
        return true
      }
      return false
    }
    trackedAppDao.upsertApp(
      source.copy(
        profileKey = ProfileKeys.DUAL_APP,
        profileLabel = ProfileKeys.defaultLabel(ProfileKeys.DUAL_APP),
        isExcluded = false,
        isManualAdd = true,
        lastScannedAt = System.currentTimeMillis(),
      ),
    )
    return true
  }

  suspend fun updateApp(app: TrackedAppEntity) {
    trackedAppDao.updateApp(app)
  }

  suspend fun setAppExcluded(packageName: String, profileKey: String, excluded: Boolean) {
    trackedAppDao.setExcluded(packageName, profileKey, excluded)
  }

  suspend fun logOfferCoins(
    parentApp: TrackedAppEntity,
    companionApp: TrackedAppEntity,
    shownCoins: Int,
    actualCoins: Int,
    offerType: String,
    note: String,
    timestamp: Long = System.currentTimeMillis(),
  ): Long {
    val rupeeValue = parentApp.coinsToRupees(actualCoins)
    return megaOfferCoinDao.insertLog(
      MegaOfferCoinEntity(
        parentAppPackageName = parentApp.packageName,
        parentAppProfileKey = parentApp.profileKey,
        companionAppPackageName = companionApp.packageName,
        companionAppProfileKey = companionApp.profileKey,
        companionAppName = companionApp.appName,
        shownCoins = shownCoins,
        actualCoins = actualCoins,
        rupeeValue = rupeeValue,
        offerType = offerType,
        timestamp = timestamp,
        note = note.trim(),
      ),
    )
  }

  suspend fun deleteOfferCoinLog(id: Long) {
    megaOfferCoinDao.deleteById(id)
  }

  suspend fun logWithdrawal(
    appPackageName: String,
    appProfileKey: String,
    amount: Double,
    method: String,
    status: String,
    note: String,
    timestamp: Long = System.currentTimeMillis(),
    source: String = WithdrawalSources.MANUAL,
  ): Long {
    rememberCustomMethod(method)
    return withdrawalDao.insertWithdrawal(
      WithdrawalEntity(
        appPackageName = appPackageName,
        appProfileKey = appProfileKey,
        amount = amount,
        method = method.trim(),
        status = status,
        timestamp = timestamp,
        note = note.trim(),
        source = source,
      ),
    )
  }

  suspend fun updateWithdrawal(withdrawal: WithdrawalEntity) {
    rememberCustomMethod(withdrawal.method)
    withdrawalDao.updateWithdrawal(withdrawal.copy(method = withdrawal.method.trim(), note = withdrawal.note.trim()))
  }

  private fun rememberCustomMethod(method: String) {
    val trimmed = method.trim()
    if (trimmed.isEmpty()) return
    val defaults = RayoleClassifier.DEFAULT_UNIVERSAL_METHODS
    if (defaults.none { it.equals(trimmed, ignoreCase = true) }) {
      preferences.addCustomMethod(trimmed)
    }
  }

  suspend fun updateWithdrawalStatus(id: Long, status: String) {
    withdrawalDao.updateStatus(id, status)
  }

  suspend fun deleteWithdrawal(id: Long) {
    withdrawalDao.deleteById(id)
  }

  fun getAppIcon(packageName: String, profileKey: String): Bitmap? =
    scanner.getCachedIcon(packageName, profileKey)

  fun launchApp(packageName: String, profileKey: String): LaunchResult =
    scanner.launchApp(packageName, profileKey)

  fun registerPackageCallback(onChanged: () -> Unit) =
    scanner.registerPackageCallback(onChanged)

  fun unregisterPackageCallback() =
    scanner.unregisterPackageCallback()
}
