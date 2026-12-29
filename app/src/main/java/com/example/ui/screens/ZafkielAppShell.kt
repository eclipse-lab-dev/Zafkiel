package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ProfileKeys
import com.example.data.local.WithdrawalStatuses
import com.example.ui.ZafkielUiState
import com.example.ui.ZafkielViewModel
import com.example.ui.components.ActivePillChip
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.RoseGlassBackground
import com.example.ui.components.ScrollablePillRow
import com.example.ui.components.ZafkielFloatingDock
import com.example.ui.components.ZafkielSplashOverlay
import com.example.ui.components.ZafkielTab
import com.example.ui.components.formatRupees
import com.example.ui.sheets.EditAppSheet
import com.example.ui.sheets.HiddenAppsSheet
import com.example.ui.sheets.LogOfferCoinsSheet
import com.example.ui.sheets.LogWithdrawalSheet
import com.example.ui.sheets.UpdateAvailableSheet
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.OpaqueSheetMid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText

@Composable
fun ZafkielAppShell(viewModel: ZafkielViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val vaultProfiles by viewModel.vaultProfiles.collectAsStateWithLifecycle()
  val vaultDecryptionErrors by viewModel.vaultDecryptionErrors.collectAsStateWithLifecycle()
  val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
  val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
  val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
  val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  // SAF launcher for offline UTF-8 CSV export (zero storage permissions)
  val csvExportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
      if (uri != null) {
        viewModel.exportWithdrawalsCsv(uri)
      }
    }

  // SAF launcher for full offline JSON backup export
  val backupExportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      if (uri != null) {
        viewModel.exportBackupJson(uri)
      }
    }

  // SAF launcher for full offline JSON backup restore
  val backupImportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        viewModel.importBackupJson(uri)
      }
    }

  val triggerCsvExport = {
    csvExportLauncher.launch("zafkiel_withdrawals.csv")
  }
  val triggerBackupExport = {
    backupExportLauncher.launch("zafkiel_backup.json")
  }
  val triggerBackupImport = {
    backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_RESUME -> viewModel.rescanOnResume()
          Lifecycle.Event.ON_STOP -> viewModel.lockVaultIfEnabled()
          else -> Unit
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // Handle back navigation on secondary tabs cleanly
  BackHandler(enabled = uiState.selectedTab != ZafkielTab.HOME && !uiState.showSplash) {
    viewModel.selectTab(ZafkielTab.HOME)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    RoseGlassBackground(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
      ) {
        // Shared Sticky Top Header
        StickyTopHeader(
          uiState = uiState,
          onRescan = { viewModel.rescanApps(userInitiated = true) },
          onQuickAdd = { viewModel.openLogSheet(null) },
          onSelectProfile = viewModel::setProfileFilter,
        )

        // Screen content
        AnimatedContent(
          targetState = uiState.selectedTab,
          transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
          modifier = Modifier.weight(1f),
          label = "zafkiel_tab_content",
        ) { tab ->
          when (tab) {
            ZafkielTab.HOME ->
              DashboardScreen(
                uiState = uiState,
                getAppIcon = viewModel::getAppIcon,
                onSelectMethod = viewModel::setMethodFilter,
                onSelectDateRange = viewModel::setDateRangeFilter,
                onOpenLogSheet = { viewModel.openLogSheet(null) },
                onEditWithdrawal = viewModel::openEditWithdrawal,
                onOpenLedger = { viewModel.selectTab(ZafkielTab.LEDGER) },
                onOpenPendingLedger = {
                  viewModel.setLedgerStatusFilter(WithdrawalStatuses.PENDING)
                  viewModel.selectTab(ZafkielTab.LEDGER)
                },
                onOpenAppsRole = viewModel::openAppsRoleTab,
              )

            ZafkielTab.APPS ->
              AppsHubScreen(
                uiState = uiState,
                getAppIcon = viewModel::getAppIcon,
                onSelectRoleTab = viewModel::setAppsRoleTab,
                onToggleShowExcluded = viewModel::toggleShowExcludedApps,
                onOpenAddAllApps = viewModel::openAddAllAppsSheet,
                onLaunchApp = viewModel::launchApp,
                onLogPayout = { viewModel.openLogSheet(it) },
                onLogCoins = { viewModel.openLogOfferCoins(it) },
                onEditApp = viewModel::openEditApp,
                onAddDualCopy = viewModel::addDualAppCopy,
                onSetExcluded = viewModel::setAppExcluded,
              )

            ZafkielTab.LEDGER ->
              LedgerScreen(
                uiState = uiState,
                getAppIcon = viewModel::getAppIcon,
                onSearchChange = viewModel::setLedgerSearchQuery,
                onSelectStatusFilter = viewModel::setLedgerStatusFilter,
                onSelectDateRange = viewModel::setDateRangeFilter,
                onEditWithdrawal = viewModel::openEditWithdrawal,
                onMarkReceived = { id -> viewModel.updateWithdrawalStatus(id, WithdrawalStatuses.RECEIVED) },
                onExportCsv = triggerCsvExport,
                onShowMessage = viewModel::showMessage,
              )

            ZafkielTab.VAULT ->
              VaultSettingsScreen(
                uiState = uiState,
                vaultProfiles = vaultProfiles,
                vaultDecryptionErrors = vaultDecryptionErrors,
                vaultUnlocked = vaultUnlocked,
                isCheckingUpdates = isCheckingUpdates,
                onSaveVaultProfile = viewModel::saveVaultProfile,
                onToggleVaultLock = viewModel::setVaultLockEnabled,
                onSetVaultUnlocked = viewModel::setVaultUnlocked,
                onToggleAppOpenAnimation = viewModel::setAppOpenAnimationEnabled,
                onToggleReduceMotion = viewModel::setReduceMotion,
                onReplaySplash = viewModel::replaySplash,
                onOpenHiddenApps = viewModel::openHiddenAppsSheet,
                onExportCsv = triggerCsvExport,
                onExportBackupJson = triggerBackupExport,
                onImportBackupJson = triggerBackupImport,
                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                onSaveCustomKeywords = viewModel::saveCustomKeywords,
                onShowMessage = viewModel::showMessage,
              )
          }
        }
      }

      // Detached Floating Pill Bottom Dock
      ZafkielFloatingDock(
        selectedTab = uiState.selectedTab,
        onSelectTab = viewModel::selectTab,
        onPrimaryAction = { viewModel.openLogSheet(null) },
        modifier = Modifier.align(Alignment.BottomCenter),
      )

      SnackbarHost(
        hostState = snackbarHostState,
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
      ) { data ->
        Snackbar(
          snackbarData = data,
          containerColor = OpaqueSheetMid,
          contentColor = PureWhite,
          shape = RoundedCornerShape(18.dp),
        )
      }
    }

    // Opaque Modal Sheets
    if (uiState.showLogSheet) {
      LogWithdrawalSheet(
        activeApps = uiState.activeApps,
        editingWithdrawal = uiState.editingWithdrawal,
        prefill = uiState.logPrefill,
        onDismiss = viewModel::closeLogSheet,
        onSaveNew = viewModel::logWithdrawal,
        onUpdateExisting = viewModel::updateWithdrawal,
        onDeleteExisting = viewModel::deleteWithdrawal,
      )
    }

    uiState.editingApp?.let { target ->
      EditAppSheet(
        app = target,
        allTrackedApps = uiState.trackedApps,
        onDismiss = viewModel::closeEditApp,
        onSave = viewModel::updateApp,
        onAddDualAppCopy = viewModel::addDualAppCopy,
        onSetExcluded = viewModel::setAppExcluded,
      )
    }

    uiState.offerCoinTargetApp?.let { companion ->
      val companionLogs =
        remember(uiState.megaOfferCoins, companion.compositeKey) {
          uiState.megaOfferCoins.filter { it.companionCompositeKey == companion.compositeKey }
        }
      LogOfferCoinsSheet(
        companionApp = companion,
        allTrackedApps = uiState.trackedApps,
        existingLogs = companionLogs,
        onDismiss = viewModel::closeLogOfferCoins,
        onSave = { parent, shown, actual, offerType, note, timestamp ->
          viewModel.logOfferCoins(
            parentApp = parent,
            companionApp = companion,
            shownCoins = shown,
            actualCoins = actual,
            offerType = offerType,
            note = note,
            timestamp = timestamp,
          )
        },
        onDeleteLog = viewModel::deleteOfferCoinLog,
      )
    }

    if (uiState.showAddAllAppsSheet) {
      AddFromAllAppsSheet(
        apps = uiState.untrackedInstalledApps,
        searchQuery = uiState.allAppsSearchQuery,
        getAppIcon = viewModel::getAppIcon,
        onSearchChange = viewModel::setAllAppsSearchQuery,
        onAddApp = { viewModel.trackInstalledApp(it, asExcluded = false) },
        onExcludeApp = { viewModel.trackInstalledApp(it, asExcluded = true) },
        onDismiss = viewModel::closeAddAllAppsSheet,
      )
    }

    if (uiState.showHiddenAppsSheet) {
      HiddenAppsSheet(
        hiddenApps = uiState.hiddenApps,
        getAppIcon = viewModel::getAppIcon,
        onRestore = { viewModel.setAppExcluded(it, false) },
        onDismiss = viewModel::closeHiddenAppsSheet,
      )
    }

    availableUpdate?.let { info ->
      UpdateAvailableSheet(
        info = info,
        downloadState = updateDownloadState,
        onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
        onRetryInstall = viewModel::retryInstallDownloadedApk,
        onDismiss = viewModel::dismissUpdateSheet,
      )
    }

    // Non-blocking Orbital Cold-Start Splash Overlay
    if (uiState.showSplash) {
      ZafkielSplashOverlay(
        replayTrigger = uiState.replaySplashTrigger,
        onFinished = viewModel::dismissSplash,
      )
    }
  }
}

