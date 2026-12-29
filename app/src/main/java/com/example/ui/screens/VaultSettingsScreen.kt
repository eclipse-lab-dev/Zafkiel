package com.example.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.BuildConfig
import com.example.R
import com.example.data.local.ProfileKeys
import com.example.security.PayoutVaultProfile
import com.example.security.VaultAuthHelper
import com.example.ui.ZafkielUiState
import com.example.ui.components.ActivePillChip
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.RoseGlassCard
import com.example.ui.components.ScrollablePillRow
import com.example.ui.components.ZafkielAppIcon
import com.example.ui.theme.DeepWineInk
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSoft
import com.example.ui.theme.GlassPillInactive
import com.example.ui.theme.GlowCoralRose
import com.example.ui.theme.MutedRoseText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusReceivedText
import com.example.ui.theme.SubtleRoseText

@Composable
fun VaultSettingsScreen(
  uiState: ZafkielUiState,
  vaultProfiles: Map<String, PayoutVaultProfile>,
  vaultDecryptionErrors: Set<String>,
  vaultUnlocked: Boolean,
  isCheckingUpdates: Boolean,
  onSaveVaultProfile: (String, PayoutVaultProfile) -> Unit,
  onToggleVaultLock: (Boolean) -> Unit,
  onSetVaultUnlocked: (Boolean) -> Unit,
  onToggleAppOpenAnimation: (Boolean) -> Unit,
  onToggleReduceMotion: (Boolean) -> Unit,
  onReplaySplash: () -> Unit,
  onOpenHiddenApps: () -> Unit,
  onExportCsv: () -> Unit,
  onExportBackupJson: () -> Unit,
  onImportBackupJson: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onSaveCustomKeywords: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isLocked = uiState.prefs.vaultLockEnabled && !vaultUnlocked
  var selectedVaultKey by remember { mutableStateOf(ProfileKeys.MAIN) }
  var revealValues by remember { mutableStateOf(false) }

  val storedProfile = vaultProfiles[selectedVaultKey] ?: PayoutVaultProfile()
  var gmail by remember(selectedVaultKey, storedProfile) { mutableStateOf(storedProfile.gmail) }
  var phone by remember(selectedVaultKey, storedProfile) { mutableStateOf(storedProfile.phone) }
  var bankAccount by remember(selectedVaultKey, storedProfile) { mutableStateOf(storedProfile.bankAccount) }
  var ifsc by remember(selectedVaultKey, storedProfile) { mutableStateOf(storedProfile.ifsc) }
  var upiId by remember(selectedVaultKey, storedProfile) { mutableStateOf(storedProfile.upiId) }
  var paypalEmail by remember(selectedVaultKey, storedProfile) { mutableStateOf(storedProfile.paypalEmail) }

  val isIfscValid = PayoutVaultProfile.isIfscValid(ifsc)
  val hasDecryptError = vaultDecryptionErrors.contains(selectedVaultKey)
  val hiddenCount = remember(uiState.trackedApps) { uiState.trackedApps.count { it.isExcluded } }

  var customKeywordsText by remember { mutableStateOf("") }
  LaunchedEffect(uiState.prefs.customKeywords) {
    customKeywordsText = uiState.prefs.customKeywords.joinToString(", ")
  }

  val requestUnlock: () -> Unit = {
    val activity = context as? FragmentActivity
    if (activity == null) {
      onShowMessage("Unlock unavailable in this view")
    } else if (!VaultAuthHelper.canAuthenticate(context)) {
      onShowMessage("Set up a phone PIN/fingerprint in Android Settings first")
    } else {
      VaultAuthHelper.authenticate(
        activity = activity,
        onSuccess = { onSetVaultUnlocked(true) },
        onError = { msg -> onShowMessage(msg) },
      )
    }
  }

  val copySensitive: (String, String) -> Unit = { label, value ->
    if (value.isBlank()) {
      onShowMessage("No $label saved yet")
    } else {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      val clip = ClipData.newPlainText(label, value)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras =
          PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
          }
      }
      cm?.setPrimaryClip(clip)
      onShowMessage("$label copied securely")
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Encrypted Offline Payout Details Vault
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth().testTag("encrypted_vault_card")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = GlowCoralRose, modifier = Modifier.size(18.dp))
              Column {
                Text("Encrypted Payout Vault", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text("AES-256-GCM • Offline AndroidKeyStore", style = MaterialTheme.typography.labelSmall, color = SubtleRoseText)
              }
            }
            if (!isLocked) {
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (uiState.prefs.vaultLockEnabled) {
                  GlassCircleButton(
                    icon = Icons.Rounded.LockOpen,
                    contentDescription = "Lock vault",
                    onClick = {
                      revealValues = false
                      onSetVaultUnlocked(false)
                    },
                    visualSize = 36.dp,
                    iconSize = 18.dp,
                    testTag = "vault_lock_now_button",
                  )
                }
                GlassCircleButton(
                  icon = if (revealValues) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = if (revealValues) "Hide values" else "Show values",
                  onClick = { revealValues = !revealValues },
                  visualSize = 36.dp,
                  iconSize = 18.dp,
                  testTag = "vault_reveal_toggle",
                )
              }
            }
          }

          if (isLocked) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = GlowCoralRose,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = "Vault is locked",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Verify with fingerprint or device PIN to view, copy, or edit saved payout details.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedRoseText,
              )
              Spacer(modifier = Modifier.size(4.dp))
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("unlock_vault_button")
                    .clip(CircleShape)
                    .background(PureWhite, CircleShape)
                    .clickable(onClick = requestUnlock)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Unlock Vault",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = DeepWineInk,
                )
              }
            }
          } else {
            // Profile switcher pills
            ScrollablePillRow(modifier = Modifier.padding(horizontal = 0.dp)) {
              listOf(
                  ProfileKeys.MAIN to "Main Account",
                  ProfileKeys.ISLAND to "Island Account",
                  ProfileKeys.DUAL_APP to "Dual App",
                )
                .forEach { (key, label) ->
                  ActivePillChip(
                    label = label,
                    selected = selectedVaultKey == key,
                    onClick = { selectedVaultKey = key },
                    testTag = "vault_profile_${key.lowercase()}",
                  )
                }
            }

            if (hasDecryptError) {
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlowCoralRose.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .border(BorderStroke(1.dp, GlowCoralRose.copy(alpha = 0.55f)), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = GlowCoralRose, modifier = Modifier.size(18.dp))
                Text(
                  text = "Saved Keystore data for this profile could not be decrypted (key may have reset). Saving will overwrite it.",
                  style = MaterialTheme.typography.labelSmall,
                  color = PureWhite,
                )
              }
            }

            VaultCopyField(
              label = "Gmail",
              value = gmail,
              revealed = revealValues,
              keyboardType = KeyboardType.Email,
              onValueChange = { gmail = it },
              onCopy = { copySensitive("Gmail", gmail) },
            )
            VaultCopyField(
              label = "Phone",
              value = phone,
              revealed = revealValues,
              keyboardType = KeyboardType.Phone,
              onValueChange = { phone = it },
              onCopy = { copySensitive("Phone", phone) },
            )
            VaultCopyField(
              label = "Bank Account",
              value = bankAccount,
              revealed = revealValues,
              keyboardType = KeyboardType.Number,
              onValueChange = { bankAccount = it },
              onCopy = { copySensitive("Bank Account", bankAccount) },
            )
            VaultCopyField(
              label = "IFSC Code (11 chars)",
              value = ifsc,
              revealed = revealValues,
              keyboardType = KeyboardType.Ascii,
              isError = ifsc.isNotEmpty() && !isIfscValid,
              supportingText =
                when {
                  ifsc.isEmpty() -> null
                  isIfscValid -> "Valid 11-character IFSC format"
                  ifsc.length < 11 -> "${ifsc.length}/11 characters — format: 4 letters, 0, 6 alphanumeric"
                  else -> "Invalid IFSC format (4 letters, '0', 6 letters/digits)"
                },
              supportingColor = if (isIfscValid) StatusReceivedText else GlowCoralRose,
              onValueChange = { ifsc = PayoutVaultProfile.normalizeIfsc(it) },
              onCopy = { copySensitive("IFSC", ifsc) },
            )
            VaultCopyField(
              label = "UPI ID",
              value = upiId,
              revealed = revealValues,
              keyboardType = KeyboardType.Email,
              onValueChange = { upiId = it },
              onCopy = { copySensitive("UPI ID", upiId) },
            )
            VaultCopyField(
              label = "PayPal Email",
              value = paypalEmail,
              revealed = revealValues,
              keyboardType = KeyboardType.Email,
              onValueChange = { paypalEmail = it },
              onCopy = { copySensitive("PayPal Email", paypalEmail) },
            )

            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .defaultMinSize(minHeight = 50.dp)
                  .testTag("save_vault_button")
                  .clip(CircleShape)
                  .background(if (isIfscValid) PureWhite else PureWhite.copy(alpha = 0.45f), CircleShape)
                  .clickable {
                    if (!isIfscValid) {
                      onShowMessage("Fix the IFSC code before saving (4 letters, 0, 6 alphanumeric)")
                      return@clickable
                    }
                    onSaveVaultProfile(
                      selectedVaultKey,
                      PayoutVaultProfile(
                        gmail = gmail,
                        phone = phone,
                        bankAccount = bankAccount,
                        ifsc = ifsc,
                        upiId = upiId,
                        paypalEmail = paypalEmail,
                      ),
                    )
                  }
                  .padding(vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Save, contentDescription = null, tint = DeepWineInk, modifier = Modifier.size(18.dp))
                Text("Save Vault", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = DeepWineInk)
              }
            }
          }
        }
      }
    }

    // 2. Security, Motion & Utilities
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GlowCoralRose, modifier = Modifier.size(18.dp))
            Text("Security, Motion & Backup", style = MaterialTheme.typography.titleMedium, color = PureWhite)
          }
          SettingsToggleRow(
            title = "Lock Vault with Biometric / PIN",
            subtitle = "Require fingerprint or screen lock before opening the Vault",
            checked = uiState.prefs.vaultLockEnabled,
            onCheckedChange = { enable ->
              if (enable && !VaultAuthHelper.canAuthenticate(context)) {
                onShowMessage("Enable a phone PIN or fingerprint in Android Settings first")
              } else {
                onToggleVaultLock(enable)
              }
            },
            testTag = "toggle_vault_lock",
          )
          SettingsToggleRow(
            title = "App Open Animation",
            subtitle = "Play the orbital frosted halo splash on cold start",
            checked = uiState.prefs.appOpenAnimationEnabled,
            onCheckedChange = onToggleAppOpenAnimation,
            testTag = "toggle_app_open_animation",
          )
          SettingsToggleRow(
            title = "Reduce Motion",
            subtitle = "Disable ambient drift, orbit, and spring animations",
            checked = uiState.prefs.reduceMotion,
            onCheckedChange = onToggleReduceMotion,
            testTag = "toggle_reduce_motion",
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionPill("Replay Splash", Icons.Rounded.PlayArrow, onReplaySplash, Modifier.weight(1f))
            ActionPill("Hidden ($hiddenCount)", Icons.Rounded.VisibilityOff, onOpenHiddenApps, Modifier.weight(1f))
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionPill("Backup JSON", Icons.Rounded.FileDownload, onExportBackupJson, Modifier.weight(1f))
            ActionPill("Restore JSON", Icons.Rounded.FileUpload, onImportBackupJson, Modifier.weight(1f))
          }
          ActionPill("Export Ledger CSV", Icons.Rounded.FileDownload, onExportCsv, Modifier.fillMaxWidth())
          ActionPill(
            label = if (isCheckingUpdates) "Checking for Updates…" else "Check for Updates",
            icon = Icons.Rounded.SystemUpdateAlt,
            onClick = { if (!isCheckingUpdates) onCheckForUpdates() },
            modifier = Modifier.fillMaxWidth().testTag("check_updates_button"),
          )
        }
      }
    }

    // 3. Scanner Keywords
    item {
      RoseGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Custom Earning Keywords", style = MaterialTheme.typography.titleMedium, color = PureWhite)
          OutlinedTextField(
            value = customKeywordsText,
            onValueChange = { customKeywordsText = it },
            label = { Text("Comma-separated keywords", color = MutedRoseText) },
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
          ActionPill("Save & Rescan", Icons.Rounded.Save, { onSaveCustomKeywords(customKeywordsText) }, Modifier.fillMaxWidth())
        }
      }
    }

    // 4. About Card (exact requested attribution)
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
              text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • Offline Vault & Room DB",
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
private fun VaultCopyField(
  label: String,
  value: String,
  revealed: Boolean,
  keyboardType: KeyboardType,
  isError: Boolean = false,
  supportingText: String? = null,
  supportingColor: androidx.compose.ui.graphics.Color = SubtleRoseText,
  onValueChange: (String) -> Unit,
  onCopy: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(label, color = MutedRoseText) },
      singleLine = true,
      isError = isError,
      visualTransformation = if (revealed || value.isEmpty()) VisualTransformation.None else PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
      supportingText =
        if (supportingText != null) {
          { Text(supportingText, color = supportingColor, style = MaterialTheme.typography.labelSmall) }
        } else {
          null
        },
      shape = RoundedCornerShape(18.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = GlassPillInactive,
          unfocusedContainerColor = GlassPillInactive,
          focusedBorderColor = PureWhite.copy(alpha = 0.72f),
          unfocusedBorderColor = GlassBorderSoft,
          errorBorderColor = GlowCoralRose,
          focusedTextColor = PureWhite,
          unfocusedTextColor = PureWhite,
          cursorColor = PureWhite,
        ),
      modifier = Modifier.weight(1f),
    )
    GlassCircleButton(
      icon = Icons.Rounded.ContentCopy,
      contentDescription = "Copy $label",
      onClick = onCopy,
      visualSize = 38.dp,
      iconSize = 17.dp,
    )
  }
}

@Composable
private fun ActionPill(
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
        .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
    Spacer(modifier = Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.labelLarge, color = PureWhite, maxLines = 1)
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
