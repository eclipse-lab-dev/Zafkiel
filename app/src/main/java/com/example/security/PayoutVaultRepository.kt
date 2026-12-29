package com.example.security

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.ProfileKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class PayoutVaultProfile(
  val gmail: String = "",
  val phone: String = "",
  val bankAccount: String = "",
  val ifsc: String = "",
  val upiId: String = "",
  val paypalEmail: String = "",
) {
  val hasAnyValue: Boolean
    get() =
      gmail.isNotBlank() ||
        phone.isNotBlank() ||
        bankAccount.isNotBlank() ||
        ifsc.isNotBlank() ||
        upiId.isNotBlank() ||
        paypalEmail.isNotBlank()

  companion object {
    val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")

    fun normalizeIfsc(input: String): String =
      input.uppercase().filter { it.isLetterOrDigit() }.take(11)

    fun isIfscValid(ifsc: String): Boolean = ifsc.isEmpty() || IFSC_REGEX.matches(ifsc)
  }
}

/**
 * Offline encrypted payout details vault storing independent profiles for
 * MAIN, ISLAND, and DUAL_APP in app-private storage using AndroidKeyStore AES-256-GCM.
 */
class PayoutVaultRepository(
  context: Context,
  private val crypto: PayoutVaultCrypto = PayoutVaultCrypto(),
) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _decryptionErrorProfiles = MutableStateFlow<Set<String>>(emptySet())
  val decryptionErrorProfiles: StateFlow<Set<String>> = _decryptionErrorProfiles.asStateFlow()

  private val _profiles = MutableStateFlow(loadAllProfiles())
  val profiles: StateFlow<Map<String, PayoutVaultProfile>> = _profiles.asStateFlow()

  private fun loadAllProfiles(): Map<String, PayoutVaultProfile> {
    val failed = mutableSetOf<String>()
    val map =
      listOf(ProfileKeys.MAIN, ProfileKeys.ISLAND, ProfileKeys.DUAL_APP).associateWith { key ->
        val (profile, decryptFailed) = readProfile(key)
        if (decryptFailed) failed.add(key)
        profile
      }
    _decryptionErrorProfiles.value = failed
    return map
  }

  private fun readProfile(profileKey: String): Pair<PayoutVaultProfile, Boolean> {
    val encrypted = prefs.getString(storageKey(profileKey), null).orEmpty()
    if (encrypted.isBlank()) return PayoutVaultProfile() to false
    val jsonString = crypto.decrypt(encrypted) ?: return PayoutVaultProfile() to true
    return runCatching {
      val json = JSONObject(jsonString)
      PayoutVaultProfile(
        gmail = json.optString("gmail", ""),
        phone = json.optString("phone", ""),
        bankAccount = json.optString("bankAccount", ""),
        ifsc = PayoutVaultProfile.normalizeIfsc(json.optString("ifsc", "")),
        upiId = json.optString("upiId", ""),
        paypalEmail = json.optString("paypalEmail", ""),
      ) to false
    }.getOrDefault(PayoutVaultProfile() to true)
  }

  suspend fun saveProfile(profileKey: String, data: PayoutVaultProfile): Boolean =
    withContext(Dispatchers.IO) {
      val normalized = data.copy(ifsc = PayoutVaultProfile.normalizeIfsc(data.ifsc))
      val json =
        JSONObject()
          .put("gmail", normalized.gmail.trim())
          .put("phone", normalized.phone.trim())
          .put("bankAccount", normalized.bankAccount.trim())
          .put("ifsc", normalized.ifsc)
          .put("upiId", normalized.upiId.trim())
          .put("paypalEmail", normalized.paypalEmail.trim())
          .toString()

      val encrypted = crypto.encrypt(json) ?: return@withContext false
      prefs.edit().putString(storageKey(profileKey), encrypted).apply()

      val updated = _profiles.value.toMutableMap()
      updated[profileKey] = normalized.copy(
        gmail = normalized.gmail.trim(),
        phone = normalized.phone.trim(),
        bankAccount = normalized.bankAccount.trim(),
        upiId = normalized.upiId.trim(),
        paypalEmail = normalized.paypalEmail.trim(),
      )
      _profiles.value = updated
      if (_decryptionErrorProfiles.value.contains(profileKey)) {
        _decryptionErrorProfiles.value = _decryptionErrorProfiles.value - profileKey
      }
      true
    }

  private fun storageKey(profileKey: String): String = "vault_enc_$profileKey"

  companion object {
    const val PREFS_NAME = "zafkiel_payout_vault"
  }
}
