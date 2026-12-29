package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ZafkielPrefsState(
  val appOpenAnimationEnabled: Boolean = true,
  val reduceMotion: Boolean = false,
  val vaultLockEnabled: Boolean = false,
  val customKeywords: List<String> = emptyList(),
  val customMethods: List<String> = emptyList(),
  val rayolePresetV2Applied: Boolean = false,
  val rayolePresetV3Applied: Boolean = false,
)

class ZafkielPreferences(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _state = MutableStateFlow(readState())
  val state: StateFlow<ZafkielPrefsState> = _state.asStateFlow()

  private fun readState(): ZafkielPrefsState {
    val keywords =
      prefs
        .getString(KEY_CUSTOM_KEYWORDS, "")
        .orEmpty()
        .split(",")
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
    val methods =
      prefs
        .getString(KEY_CUSTOM_METHODS, "")
        .orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return ZafkielPrefsState(
      appOpenAnimationEnabled = prefs.getBoolean(KEY_APP_OPEN_ANIM, true),
      reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, false),
      vaultLockEnabled = prefs.getBoolean(KEY_VAULT_LOCK_ENABLED, false),
      customKeywords = keywords,
      customMethods = methods,
      rayolePresetV2Applied = prefs.getBoolean(KEY_RAYOLE_PRESET_V2_APPLIED, false),
      rayolePresetV3Applied = prefs.getBoolean(KEY_RAYOLE_PRESET_V3_APPLIED, false),
    )
  }

  fun setAppOpenAnimationEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_APP_OPEN_ANIM, enabled).apply()
    _state.value = _state.value.copy(appOpenAnimationEnabled = enabled)
  }

  fun setReduceMotion(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_REDUCE_MOTION, enabled).apply()
    _state.value = _state.value.copy(reduceMotion = enabled)
  }

  fun setVaultLockEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_VAULT_LOCK_ENABLED, enabled).apply()
    _state.value = _state.value.copy(vaultLockEnabled = enabled)
  }

  fun setCustomKeywords(keywords: List<String>) {
    val cleaned = keywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
    prefs.edit().putString(KEY_CUSTOM_KEYWORDS, cleaned.joinToString(",")).apply()
    _state.value = _state.value.copy(customKeywords = cleaned)
  }

  fun mergeCustomKeywords(keywords: List<String>) {
    val merged = (_state.value.customKeywords + keywords.map { it.trim().lowercase() })
      .filter { it.isNotEmpty() }
      .distinct()
    prefs.edit().putString(KEY_CUSTOM_KEYWORDS, merged.joinToString(",")).apply()
    _state.value = _state.value.copy(customKeywords = merged)
  }

  fun addCustomMethod(method: String) {
    val trimmed = method.trim()
    if (trimmed.isEmpty()) return
    val updated = (_state.value.customMethods + trimmed).distinctBy { it.lowercase() }
    prefs.edit().putString(KEY_CUSTOM_METHODS, updated.joinToString(",")).apply()
    _state.value = _state.value.copy(customMethods = updated)
  }

  fun mergeCustomMethods(methods: List<String>) {
    val updated = (_state.value.customMethods + methods.map { it.trim() })
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
    prefs.edit().putString(KEY_CUSTOM_METHODS, updated.joinToString(",")).apply()
    _state.value = _state.value.copy(customMethods = updated)
  }

  fun markRayolePresetV2Applied() {
    prefs.edit().putBoolean(KEY_RAYOLE_PRESET_V2_APPLIED, true).apply()
    _state.value = _state.value.copy(rayolePresetV2Applied = true)
  }

  fun markRayolePresetV3Applied() {
    prefs.edit().putBoolean(KEY_RAYOLE_PRESET_V3_APPLIED, true).apply()
    _state.value = _state.value.copy(rayolePresetV3Applied = true)
  }

  companion object {
    private const val PREFS_NAME = "zafkiel_prefs"
    private const val KEY_APP_OPEN_ANIM = "app_open_animation_enabled"
    private const val KEY_REDUCE_MOTION = "reduce_motion"
    private const val KEY_VAULT_LOCK_ENABLED = "vault_lock_enabled"
    private const val KEY_CUSTOM_KEYWORDS = "custom_keywords_csv"
    private const val KEY_CUSTOM_METHODS = "custom_methods_csv"
    private const val KEY_RAYOLE_PRESET_V2_APPLIED = "rayole_preset_v2_applied"
    private const val KEY_RAYOLE_PRESET_V3_APPLIED = "rayole_preset_v3_applied"
  }
}