@Composable
private fun StickyTopHeader(
  uiState: ZafkielUiState,
  onRescan: () -> Unit,
  onQuickAdd: () -> Unit,
  onSelectProfile: (String) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (uiState.isScanning) {
        SpinningRadarGlassButton(onClick = onRescan)
      } else {
        GlassCircleButton(
          icon = Icons.Rounded.Radar,
          contentDescription = stringResource(R.string.cd_rescan_apps),
          onClick = onRescan,
          testTag = "header_rescan_button",
        )
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = PureWhite,
          letterSpacing = 0.4.sp,
        )
        Text(
          text = stringResource(R.string.space_subtitle),
          style = MaterialTheme.typography.labelSmall,
          color = MutedRoseText.copy(alpha = 0.88f),
          letterSpacing = 1.3.sp,
        )
      }

      GlassCircleButton(
        icon = Icons.Rounded.Add,
        contentDescription = stringResource(R.string.cd_log_withdrawal),
        onClick = onQuickAdd,
        testTag = "header_quick_add_button",
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      HeaderStatusCapsule(
        label = stringResource(R.string.stat_received),
        value = formatRupees(uiState.totalReceived),
        modifier = Modifier.weight(1f),
      )
      HeaderStatusCapsule(
        label = stringResource(R.string.stat_pending),
        value = formatRupees(uiState.totalPending),
        modifier = Modifier.weight(1f),
      )
      HeaderStatusCapsule(
        label = stringResource(R.string.stat_tracked),
        value = "${uiState.filteredAppsByProfile.size}",
        modifier = Modifier.weight(0.82f),
      )
    }

    ScrollablePillRow {
      listOf(
          ZafkielUiState.PROFILE_ALL to stringResource(R.string.filter_all_profiles),
          ProfileKeys.MAIN to stringResource(R.string.filter_main_space),
          ProfileKeys.ISLAND to stringResource(R.string.filter_island),
          ProfileKeys.DUAL_APP to stringResource(R.string.filter_dual_app),
        )
        .forEach { (key, label) ->
          ActivePillChip(
            label = label,
            selected = uiState.profileFilter == key,
            onClick = { onSelectProfile(key) },
            testTag = "profile_pill_${key.lowercase()}",
          )
        }
    }
    Spacer(modifier = Modifier.height(0.dp))
  }
}

@Composable
private fun SpinningRadarGlassButton(onClick: () -> Unit) {
  val spinTransition = rememberInfiniteTransition(label = "radar_spin")
  val radarAngle by
    spinTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1100, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "radar_angle",
    )
  GlassCircleButton(
    icon = Icons.Rounded.Radar,
    contentDescription = stringResource(R.string.cd_rescan_apps),
    onClick = onClick,
    modifier = Modifier.graphicsLayer { rotationZ = radarAngle },
    testTag = "header_rescan_button",
  )
}

@Composable
private fun HeaderStatusCapsule(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .clip(CircleShape)
        .background(GlassPillInactive, CircleShape)
        .border(BorderStroke(1.dp, GlassBorderSoft), CircleShape)
        .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = SubtleRoseText,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = PureWhite,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
