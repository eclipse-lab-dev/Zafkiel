package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.example.data.local.AppRoles
import com.example.data.local.MegaOfferCoinEntity
import com.example.data.local.OfferCoinTypes
import com.example.data.local.PayoutTiers
import com.example.data.local.TrackedAppEntity
import com.example.scanner.RayoleClassifier
import com.example.ui.components.ActivePillChip
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OpaqueRoseSheet
import com.example.ui.components.ProfileBadgePill
import com.example.ui.components.formatRupees
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.OpaqueSheetMid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusReceivedBg
import com.example.ui.theme.StatusReceivedBorder
import com.example.ui.theme.StatusReceivedText
import com.example.ui.theme.SubtleRoseText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogOfferCoinsSheet(
  companionApp: TrackedAppEntity,
  allTrackedApps: List<TrackedAppEntity>,
  existingLogs: List<MegaOfferCoinEntity>,
  onDismiss: () -> Unit,
  onSave: (
    parentApp: TrackedAppEntity,
    shownCoins: Int,
    actualCoins: Int,
    offerType: String,
    note: String,
    timestamp: Long,
  ) -> Unit,
  onDeleteLog: (Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val parentCandidates =
    remember(allTrackedApps, companionApp.profileKey) {
      val activeMains =
        allTrackedApps.filter {
          !it.isExcluded && it.appRole == AppRoles.MAIN_PAYOUT
        }
      val sameProfile = activeMains.filter { it.profileKey == companionApp.profileKey }
      sameProfile.ifEmpty { activeMains }
    }

  val initialParent =
    remember(companionApp, parentCandidates) {
      val linked =
        companionApp.linkedParentKey?.let { key ->
          parentCandidates.firstOrNull { it.compositeKey == key }
        }
      val suggested =
        RayoleClassifier.suggestLinkedParentKey(companionApp, parentCandidates)?.let { key ->
          parentCandidates.firstOrNull { it.compositeKey == key }
        }
      linked ?: suggested ?: parentCandidates.firstOrNull()
    }

  var selectedParent by remember(initialParent) { mutableStateOf(initialParent) }
  var parentDropdownExpanded by remember { mutableStateOf(false) }

  var shownCoinsText by
    remember(initialParent) {
      mutableStateOf((initialParent?.defaultShownCoins ?: 2700).toString())
    }
  var actualCoinsText by
    remember(initialParent) {
      mutableStateOf((initialParent?.defaultActualCoins ?: 2720).toString())
    }

  // Re-prefill shown/actual coins whenever user switches parent app
  LaunchedEffect(selectedParent?.compositeKey) {
    selectedParent?.let { parent ->
      shownCoinsText = parent.defaultShownCoins.toString()
      actualCoinsText = parent.defaultActualCoins.toString()
    }
  }

  var selectedOfferType by remember { mutableStateOf(OfferCoinTypes.MEGA_OFFER) }
  var noteText by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val entryTimestamp = remember { System.currentTimeMillis() }
  val formattedTimestamp =
    remember(entryTimestamp) {
      SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(entryTimestamp))
    }

  val parsedShown = shownCoinsText.trim().toIntOrNull() ?: 0
  val parsedActual = actualCoinsText.trim().toIntOrNull() ?: 0
  val bonusDiff = parsedActual - parsedShown
  val calculatedRupees = selectedParent?.coinsToRupees(parsedActual) ?: 0.0

  val appsByKey =
    remember(allTrackedApps) { allTrackedApps.associateBy { it.compositeKey } }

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
              text = "Log OfferPro Coins",
              style = MaterialTheme.typography.headlineSmall,
              color = PureWhite,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = companionApp.appName,
                style = MaterialTheme.typography.bodySmall,
                color = SubtleRoseText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              ProfileBadgePill(
                profileKey = companionApp.profileKey,
                profileLabel = companionApp.profileLabel,
              )
            }
          }
          GlassCircleButton(
            icon = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
            onClick = onDismiss,
            visualSize = 36.dp,
            iconSize = 18.dp,
          )
        }

        if (parentCandidates.isEmpty()) {
          Text(
            text = "Add at least one Main Payout app first so coins can be credited to its payout rate.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedRoseText,
          )
          Spacer(modifier = Modifier.height(8.dp))
        } else {
          // Parent Main App picker
          Text(
            text = "Credit to Main Payout App",
            style = MaterialTheme.typography.labelMedium,
            color = MutedRoseText,
          )
          Box(modifier = Modifier.fillMaxWidth()) {
            val currentParent = selectedParent
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .background(GlassPillInactive, RoundedCornerShape(18.dp))
                  .border(BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(18.dp))
                  .clickable { parentDropdownExpanded = true }
                  .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = currentParent?.appName ?: "Select parent app",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  if (currentParent != null) {
                    ProfileBadgePill(
                      profileKey = currentParent.profileKey,
                      profileLabel = currentParent.profileLabel,
                    )
                  }
                }
                if (currentParent != null) {
                  val unitRs =
                    if (currentParent.payoutUnitRupees % 1.0 == 0.0) {
                      currentParent.payoutUnitRupees.toLong().toString()
                    } else {
                      currentParent.payoutUnitRupees.toString()
                    }
                  Text(
                    text =
                      "${currentParent.companyName} • ${PayoutTiers.formatCoins(currentParent.coinsPerPayoutUnit)} = ₹$unitRs",
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleRoseText,
                    maxLines = 1,
                  )
                }
              }
              Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = PureWhite)
            }

            DropdownMenu(
              expanded = parentDropdownExpanded,
              onDismissRequest = { parentDropdownExpanded = false },
              modifier = Modifier.background(OpaqueSheetMid),
            ) {
              parentCandidates.forEach { parent ->
                val unitRs =
                  if (parent.payoutUnitRupees % 1.0 == 0.0) parent.payoutUnitRupees.toLong().toString()
                  else parent.payoutUnitRupees.toString()
                DropdownMenuItem(
                  text = {
                    Column {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(parent.appName, color = PureWhite, fontWeight = FontWeight.SemiBold)
                        ProfileBadgePill(
                          profileKey = parent.profileKey,
                          profileLabel = parent.profileLabel,
                        )
                      }
                      Text(
                        text =
                          "${parent.companyName} • ${PayoutTiers.formatCoins(parent.coinsPerPayoutUnit)} = ₹$unitRs",
                        style = MaterialTheme.typography.bodySmall,
                        color = SubtleRoseText,
                      )
                    }
                  },
                  onClick = {
                    selectedParent = parent
                    parentDropdownExpanded = false
                  },
                )
              }
            }
          }

          // Shown Coins & Actual Coins side by side
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = shownCoinsText,
              onValueChange = {
                shownCoinsText = it.filter(Char::isDigit)
                errorMsg = null
              },
              label = { Text("Shown Coins", color = MutedRoseText) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              colors = fieldColors,
              modifier = Modifier.weight(1f).testTag("offer_shown_coins_input"),
            )
            OutlinedTextField(
              value = actualCoinsText,
              onValueChange = {
                actualCoinsText = it.filter(Char::isDigit)
                errorMsg = null
              },
              label = { Text("Actual Coins", color = MutedRoseText) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              colors = fieldColors,
              modifier = Modifier.weight(1f).testTag("offer_actual_coins_input"),
            )
          }

          // Live Bonus Diff & Rupee Value preview bar
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(StatusReceivedBg, RoundedCornerShape(16.dp))
                .border(BorderStroke(1.dp, StatusReceivedBorder), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "Bonus Diff",
                style = MaterialTheme.typography.labelSmall,
                color = SubtleRoseText,
              )
              Text(
                text = if (bonusDiff >= 0) "+$bonusDiff coins" else "$bonusDiff coins",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = StatusReceivedText,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Estimated Value",
                style = MaterialTheme.typography.labelSmall,
                color = SubtleRoseText,
              )
              Text(
                text = formatRupees(calculatedRupees),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
              )
            }
          }

          // Offer Type pills
          Text("Offer Type", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OfferCoinTypes.ALL.forEach { type ->
              ActivePillChip(
                label = OfferCoinTypes.label(type),
                selected = selectedOfferType == type,
                onClick = { selectedOfferType = type },
                testTag = "offer_type_${type.lowercase(Locale.ROOT)}",
              )
            }
          }

          OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Note (optional)", color = MutedRoseText) },
            placeholder = { Text("e.g., Level 10 bonus, review credited", color = SubtleRoseText) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SubtleRoseText, modifier = Modifier.size(14.dp))
            Text(
              text = "Timestamp: $formattedTimestamp",
              style = MaterialTheme.typography.bodySmall,
              color = SubtleRoseText,
            )
          }

          errorMsg?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = GlowCoralRose)
          }

          // Save button
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 52.dp)
                .testTag("save_offer_coins_button")
                .clip(CircleShape)
                .background(PureWhite, CircleShape)
                .clickable {
                  val targetParent = selectedParent
                  if (targetParent == null) {
                    errorMsg = "Select a Main Payout parent app first."
                    return@clickable
                  }
                  if (parsedActual <= 0) {
                    errorMsg = "Enter Actual Coins greater than 0."
                    return@clickable
                  }
                  onSave(
                    targetParent,
                    parsedShown.coerceAtLeast(0),
                    parsedActual,
                    selectedOfferType,
                    noteText.trim(),
                    entryTimestamp,
                  )
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Save Offer Coins",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = DeepWineInk,
            )
          }
        }

        // Repeatable log history for this companion app
        if (existingLogs.isNotEmpty()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Recent Logs (${existingLogs.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MutedRoseText,
          )
          val logDateFormatter = remember { SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()) }
          existingLogs.take(10).forEach { log ->
            val parentName = appsByKey[log.parentCompositeKey]?.appName ?: log.parentAppPackageName.substringAfterLast(".")
            val dateStr = logDateFormatter.format(Date(log.timestamp))
            val diffLabel = if (log.bonusDiff >= 0) "+${log.bonusDiff}" else "${log.bonusDiff}"
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(GlassPillInactive, RoundedCornerShape(16.dp))
                  .border(BorderStroke(0.8.dp, GlassBorderSoft), RoundedCornerShape(16.dp))
                  .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "${PayoutTiers.formatCoins(log.actualCoins)} coins ($diffLabel) • ${formatRupees(log.rupeeValue)}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = PureWhite,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    buildString {
                      append(OfferCoinTypes.label(log.offerType))
                      append(" → ")
                      append(parentName)
                      append(" • ")
                      append(dateStr)
                      if (log.note.isNotBlank()) {
                        append(" • ")
                        append(log.note)
                      }
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = SubtleRoseText,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              GlassCircleButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete offer coin log",
                onClick = { onDeleteLog(log.id) },
                visualSize = 34.dp,
                iconSize = 16.dp,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}
