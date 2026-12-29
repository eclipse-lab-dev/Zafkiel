package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.local.WithdrawalStatuses
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.ui.platform.LocalContext
import com.example.ui.DateRangeFilter
import com.example.ui.ZafkielUiState
import com.example.ui.components.ActivePillChip
import com.example.ui.components.AppBadgedIcon
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ProfileBadgePill
import com.example.ui.components.RoseGlassCard
import com.example.ui.components.ScrollablePillRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRupees
import com.example.ui.theme.AccentRoseGold
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusReceivedText
import com.example.ui.theme.SubtleRoseText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LedgerScreen(
  uiState: ZafkielUiState,
  getAppIcon: (String, String) -> Bitmap?,
  onSearchChange: (String) -> Unit,
  onSelectStatusFilter: (String) -> Unit,
  onSelectDateRange: (DateRangeFilter) -> Unit,
  onEditWithdrawal: (WithdrawalEntity) -> Unit,
  onMarkReceived: (Long) -> Unit,
  onExportCsv: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val appsByKey = remember(uiState.trackedApps) { uiState.trackedApps.associateBy { it.compositeKey } }
  val rows = uiState.filteredLedgerWithdrawals
  val filteredReceived = remember(rows) { rows.filter { it.status == WithdrawalStatuses.RECEIVED }.sumOf { it.amount } }
  val filteredPending = remember(rows) { rows.filter { it.status == WithdrawalStatuses.PENDING }.sumOf { it.amount } }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Search bar + Export CSV button
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = uiState.ledgerSearchQuery,
          onValueChange = onSearchChange,
          placeholder = { Text("App, company, method, UTR…", color = SubtleRoseText, maxLines = 1) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PureWhite) },
          trailingIcon = {
            if (uiState.ledgerSearchQuery.isNotEmpty()) {
              GlassCircleButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_clear_search),
                onClick = { onSearchChange("") },
                visualSize = 30.dp,
                iconSize = 15.dp,
                backgroundColor = Color.Transparent,
                borderColor = Color.Transparent,
              )
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(24.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GlassPillInactive,
              unfocusedContainerColor = GlassPillInactive,
              focusedBorderColor = PureWhite.copy(alpha = 0.6f),
              unfocusedBorderColor = GlassBorderSoft,
              focusedTextColor = PureWhite,
              unfocusedTextColor = PureWhite,
              cursorColor = PureWhite,
            ),
          modifier = Modifier.weight(1f).testTag("ledger_search_input"),
        )

        GlassCircleButton(
          icon = Icons.Rounded.FileDownload,
          contentDescription = "Export CSV",
          onClick = onExportCsv,
          visualSize = 44.dp,
          iconSize = 20.dp,
          testTag = "ledger_export_csv_button",
        )
      }
    }

    // Status filter pills
    item {
      ScrollablePillRow {
        listOf(
            ZafkielUiState.STATUS_ALL to "All",
            WithdrawalStatuses.PENDING to "Pending",
            WithdrawalStatuses.RECEIVED to "Received",
            WithdrawalStatuses.FAILED to "Failed",
          )
          .forEach { (key, label) ->
            ActivePillChip(
              label = label,
              selected = uiState.ledgerStatusFilter == key,
              onClick = { onSelectStatusFilter(key) },
              testTag = "ledger_status_${key.lowercase()}",
            )
          }
      }
    }

    // Date range filter pills
    item {
      ScrollablePillRow {
        DateRangeFilter.entries.forEach { range ->
          ActivePillChip(
            label = range.label,
            selected = uiState.dateRangeFilter == range,
            onClick = { onSelectDateRange(range) },
            testTag = "ledger_date_${range.name.lowercase()}",
          )
        }
      }
    }

    // Summary bar (Received, Pending, Count)
    item {
      RoseGlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        cornerRadius = 22.dp,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SummaryMetric("Received", formatRupees(filteredReceived), StatusReceivedText)
          SummaryMetric("Pending", formatRupees(filteredPending), AccentRoseGold)
          SummaryMetric("Entries", "${rows.size}", PureWhite)
        }
      }
    }

    if (rows.isEmpty()) {
      item {
        RoseGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(PureWhite.copy(alpha = 0.14f))
                  .border(BorderStroke(1.dp, GlassBorder), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = PureWhite)
            }
            Text("No ledger entries found", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Text(
              text = "Adjust your profile or status filters, or tap the center + button to log a payout.",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedRoseText,
            )
          }
        }
      }
    } else {
      items(rows, key = { it.id }) { item ->
        val app = appsByKey[item.appCompositeKey]
        LedgerItemCard(
          withdrawal = item,
          app = app,
          iconBitmap = getAppIcon(item.appPackageName, item.appProfileKey),
          onClick = { onEditWithdrawal(item) },
          onMarkReceived = { onMarkReceived(item.id) },
          onCopyUtr = { utr ->
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("UTR ID", utr))
            onShowMessage("UTR copied: $utr")
          },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun SummaryMetric(label: String, value: String, valueColor: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = SubtleRoseText)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = valueColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun LedgerItemCard(
  withdrawal: WithdrawalEntity,
  app: TrackedAppEntity?,
  iconBitmap: Bitmap?,
  onClick: () -> Unit,
  onMarkReceived: () -> Unit,
  onCopyUtr: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val appName = app?.appName ?: withdrawal.appPackageName.substringAfterLast(".")
  val companyName = app?.companyName.orEmpty()
  val profileLabel = app?.profileLabel ?: ProfileKeys.defaultLabel(withdrawal.appProfileKey)
  val formattedDate =
    remember(withdrawal.timestamp) {
      SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(withdrawal.timestamp))
    }
  val pendingAge =
    remember(withdrawal.timestamp, withdrawal.status) {
      if (withdrawal.status == WithdrawalStatuses.PENDING) formatPendingAge(withdrawal.timestamp) else null
    }

  RoseGlassCard(
    modifier = modifier.fillMaxWidth().testTag("ledger_row_${withdrawal.id}"),
    cornerRadius = 24.dp,
    onClick = onClick,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AppBadgedIcon(
          bitmap = iconBitmap,
          appName = appName,
          profileKey = withdrawal.appProfileKey,
          size = 44.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = appName,
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            ProfileBadgePill(profileKey = withdrawal.appProfileKey, profileLabel = profileLabel)
          }
          Text(
            text = buildString {
              append(withdrawal.method)
              if (companyName.isNotBlank()) append(" • $companyName")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MutedRoseText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.labelSmall,
            color = SubtleRoseText,
            maxLines = 1,
          )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = formatRupees(withdrawal.amount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
          )
          StatusPill(status = withdrawal.status)
        }
      }

      if (withdrawal.utrId.isNotBlank()) {
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(GlassPillInactive, RoundedCornerShape(12.dp))
              .border(BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(12.dp))
              .clickable { onCopyUtr(withdrawal.utrId) }
              .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "UTR: ${withdrawal.utrId}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "Copy UTR",
            tint = SubtleRoseText,
            modifier = Modifier.size(13.dp),
          )
        }
      }

      if (withdrawal.note.isNotBlank()) {
        Text(
          text = "Ref: ${withdrawal.note}",
          style = MaterialTheme.typography.bodySmall,
          color = MutedRoseText,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (pendingAge != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = AccentRoseGold, modifier = Modifier.size(14.dp))
            Text(
              text = "Pending $pendingAge",
              style = MaterialTheme.typography.labelSmall,
              color = AccentRoseGold,
              fontWeight = FontWeight.SemiBold,
            )
          }

          // 1-tap quick Mark Received pill on pending rows
          Box(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 48.dp)
                .clip(CircleShape)
                .clickable(onClick = onMarkReceived),
            contentAlignment = Alignment.CenterEnd,
          ) {
            Row(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(PureWhite, CircleShape)
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DeepWineInk, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Mark Received",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = DeepWineInk,
              )
            }
          }
        }
      }
    }
  }
}

private fun formatPendingAge(timestampMs: Long): String {
  val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
  val totalMinutes = diffMs / 60_000L
  val totalHours = totalMinutes / 60L
  val days = totalHours / 24L
  val remHours = totalHours % 24L
  return when {
    days > 0 -> "${days}d ${remHours}h"
    totalHours > 0 -> "${totalHours}h ago"
    totalMinutes > 0 -> "${totalMinutes}m ago"
    else -> "just now"
  }
}
