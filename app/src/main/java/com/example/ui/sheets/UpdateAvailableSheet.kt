package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OpaqueRoseSheet
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.GlowPeachBlush
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusReceivedText
import com.example.ui.theme.SubtleRoseText
import com.example.updater.UpdateDownloadState
import com.example.updater.UpdateInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateAvailableSheet(
  info: UpdateInfo,
  downloadState: UpdateDownloadState,
  onDownloadAndInstall: () -> Unit,
  onRetryInstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isBusy =
    downloadState is UpdateDownloadState.Downloading ||
      downloadState is UpdateDownloadState.Verifying

  ModalBottomSheet(
    onDismissRequest = { if (!isBusy) onDismiss() },
    sheetState = sheetState,
    containerColor = Color.Transparent,
    dragHandle = null,
  ) {
    OpaqueRoseSheet {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier
                  .size(42.dp)
                  .clip(CircleShape)
                  .background(GlowCoralRose.copy(alpha = 0.25f), CircleShape)
                  .border(BorderStroke(1.dp, GlowPeachBlush.copy(alpha = 0.6f)), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.SystemUpdateAlt,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(20.dp),
              )
            }
            Column {
              Text("Update Available", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
              Text(
                text = "v${BuildConfig.VERSION_NAME} → v${info.latestVersionName}",
                style = MaterialTheme.typography.labelMedium,
                color = GlowPeachBlush,
              )
            }
          }
          if (!isBusy) {
            GlassCircleButton(
              icon = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close_sheet),
              onClick = onDismiss,
              visualSize = 36.dp,
              iconSize = 18.dp,
            )
          }
        }

        // Release notes panel
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(GlassPillInactive, RoundedCornerShape(18.dp))
              .border(BorderStroke(0.8.dp, GlassBorderSoft), RoundedCornerShape(18.dp))
              .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "What's New (${info.source})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
          )
          Text(
            text = info.releaseNotes,
            style = MaterialTheme.typography.bodySmall,
            color = MutedRoseText,
          )
        }

        // Live download progress bar & status feedback
        when (downloadState) {
          is UpdateDownloadState.Downloading -> {
            val pct = (downloadState.progress * 100).toInt().coerceIn(0, 100)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(downloadState.statusLabel, style = MaterialTheme.typography.labelSmall, color = MutedRoseText)
                Text("$pct%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = PureWhite)
              }
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = 0.16f)),
              ) {
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth(downloadState.progress.coerceIn(0.03f, 1f))
                      .height(8.dp)
                      .clip(CircleShape)
                      .background(Brush.horizontalGradient(listOf(GlowCoralRose, PureWhite, GlowPeachBlush))),
                )
              }
            }
          }

          is UpdateDownloadState.Verifying -> {
            Text(
              text = "Verifying APK archive & signing certificate…",
              style = MaterialTheme.typography.bodySmall,
              color = GlowPeachBlush,
            )
          }

          is UpdateDownloadState.NeedsInstallPermission -> {
            Text(
              text = downloadState.message,
              style = MaterialTheme.typography.bodySmall,
              color = GlowPeachBlush,
            )
          }

          is UpdateDownloadState.InstallerLaunched -> {
            Text(
              text = downloadState.message,
              style = MaterialTheme.typography.bodySmall,
              color = StatusReceivedText,
              fontWeight = FontWeight.SemiBold,
            )
          }

          is UpdateDownloadState.Error -> {
            Text(
              text = downloadState.message,
              style = MaterialTheme.typography.bodySmall,
              color = GlowCoralRose,
            )
          }

          UpdateDownloadState.Idle -> {
            Text(
              text = "The APK will be verified against your installed app signature before opening Android's installer.",
              style = MaterialTheme.typography.bodySmall,
              color = SubtleRoseText,
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(0.85f)
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 50.dp)
                .clip(CircleShape)
                .background(GlassPillInactive, CircleShape)
                .border(BorderStroke(1.dp, GlassBorderSoft), CircleShape)
                .clickable(enabled = !isBusy, onClick = onDismiss)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Later",
              style = MaterialTheme.typography.labelLarge,
              color = PureWhite.copy(alpha = if (isBusy) 0.4f else 1f),
            )
          }

          val primaryLabel =
            when (downloadState) {
              is UpdateDownloadState.Downloading -> "Downloading…"
              is UpdateDownloadState.Verifying -> "Verifying…"
              is UpdateDownloadState.NeedsInstallPermission -> "Install Now"
              is UpdateDownloadState.InstallerLaunched -> "Open Installer"
              is UpdateDownloadState.Error -> "Retry"
              UpdateDownloadState.Idle -> "Download & Install"
            }
          val primaryAction =
            when (downloadState) {
              is UpdateDownloadState.NeedsInstallPermission,
              is UpdateDownloadState.InstallerLaunched -> onRetryInstall
              else -> onDownloadAndInstall
            }

          Box(
            modifier =
              Modifier
                .weight(1.35f)
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 50.dp)
                .testTag("update_download_install_button")
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = if (isBusy) 0.55f else 1f), CircleShape)
                .clickable(enabled = !isBusy, onClick = primaryAction)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.SystemUpdateAlt,
                contentDescription = null,
                tint = DeepWineInk,
                modifier = Modifier.size(17.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = DeepWineInk,
                maxLines = 1,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}
