package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PayoutTiers
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.local.WithdrawalSources
import com.example.data.local.WithdrawalStatuses
import com.example.ui.components.ActivePillChip
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OpaqueRoseSheet
import com.example.ui.components.ProfileBadgePill
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.OpaqueSheetMid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusFailedBg
import com.example.ui.theme.StatusFailedBorder
import com.example.ui.theme.StatusFailedText
import com.example.ui.theme.SubtleRoseText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WithdrawalPrefill(
  val app: TrackedAppEntity? = null,
  val amount: Double? = null,
  val method: String? = null,
  val note: String = "",
  val source: String = WithdrawalSources.MANUAL,
  val suggestionId: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogWithdrawalSheet(
  activeApps: List<TrackedAppEntity>,
  editingWithdrawal: WithdrawalEntity?,
  prefill: WithdrawalPrefill?,
  onDismiss: () -> Unit,
  onSaveNew: (app: TrackedAppEntity, amount: Double, method: String, status: String, note: String, timestamp: Long, source: String, utrId: String) -> Unit,
  onUpdateExisting: (WithdrawalEntity) -> Unit,
  onDeleteExisting: (Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEditMode = editingWithdrawal != null

  val initialApp =
    remember(editingWithdrawal, prefill, activeApps) {
      when {
        editingWithdrawal != null ->
          activeApps.firstOrNull { it.compositeKey == editingWithdrawal.appCompositeKey }
            ?: activeApps.firstOrNull()
        prefill?.app != null -> prefill.app
        else -> activeApps.firstOrNull()
      }
    }

  var selectedApp by remember(initialApp) { mutableStateOf(initialApp) }
  var appDropdownExpanded by remember { mutableStateOf(false) }

  var amountText by
    remember(editingWithdrawal, prefill) {
      mutableStateOf(
        when {
          editingWithdrawal != null -> formatAmountInput(editingWithdrawal.amount)
          prefill?.amount != null -> formatAmountInput(prefill.amount)
          else -> ""
        },
      )
    }

  var selectedStatus by
    remember(editingWithdrawal) {
      mutableStateOf(editingWithdrawal?.status ?: WithdrawalStatuses.PENDING)
    }

  var customMethodsAdded by remember { mutableStateOf(listOf<String>()) }
  var showCustomMethodInput by remember { mutableStateOf(false) }
  var customMethodDraft by remember { mutableStateOf("") }

  val methodOptions =
    remember(selectedApp, customMethodsAdded, editingWithdrawal, prefill) {
      val base = selectedApp?.supportedMethods.orEmpty().ifEmpty { listOf("Google Gift Card", "IMPS", "PayPal") }
      val extras =
        listOfNotNull(editingWithdrawal?.method, prefill?.method) + customMethodsAdded
      (base + extras).map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
    }

  var selectedMethod by
    remember(editingWithdrawal, prefill, initialApp) {
      mutableStateOf(
        editingWithdrawal?.method
          ?: prefill?.method?.takeIf { it.isNotBlank() }
          ?: initialApp?.defaultMethod
          ?: "Google Gift Card",
      )
    }

  // When user switches target app in Add mode, auto-select that app's defaultMethod
  LaunchedEffect(selectedApp?.compositeKey) {
    if (!isEditMode && prefill?.method.isNullOrBlank()) {
      selectedApp?.defaultMethod?.takeIf { it.isNotBlank() }?.let { selectedMethod = it }
    }
  }

  var utrText by
    remember(editingWithdrawal) {
      mutableStateOf(editingWithdrawal?.utrId.orEmpty())
    }

  var noteText by
    remember(editingWithdrawal, prefill) {
      mutableStateOf(editingWithdrawal?.note ?: prefill?.note.orEmpty())
    }

  val entryTimestamp = remember(editingWithdrawal) { editingWithdrawal?.timestamp ?: System.currentTimeMillis() }
  val entrySource = remember(editingWithdrawal, prefill) {
    editingWithdrawal?.source ?: prefill?.source ?: WithdrawalSources.MANUAL
  }
  val formattedTimestamp =
    remember(entryTimestamp) {
      SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(entryTimestamp))
    }

  var errorMsg by remember { mutableStateOf<String?>(null) }
  var confirmDelete by remember { mutableStateOf(false) }

  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedContainerColor = GlassPillInactive,
      unfocusedContainerColor = GlassPillInactive,
      focusedBorderColor = PureWhite.copy(alpha = 0.72f),
      unfocusedBorderColor = GlassBorderSoft,
      focusedTextColor = PureWhite,
      unfocusedTextColor = PureWhite,
      cursorColor = PureWhite,
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.Transparent,
    dragHandle = null,
  ) {
    OpaqueRoseSheet(modifier = Modifier.imePadding()) {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isEditMode) "Edit Withdrawal" else "Log Withdrawal",
              style = MaterialTheme.typography.headlineSmall,
              color = PureWhite,
            )
            Text(
              text =
                if (entrySource == WithdrawalSources.NOTIFICATION) "Pre-filled from notification suggestion"
                else "Track payout across Main Space, Island, or Dual App",
              style = MaterialTheme.typography.bodySmall,
              color = SubtleRoseText,
            )
          }
          GlassCircleButton(
            icon = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
            onClick = onDismiss,
            visualSize = 36.dp,
            iconSize = 18.dp,
          )
        }

        if (activeApps.isEmpty() && !isEditMode) {
          Text(
            text = "Add at least one app from the Apps tab ('Add from All Apps') before logging a withdrawal.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedRoseText,
          )
          Spacer(modifier = Modifier.height(10.dp))
        } else {
          // Tracked App Dropdown Picker
          Text("Tracked App", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          Box(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .background(GlassPillInactive, RoundedCornerShape(18.dp))
                  .border(BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(18.dp))
                  .clickable(enabled = !isEditMode && activeApps.isNotEmpty()) { appDropdownExpanded = true }
                  .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              val currentApp = selectedApp
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = currentApp?.appName ?: editingWithdrawal?.appPackageName?.substringAfterLast(".") ?: "Select an app",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  ProfileBadgePill(
                    profileKey = currentApp?.profileKey ?: editingWithdrawal?.appProfileKey ?: "MAIN",
                    profileLabel = currentApp?.profileLabel ?: editingWithdrawal?.appProfileKey ?: "MAIN",
                  )
                }
                if (currentApp != null) {
                  Text(
                    text = currentApp.companyName,
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleRoseText,
                    maxLines = 1,
                  )
                }
              }
              if (!isEditMode) {
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = PureWhite)
              }
            }

            DropdownMenu(
              expanded = appDropdownExpanded,
              onDismissRequest = { appDropdownExpanded = false },
              modifier = Modifier.background(OpaqueSheetMid),
            ) {
              activeApps.forEach { app ->
                DropdownMenuItem(
                  text = {
                    Column {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(app.appName, color = PureWhite, fontWeight = FontWeight.SemiBold)
                        ProfileBadgePill(profileKey = app.profileKey, profileLabel = app.profileLabel)
                      }
                      Text(app.companyName, style = MaterialTheme.typography.bodySmall, color = SubtleRoseText)
                    }
                  },
                  onClick = {
                    selectedApp = app
                    appDropdownExpanded = false
                  },
                )
              }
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
            placeholder = { Text("Enter amount", color = SubtleRoseText) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("log_amount_input"),
          )

          // Status pills
          Text("Status", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
                WithdrawalStatuses.PENDING to "Pending",
                WithdrawalStatuses.RECEIVED to "Received",
                WithdrawalStatuses.FAILED to "Failed",
              )
              .forEach { (key, label) ->
                ActivePillChip(
                  label = label,
                  selected = selectedStatus == key,
                  onClick = { selectedStatus = key },
                  testTag = "log_status_${key.lowercase()}",
                )
              }
          }

          // Dynamic Payout Method selector + quick + Custom
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Payout Method", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
            Text(
              text = if (showCustomMethodInput) "Hide Custom" else "+ Custom",
              style = MaterialTheme.typography.labelMedium,
              color = PureWhite,
              fontWeight = FontWeight.Bold,
              modifier =
                Modifier
                  .clip(CircleShape)
                  .clickable { showCustomMethodInput = !showCustomMethodInput }
                  .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            methodOptions.forEach { method ->
              ActivePillChip(
                label = method,
                selected = selectedMethod.equals(method, ignoreCase = true),
                onClick = { selectedMethod = method },
              )
            }
          }

          if (showCustomMethodInput) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = customMethodDraft,
                onValueChange = { customMethodDraft = it },
                placeholder = { Text("Custom method name", color = SubtleRoseText) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f),
              )
              GlassCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add custom method",
                onClick = {
                  val clean = customMethodDraft.trim()
                  if (clean.isNotEmpty()) {
                    customMethodsAdded = (customMethodsAdded + clean).distinctBy { it.lowercase() }
                    selectedMethod = clean
                    customMethodDraft = ""
                    showCustomMethodInput = false
                  }
                },
                visualSize = 40.dp,
                iconSize = 18.dp,
              )
            }
          }

          val hasCoinRate = selectedApp?.hasCoinRate == true
          val tierOptions =
            remember(selectedMethod, selectedApp?.compositeKey, selectedApp?.coinsPerPayoutUnit, selectedApp?.payoutUnitRupees) {
              PayoutTiers.forMethod(selectedMethod, selectedApp)
            }
          if (tierOptions.isNotEmpty()) {
            val activeApp = selectedApp
            val isPayPal = selectedMethod.contains("paypal", ignoreCase = true)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (hasCoinRate) "Quick Tiers" else "Quick Amounts",
                style = MaterialTheme.typography.labelMedium,
                color = MutedRoseText,
              )
              if (hasCoinRate && activeApp != null) {
                val rateUnitLabel =
                  if (activeApp.payoutUnitRupees % 1.0 == 0.0) activeApp.payoutUnitRupees.toLong().toString()
                  else activeApp.payoutUnitRupees.toString()
                Text(
                  text = "${PayoutTiers.formatCoins(activeApp.coinsPerPayoutUnit)} = ₹$rateUnitLabel",
                  style = MaterialTheme.typography.labelSmall,
                  color = SubtleRoseText,
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              tierOptions.forEach { tier ->
                val isSelected = amountText.trim().toDoubleOrNull() == tier.amountRupees
                Box(
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .defaultMinSize(minHeight = 48.dp)
                      .clip(RoundedCornerShape(16.dp))
                      .background(
                        color = if (isSelected) PureWhite else GlassPillInactive,
                        shape = RoundedCornerShape(16.dp),
                      )
                      .border(
                        border = BorderStroke(1.dp, if (isSelected) PureWhite else GlassBorderSoft),
                        shape = RoundedCornerShape(16.dp),
                      )
                      .clickable {
                        amountText = formatAmountInput(tier.amountRupees)
                        errorMsg = null
                        if (tier.noteHint.isNotEmpty() && noteText.isBlank()) {
                          noteText = tier.noteHint
                        }
                      }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = tier.primaryLabel,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = if (isSelected) DeepWineInk else PureWhite,
                      maxLines = 1,
                    )
                    if (hasCoinRate && !isPayPal && tier.coins > 0) {
                      Text(
                        text = "${PayoutTiers.formatCoins(tier.coins)} coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) DeepWineInk.copy(alpha = 0.78f) else SubtleRoseText,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }

          // Dedicated UTR / Transaction ID field
          OutlinedTextField(
            value = utrText,
            onValueChange = { utrText = it },
            label = { Text("UTR / Transaction ID (optional)", color = MutedRoseText) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth().testTag("withdrawal_utr_input"),
          )

          // Optional note (Redeem Code / Ref)
          OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Redeem Code / Note (optional)", color = MutedRoseText) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          // Timestamp indicator (preserved on edit)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SubtleRoseText, modifier = Modifier.size(14.dp))
            Text(
              text = if (isEditMode) "Logged $formattedTimestamp" else "Timestamp: $formattedTimestamp",
              style = MaterialTheme.typography.bodySmall,
              color = SubtleRoseText,
            )
          }

          errorMsg?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = GlowCoralRose)
          }

          Spacer(modifier = Modifier.height(4.dp))

          // Primary Save button + Delete button in Edit mode
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (isEditMode && editingWithdrawal != null) {
              Box(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
                    .testTag("delete_withdrawal_button")
                    .clip(CircleShape)
                    .background(StatusFailedBg, CircleShape)
                    .border(BorderStroke(1.dp, StatusFailedBorder), CircleShape)
                    .clickable { confirmDelete = true }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_delete_entry),
                  tint = StatusFailedText,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            Box(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .defaultMinSize(minHeight = 52.dp)
                  .testTag("save_withdrawal_button")
                  .clip(CircleShape)
                  .background(PureWhite, CircleShape)
                  .clickable {
                    val amount = amountText.trim().toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                      errorMsg = "Enter a valid amount greater than 0."
                      return@clickable
                    }
                    if (isEditMode && editingWithdrawal != null) {
                      onUpdateExisting(
                        editingWithdrawal.copy(
                          amount = amount,
                          method = selectedMethod.trim().ifEmpty { editingWithdrawal.method },
                          status = selectedStatus,
                          note = noteText.trim(),
                          utrId = utrText.trim(),
                        ),
                      )
                    } else {
                      val target = selectedApp
                      if (target == null) {
                        errorMsg = "Select a tracked app first."
                        return@clickable
                      }
                      onSaveNew(
                        target,
                        amount,
                        selectedMethod.trim().ifEmpty { target.defaultMethod },
                        selectedStatus,
                        noteText.trim(),
                        entryTimestamp,
                        entrySource,
                        utrText.trim(),
                      )
                    }
                  }
                  .padding(vertical = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (isEditMode) "Save Changes" else "Save Withdrawal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DeepWineInk,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
        }
      }
    }
  }

  if (confirmDelete && editingWithdrawal != null) {
    AlertDialog(
      onDismissRequest = { confirmDelete = false },
      containerColor = OpaqueSheetMid,
      titleContentColor = PureWhite,
      textContentColor = MutedRoseText,
      title = { Text("Delete withdrawal?") },
      text = { Text("This will permanently remove this entry from your local ledger.") },
      confirmButton = {
        TextButton(
          onClick = {
            confirmDelete = false
            onDeleteExisting(editingWithdrawal.id)
          },
        ) {
          Text("Delete", color = GlowCoralRose, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDelete = false }) {
          Text("Cancel", color = PureWhite)
        }
      },
    )
  }
}

private fun formatAmountInput(amount: Double): String =
  if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
