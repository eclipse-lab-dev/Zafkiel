package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.ZafkielUiState
import com.example.ui.components.ActivePillChip
import com.example.ui.components.AppBadgedIcon
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ProfileBadgePill
import com.example.ui.components.RoseGlassCard
import com.example.ui.components.ScrollablePillRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRupees
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.OpaqueSheetMid
import com.example.ui.theme.PureWhite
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
  onUpdateStatus: (Long, String) -> Unit,
  onDeleteWithdrawal: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val appsByKey = remember(uiState.trackedApps) { uiState.trackedApps.associateBy { it.compositeKey } }
  var pendingDelete by remember { mutableStateOf<WithdrawalEntity?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      OutlinedTextField(
        value = uiState.ledgerSearchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search app, method, or note", color = SubtleRoseText) },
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("ledger_search_input"),
      )
    }

    item {
      ScrollablePillRow {
        listOf(
            ZafkielUiState.STATUS_ALL to "All",
            WithdrawalStatuses.RECEIVED to "Received",
            WithdrawalStatuses.PENDING to "Pending",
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

    val rows = uiState.filteredLedgerWithdrawals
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
              text = "Try adjusting your profile/status filters or log a new withdrawal.",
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
          onMarkReceived = { onUpdateStatus(item.id, WithdrawalStatuses.RECEIVED) },
          onMarkPending = { onUpdateStatus(item.id, WithdrawalStatuses.PENDING) },
          onRequestDelete = { pendingDelete = item },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }

  pendingDelete?.let { entry ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = OpaqueSheetMid,
      titleContentColor = PureWhite,
      textContentColor = MutedRoseText,
      title = { Text("Delete withdrawal?") },
      text = { Text("Remove ${formatRupees(entry.amount)} via ${entry.method} from your ledger?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteWithdrawal(entry.id)
            pendingDelete = null
          },
        ) {
          Text("Delete", color = GlowCoralRose, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text("Cancel", color = PureWhite)
        }
      },
    )
  }
}

@Composable
private fun LedgerItemCard(
  withdrawal: WithdrawalEntity,
  app: TrackedAppEntity?,
  iconBitmap: Bitmap?,
  onMarkReceived: () -> Unit,
  onMarkPending: () -> Unit,
  onRequestDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val appName = app?.appName ?: withdrawal.appPackageName.substringAfterLast(".")
  val profileLabel = app?.profileLabel ?: ProfileKeys.defaultLabel(withdrawal.appProfileKey)
  val formattedDate =
    remember(withdrawal.timestamp) {
      SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(withdrawal.timestamp))
    }

  RoseGlassCard(modifier = modifier.fillMaxWidth(), cornerRadius = 24.dp) {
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
            text = "${withdrawal.method} • $formattedDate",
            style = MaterialTheme.typography.bodySmall,
            color = SubtleRoseText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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

      if (withdrawal.note.isNotBlank()) {
        Text(
          text = withdrawal.note,
          style = MaterialTheme.typography.bodySmall,
          color = MutedRoseText,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (withdrawal.status != WithdrawalStatuses.RECEIVED) {
          GlassCircleButton(
            icon = Icons.Rounded.CheckCircle,
            contentDescription = "Mark received",
            onClick = onMarkReceived,
            visualSize = 36.dp,
            iconSize = 17.dp,
          )
        } else {
          GlassCircleButton(
            icon = Icons.Rounded.Schedule,
            contentDescription = "Mark pending",
            onClick = onMarkPending,
            visualSize = 36.dp,
            iconSize = 17.dp,
          )
        }
        Spacer(modifier = Modifier.size(4.dp))
        GlassCircleButton(
          icon = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.cd_delete_entry),
          onClick = onRequestDelete,
          visualSize = 36.dp,
          iconSize = 17.dp,
        )
      }
    }
  }
}
