package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scanner.RayoleClassifier
import com.example.ui.ZafkielUiState
import com.example.ui.components.RoseGlassCard
import com.example.ui.components.ZafkielAppIcon
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleRoseText

@Composable
fun VaultSettingsScreen(
  uiState: ZafkielUiState,
  onToggleAppOpenAnimation: (Boolean) -> Unit,
  onToggleReduceMotion: (Boolean) -> Unit,
  onReplaySplash: () -> Unit,
  onSaveCustomKeywords: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var customKeywordsText by remember { mutableStateOf("") }
  LaunchedEffect(uiState.prefs.customKeywords) {
    customKeywordsText = uiState.prefs.customKeywords.joinToString(", ")
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Experience & Motion Settings
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GlowCoralRose, modifier = Modifier.size(18.dp))
            Text("Motion & Opening", style = MaterialTheme.typography.titleMedium, color = PureWhite)
          }

          SettingsToggleRow(
            title = "App Open Animation",
            subtitle = "Play the orbital frosted halo splash on cold start",
            checked = uiState.prefs.appOpenAnimationEnabled,
            onCheckedChange = onToggleAppOpenAnimation,
            testTag = "toggle_app_open_animation",
          )

          SettingsToggleRow(
            title = "Reduce Motion",
            subtitle = "Disable decorative ambient drift, orbit, and spring effects",
            checked = uiState.prefs.reduceMotion,
            onCheckedChange = onToggleReduceMotion,
            testTag = "toggle_reduce_motion",
          )

          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("replay_splash_button")
                .clip(CircleShape)
                .background(PureWhite, CircleShape)
                .clickable(onClick = onReplaySplash)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = DeepWineInk, modifier = Modifier.size(18.dp))
              Text(
                text = "Replay Splash",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = DeepWineInk,
              )
            }
          }
        }
      }
    }

    // 2. Multi-Profile Scanner Diagnostics
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.Layers, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
            Text("Profile Diagnostics", style = MaterialTheme.typography.titleMedium, color = PureWhite)
          }
          val d = uiState.diagnostics
          DiagnosticLine("Exposed OS Profiles", "${d.totalProfilesExposed}")
          DiagnosticLine("Main Space", if (d.hasMainSpace) "Detected" else "Unavailable")
          DiagnosticLine("Island / Work Profile", if (d.hasIslandProfile) "Detected" else "Not exposed")
          DiagnosticLine("OEM Dual App Profile", if (d.hasDualProfile) "Detected" else "Use 'Add Dual Copy'")
          DiagnosticLine("Scanned App Entries", "${d.totalInstalledEntries}")
        }
      }
    }

    // 3. Editable Earning Keywords
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = GlowCoralRose, modifier = Modifier.size(18.dp))
            Text("Scanner Keywords", style = MaterialTheme.typography.titleMedium, color = PureWhite)
          }
          Text(
            text = "Built-in: ${RayoleClassifier.DEFAULT_EARNING_KEYWORDS.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall,
            color = SubtleRoseText,
          )
          OutlinedTextField(
            value = customKeywordsText,
            onValueChange = { customKeywordsText = it },
            label = { Text("Custom keywords (comma-separated)", color = MutedRoseText) },
            placeholder = { Text("e.g., bonus, scratch, spin", color = SubtleRoseText) },
            shape = RoundedCornerShape(18.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassPillInactive,
                unfocusedContainerColor = GlassPillInactive,
                focusedBorderColor = PureWhite.copy(alpha = 0.65f),
                unfocusedBorderColor = GlassBorderSoft,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                cursorColor = PureWhite,
              ),
            modifier = Modifier.fillMaxWidth(),
          )
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 48.dp)
                .clip(CircleShape)
                .background(GlassPillInactive, CircleShape)
                .border(BorderStroke(1.dp, GlassBorderSoft), CircleShape)
                .clickable { onSaveCustomKeywords(customKeywordsText) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Rounded.Save, contentDescription = null, tint = PureWhite, modifier = Modifier.size(17.dp))
              Text("Save & Rescan", style = MaterialTheme.typography.labelLarge, color = PureWhite)
            }
          }
        }
      }
    }

    // 4. About Card with exact requested attribution
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth().testTag("about_card")) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = 0.14f))
                .border(BorderStroke(1.dp, GlassBorder), CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center,
          ) {
            ZafkielAppIcon(size = 44.dp)
          }
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Rounded.Info, contentDescription = null, tint = GlowCoralRose, modifier = Modifier.size(15.dp))
              Text("Zafkiel • Earning & Payout Hub", style = MaterialTheme.typography.titleSmall, color = PureWhite)
            }
            Text(
              text = stringResource(R.string.built_by_credit),
              style = MaterialTheme.typography.bodyMedium,
              color = MutedRoseText,
            )
            Text(
              text = "Foundation Build • Local Room Database",
              style = MaterialTheme.typography.bodySmall,
              color = SubtleRoseText,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SubtleRoseText)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = DeepWineInk,
          checkedTrackColor = PureWhite,
          uncheckedThumbColor = PureWhite.copy(alpha = 0.85f),
          uncheckedTrackColor = GlassPillInactive,
          uncheckedBorderColor = GlassBorderSoft,
        ),
    )
  }
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MutedRoseText)
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = PureWhite,
    )
  }
}
