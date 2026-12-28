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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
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
import com.example.data.local.AppRoles
import com.example.data.local.PayoutTiers
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppEntity
import com.example.ui.components.ActivePillChip
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.OpaqueRoseSheet
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText

private val BUILT_IN_METHODS = listOf("Google Gift Card", "IMPS", "PayPal", "UPI")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditAppSheet(
  app: TrackedAppEntity,
  allTrackedApps: List<TrackedAppEntity>,
  onDismiss: () -> Unit,
  onSave: (TrackedAppEntity) -> Unit,
  onAddDualAppCopy: (TrackedAppEntity) -> Unit,
  onSetExcluded: (TrackedAppEntity, Boolean) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember(app) { mutableStateOf(app.appName) }
  var company by remember(app) { mutableStateOf(app.companyName) }
  var role by remember(app) { mutableStateOf(app.appRole) }
  var linkedParentKey by remember(app) { mutableStateOf(app.linkedParentKey) }
  var milestone by remember(app) { mutableStateOf(app.milestoneNote) }
  var minWithdraw by remember(app) { mutableStateOf(app.minWithdrawal?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()) }

  var selectedMethods by remember(app) { mutableStateOf(app.supportedMethods.ifEmpty { listOf("Google Gift Card", "IMPS", "PayPal") }) }
  var defaultMethod by remember(app) { mutableStateOf(app.defaultMethod.ifBlank { selectedMethods.firstOrNull().orEmpty() }) }
  var customMethodDraft by remember { mutableStateOf("") }

  var coinsPerUnitText by remember(app) {
    mutableStateOf(if (app.hasCoinRate) app.coinsPerPayoutUnit.toString() else "")
  }
  var unitRupeesText by remember(app) {
    mutableStateOf(
      if (app.hasCoinRate) {
        if (app.payoutUnitRupees % 1.0 == 0.0) app.payoutUnitRupees.toLong().toString()
        else app.payoutUnitRupees.toString()
      } else {
        ""
      },
    )
  }
  var rateMode by remember(app) {
    mutableStateOf(
      when {
        !app.hasCoinRate -> "NONE"
        app.isEightThousandRate -> "8000"
        app.isTwoThousandRate -> "2000"
        else -> "CUSTOM"
      },
    )
  }

  // Candidate parent MAIN_PAYOUT apps across all profiles (Main Space, Island, Dual App)
  val parentCandidates =
    remember(allTrackedApps, app.compositeKey) {
      allTrackedApps
        .filter {
          !it.isExcluded &&
            it.appRole == AppRoles.MAIN_PAYOUT &&
            it.compositeKey != app.compositeKey
        }
        .sortedWith(
          compareBy<TrackedAppEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.appName }
            .thenBy { it.profileKey },
        )
    }

  val allMethodChoices =
    remember(selectedMethods) {
      (BUILT_IN_METHODS + selectedMethods).distinctBy { it.lowercase() }
    }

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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Edit App", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            Text(
              text = "${app.packageName} • ${app.profileLabel}",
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

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Display Name", color = MutedRoseText) },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = company,
          onValueChange = { company = it },
          label = { Text("Company / Publisher Name", color = MutedRoseText) },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        // Role toggle: MAIN_PAYOUT vs COMPANION_OFFERWALL
        Text("App Role", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ActivePillChip(
            label = "Main Payout",
            selected = role == AppRoles.MAIN_PAYOUT,
            onClick = {
              role = AppRoles.MAIN_PAYOUT
              linkedParentKey = null
            },
            testTag = "edit_role_main",
          )
          ActivePillChip(
            label = "Mega Offers",
            selected = role == AppRoles.COMPANION_OFFERWALL,
            onClick = { role = AppRoles.COMPANION_OFFERWALL },
            testTag = "edit_role_companion",
          )
        }

        // Linked Parent Main App picker & Milestone Note when COMPANION_OFFERWALL is active
        if (role == AppRoles.COMPANION_OFFERWALL) {
          Text(
            text = "Linked Parent Main App (All Profiles)",
            style = MaterialTheme.typography.labelMedium,
            color = MutedRoseText,
          )
          if (parentCandidates.isEmpty()) {
            Text(
              text = "No Main Payout apps found across your profiles yet.",
              style = MaterialTheme.typography.bodySmall,
              color = SubtleRoseText,
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ActivePillChip(
                label = "None",
                selected = linkedParentKey == null,
                onClick = { linkedParentKey = null },
              )
              parentCandidates.forEach { parent ->
                ActivePillChip(
                  label = "${parent.appName} (${parent.profileLabel})",
                  selected = linkedParentKey == parent.compositeKey,
                  onClick = { linkedParentKey = parent.compositeKey },
                )
              }
            }
          }

          OutlinedTextField(
            value = milestone,
            onValueChange = { milestone = it },
            label = { Text("Milestone Note (optional)", color = MutedRoseText) },
            placeholder = { Text("e.g., Complete Level 15 for coins", color = SubtleRoseText) },
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        // Supported Methods toggle chips
        Text("Supported Payout Methods", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          allMethodChoices.forEach { method ->
            val enabled = selectedMethods.any { it.equals(method, ignoreCase = true) }
            ActivePillChip(
              label = method,
              selected = enabled,
              onClick = {
                selectedMethods =
                  if (enabled && selectedMethods.size > 1) {
                    selectedMethods.filterNot { it.equals(method, ignoreCase = true) }
                  } else if (!enabled) {
                    selectedMethods + method
                  } else {
                    selectedMethods
                  }
                if (selectedMethods.none { it.equals(defaultMethod, ignoreCase = true) }) {
                  defaultMethod = selectedMethods.firstOrNull().orEmpty()
                }
              },
            )
          }
        }

        // Add custom method input
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = customMethodDraft,
            onValueChange = { customMethodDraft = it },
            placeholder = { Text("Add custom method…", color = SubtleRoseText) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.weight(1f),
          )
          GlassCircleButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Add method",
            onClick = {
              val clean = customMethodDraft.trim()
              if (clean.isNotEmpty() && selectedMethods.none { it.equals(clean, ignoreCase = true) }) {
                selectedMethods = selectedMethods + clean
                if (defaultMethod.isBlank()) defaultMethod = clean
                customMethodDraft = ""
              }
            },
            visualSize = 40.dp,
            iconSize = 18.dp,
          )
        }

        // Pick defaultMethod
        Text("Default Payout Method", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          selectedMethods.forEach { method ->
            ActivePillChip(
              label = method,
              selected = defaultMethod.equals(method, ignoreCase = true),
              onClick = { defaultMethod = method },
            )
          }
        }

        // Coin -> ₹ Rate section
        val parsedCoinsPerUnit =
          if (rateMode == "NONE") TrackedAppEntity.NO_COIN_RATE
          else coinsPerUnitText.trim().toIntOrNull()?.takeIf { it > 0 } ?: TrackedAppEntity.DEFAULT_COINS_PER_UNIT
        val parsedUnitRupees =
          if (rateMode == "NONE") 0.0
          else unitRupeesText.trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: TrackedAppEntity.DEFAULT_UNIT_RUPEES
        val liveRateLabel =
          if (rateMode == "NONE") "Direct ₹ (no coin conversion)"
          else "1 ₹ = ${PayoutTiers.formatCoinsPerRupee(parsedCoinsPerUnit.toDouble() / parsedUnitRupees)} coins"

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Coin → ₹ Rate", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
          Text(
            text = liveRateLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ActivePillChip(
            label = "Direct ₹ (None)",
            selected = rateMode == "NONE",
            onClick = {
              rateMode = "NONE"
              coinsPerUnitText = ""
              unitRupeesText = ""
            },
            testTag = "edit_rate_none",
          )
          ActivePillChip(
            label = "8000 = ₹25 (2700/2720)",
            selected = rateMode == "8000",
            onClick = {
              rateMode = "8000"
              coinsPerUnitText = "8000"
              unitRupeesText = "25"
            },
            testTag = "edit_rate_8000",
          )
          ActivePillChip(
            label = "2000 = ₹25 (675/680)",
            selected = rateMode == "2000",
            onClick = {
              rateMode = "2000"
              coinsPerUnitText = "2000"
              unitRupeesText = "25"
            },
            testTag = "edit_rate_2000",
          )
          ActivePillChip(
            label = "Custom",
            selected = rateMode == "CUSTOM",
            onClick = {
              rateMode = "CUSTOM"
              if (coinsPerUnitText.isBlank()) coinsPerUnitText = TrackedAppEntity.DEFAULT_COINS_PER_UNIT.toString()
              if (unitRupeesText.isBlank()) unitRupeesText = "25"
            },
            testTag = "edit_rate_custom",
          )
        }

        if (rateMode == "CUSTOM") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = coinsPerUnitText,
              onValueChange = { coinsPerUnitText = it.filter(Char::isDigit) },
              label = { Text("Coins per unit", color = MutedRoseText) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              colors = fieldColors,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = unitRupeesText,
              onValueChange = { unitRupeesText = it },
              label = { Text("Unit ₹", color = MutedRoseText) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              colors = fieldColors,
              modifier = Modifier.weight(0.75f),
            )
          }
        }

        OutlinedTextField(
          value = minWithdraw,
          onValueChange = { minWithdraw = it },
          label = { Text("Minimum Withdrawal ₹ (optional)", color = MutedRoseText) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        // Secondary actions: Add Dual App Copy + Hide/Exclude
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (app.profileKey == ProfileKeys.MAIN && !app.isExcluded) {
            SecondaryPillButton(
              label = "Add Dual Copy",
              icon = Icons.Rounded.ContentCopy,
              onClick = {
                onAddDualAppCopy(app)
                onDismiss()
              },
              modifier = Modifier.weight(1f),
            )
          }
          SecondaryPillButton(
            label = if (app.isExcluded) "Restore App" else "Hide App",
            icon = if (app.isExcluded) Icons.Rounded.Restore else Icons.Rounded.VisibilityOff,
            onClick = {
              onSetExcluded(app, !app.isExcluded)
              onDismiss()
            },
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .defaultMinSize(minHeight = 52.dp)
              .testTag("edit_app_save_button")
              .clip(CircleShape)
              .background(PureWhite, CircleShape)
              .clickable {
                val safeMethods = selectedMethods.ifEmpty { listOf("Google Gift Card", "IMPS", "PayPal") }
                val safeDefault =
                  safeMethods.firstOrNull { it.equals(defaultMethod, ignoreCase = true) }
                    ?: safeMethods.first()
                onSave(
                  app.copy(
                    appName = name.trim().ifEmpty { app.appName },
                    companyName = company.trim().ifEmpty { app.companyName },
                    appRole = role,
                    linkedParentKey = if (role == AppRoles.COMPANION_OFFERWALL) linkedParentKey else null,
                    supportedMethodsCsv = safeMethods.joinToString(", "),
                    defaultMethod = safeDefault,
                    minWithdrawal = minWithdraw.trim().toDoubleOrNull(),
                    milestoneNote = milestone.trim(),
                    coinsPerPayoutUnit = parsedCoinsPerUnit,
                    payoutUnitRupees = parsedUnitRupees,
                  ),
                )
              }
              .padding(vertical = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Save Changes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DeepWineInk,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}

@Composable
private fun SecondaryPillButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .defaultMinSize(minHeight = 48.dp)
        .clip(CircleShape)
        .background(GlassPillInactive, CircleShape)
        .border(BorderStroke(1.dp, GlassBorderSoft), CircleShape)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
    Spacer(modifier = Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.labelLarge, color = PureWhite, maxLines = 1)
  }
}
