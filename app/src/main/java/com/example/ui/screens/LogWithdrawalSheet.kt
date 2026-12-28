package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalStatuses
import com.example.scanner.RayoleClassifier
import com.example.ui.components.ActivePillChip
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OpaqueRoseSheet
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogWithdrawalSheet(
  activeApps: List<TrackedAppEntity>,
  initialTarget: TrackedAppEntity?,
  onDismiss: () -> Unit,
  onSave: (app: TrackedAppEntity, amount: Double, method: String, status: String, note: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedApp by remember(initialTarget, activeApps) {
    mutableStateOf(initialTarget ?: activeApps.firstOrNull())
  }
  var amountText by remember { mutableStateOf("") }
  val methodChoices =
    remember(selectedApp) {
      val fromApp = selectedApp?.supportedMethods.orEmpty()
      (fromApp + RayoleClassifier.DEFAULT_UNIVERSAL_METHODS).distinctBy { it.lowercase() }
    }
  var selectedMethod by remember(selectedApp) {
    mutableStateOf(selectedApp?.defaultMethod ?: RayoleClassifier.DEFAULT_UNIVERSAL_METHODS.first())
  }
  var selectedStatus by remember { mutableStateOf(WithdrawalStatuses.PENDING) }
  var noteText by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.Transparent,
    dragHandle = null,
  ) {
    OpaqueRoseSheet(modifier = Modifier.imePadding()) {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Log Withdrawal", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            Text("Track payout across Main Space, Island, or Dual App", style = MaterialTheme.typography.bodySmall, color = SubtleRoseText)
          }
          GlassCircleButton(
            icon = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
            onClick = onDismiss,
            visualSize = 36.dp,
            iconSize = 18.dp,
          )
        }

        if (activeApps.isEmpty()) {
          Text(
            text = "Add at least one app from the Apps tab ('Add from All Apps') before logging a withdrawal.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedRoseText,
          )
          Spacer(modifier = Modifier.height(10.dp))
        } else {
          // App picker strip
          Text("App & Profile", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            activeApps.forEach { app ->
              ActivePillChip(
                label = "${app.appName} (${app.profileLabel})",
                selected = selectedApp?.compositeKey == app.compositeKey,
                onClick = { selectedApp = app },
              )
            }
          }

          // Amount input
          OutlinedTextField(
            value = amountText,
            onValueChange = {
              amountText = it
              errorMsg = null
            },
            label = { Text("Amount (₹)", color = MutedRoseText) },
            placeholder = { Text("e.g., 100", color = SubtleRoseText) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassPillInactive,
                unfocusedContainerColor = GlassPillInactive,
                focusedBorderColor = PureWhite.copy(alpha = 0.7f),
                unfocusedBorderColor = GlassBorderSoft,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                cursorColor = PureWhite,
              ),
            modifier = Modifier.fillMaxWidth().testTag("log_amount_input"),
          )

          // Method pills
          Text("Payout Method", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            methodChoices.forEach { method ->
              ActivePillChip(
                label = method,
                selected = selectedMethod.equals(method, ignoreCase = true),
                onClick = { selectedMethod = method },
              )
            }
          }

          // Status pills
          Text("Status", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WithdrawalStatuses.all.forEach { status ->
              ActivePillChip(
                label = status.lowercase().replaceFirstChar { it.uppercase() },
                selected = selectedStatus == status,
                onClick = { selectedStatus = status },
              )
            }
          }

          // Optional note
          OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Note (optional)", color = MutedRoseText) },
            placeholder = { Text("e.g., Redeem code or payout batch note", color = SubtleRoseText) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassPillInactive,
                unfocusedContainerColor = GlassPillInactive,
                focusedBorderColor = PureWhite.copy(alpha = 0.7f),
                unfocusedBorderColor = GlassBorderSoft,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                cursorColor = PureWhite,
              ),
            modifier = Modifier.fillMaxWidth(),
          )

          errorMsg?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = GlowCoralRose)
          }

          Spacer(modifier = Modifier.height(4.dp))

          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 52.dp)
                .testTag("save_withdrawal_button")
                .clip(CircleShape)
                .background(PureWhite, CircleShape)
                .clickable {
                  val target = selectedApp
                  val amount = amountText.trim().toDoubleOrNull()
                  when {
                    target == null -> errorMsg = "Select an app first."
                    amount == null || amount <= 0.0 -> errorMsg = "Enter a valid amount greater than 0."
                    else -> onSave(target, amount, selectedMethod, selectedStatus, noteText)
                  }
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Save Withdrawal",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = DeepWineInk,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
        }
      }
    }
  }
}
