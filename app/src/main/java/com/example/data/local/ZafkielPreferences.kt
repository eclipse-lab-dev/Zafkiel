package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ZafkielPrefsState(
  val appOpenAnimationEnabled: Boolean = true,
  val reduceMotion: Boolean = false,
  val notificationAutoCaptureEnabled: Boolean = false,
  val customKeywords: List<String> = emptyList(),
  val customMethods: List<String> = emptyList(),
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
      notificationAutoCaptureEnabled = prefs.getBoolean(KEY_NOTIF_AUTO_CAPTURE, false),
      customKeywords = keywords,
      customMethods = methods,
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

  fun setNotificationAutoCaptureEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_NOTIF_AUTO_CAPTURE, enabled).apply()
    _state.value = _state.value.copy(notificationAutoCaptureEnabled = enabled)
  }

  fun setCustomKeywords(keywords: List<String>) {
    val cleaned = keywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
    prefs.edit().putString(KEY_CUSTOM_KEYWORDS, cleaned.joinToString(",")).apply()
    _state.value = _state.value.copy(customKeywords = cleaned)
  }

  fun addCustomMethod(method: String) {
    val trimmed = method.trim()
    if (trimmed.isEmpty()) return
    val updated = (_state.value.customMethods + trimmed).distinctBy { it.lowercase() }
    prefs.edit().putString(KEY_CUSTOM_METHODS, updated.joinToString(",")).apply()
    _state.value = _state.value.copy(customMethods = updated)
  }

  companion object {
    private const val PREFS_NAME = "zafkiel_prefs"
    private const val KEY_APP_OPEN_ANIM = "app_open_animation_enabled"
    private const val KEY_REDUCE_MOTION = "reduce_motion"
    private const val KEY_NOTIF_AUTO_CAPTURE = "notification_auto_capture_enabled"
    private const val KEY_CUSTOM_KEYWORDS = "custom_keywords_csv"
    private const val KEY_CUSTOM_METHODS = "custom_methods_csv"
  }
}
