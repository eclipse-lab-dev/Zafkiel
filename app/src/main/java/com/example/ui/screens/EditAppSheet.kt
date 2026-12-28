package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppRoles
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditAppSheet(
  app: TrackedAppEntity,
  onDismiss: () -> Unit,
  onSave: (TrackedAppEntity) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember(app) { mutableStateOf(app.appName) }
  var company by remember(app) { mutableStateOf(app.companyName) }
  var role by remember(app) { mutableStateOf(app.appRole) }
  var methodsCsv by remember(app) { mutableStateOf(app.supportedMethodsCsv) }
  var minWithdraw by remember(app) { mutableStateOf(app.minWithdrawal?.toString().orEmpty()) }
  var milestone by remember(app) { mutableStateOf(app.milestoneNote) }

  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedContainerColor = GlassPillInactive,
      unfocusedContainerColor = GlassPillInactive,
      focusedBorderColor = PureWhite.copy(alpha = 0.7f),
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
          Column {
            Text("Edit App", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            Text("${app.packageName} • ${app.profileLabel}", style = MaterialTheme.typography.bodySmall, color = SubtleRoseText)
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
          label = { Text("Company / Group", color = MutedRoseText) },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("App Role", style = MaterialTheme.typography.labelMedium, color = MutedRoseText)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ActivePillChip(
            label = "Main Payout",
            selected = role == AppRoles.MAIN_PAYOUT,
            onClick = { role = AppRoles.MAIN_PAYOUT },
          )
          ActivePillChip(
            label = "Mega Offers",
            selected = role == AppRoles.COMPANION_OFFERWALL,
            onClick = { role = AppRoles.COMPANION_OFFERWALL },
          )
        }

        OutlinedTextField(
          value = methodsCsv,
          onValueChange = { methodsCsv = it },
          label = { Text("Supported Methods (comma-separated)", color = MutedRoseText) },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = minWithdraw,
          onValueChange = { minWithdraw = it },
          label = { Text("Min Withdrawal ₹ (optional)", color = MutedRoseText) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = milestone,
          onValueChange = { milestone = it },
          label = { Text("Milestone Note (optional)", color = MutedRoseText) },
          shape = RoundedCornerShape(18.dp),
          colors = fieldColors,
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .defaultMinSize(minHeight = 52.dp)
              .clip(CircleShape)
              .background(PureWhite, CircleShape)
              .clickable {
                val cleanMethods =
                  methodsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                onSave(
                  app.copy(
                    appName = name.trim().ifEmpty { app.appName },
                    companyName = company.trim().ifEmpty { app.companyName },
                    appRole = role,
                    supportedMethodsCsv = cleanMethods.joinToString(", ").ifEmpty { app.supportedMethodsCsv },
                    defaultMethod = cleanMethods.firstOrNull() ?: app.defaultMethod,
                    minWithdrawal = minWithdraw.trim().toDoubleOrNull(),
                    milestoneNote = milestone.trim(),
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
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}
