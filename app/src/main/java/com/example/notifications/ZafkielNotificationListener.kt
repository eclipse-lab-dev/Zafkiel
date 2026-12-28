package com.example.notifications

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.ProfileKeys
import com.example.data.local.ZafkielPreferences
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PayoutSuggestion(
  val id: String,
  val packageName: String,
  val profileKey: String,
  val title: String,
  val snippet: String,
  val detectedAmount: Double?,
  val detectedMethod: String?,
  val timestamp: Long,
)

/**
 * In-memory reactive queue shared between NotificationListenerService and the UI layer.
 * Holds only non-sensitive parsed payout suggestions from tracked earning apps.
 */
object PayoutSuggestionHub {
  private const val MAX_SUGGESTIONS = 10

  private val _suggestions = MutableStateFlow<List<PayoutSuggestion>>(emptyList())
  val suggestions: StateFlow<List<PayoutSuggestion>> = _suggestions.asStateFlow()

  @Volatile var trackedPackages: Set<String> = emptySet()

  fun post(suggestion: PayoutSuggestion) {
    val existing = _suggestions.value
    val dedupKey = "${suggestion.packageName}:${suggestion.detectedAmount}:${suggestion.title}"
    val filtered =
      existing.filterNot {
        "${it.packageName}:${it.detectedAmount}:${it.title}" == dedupKey &&
          (suggestion.timestamp - it.timestamp) < 60_000L
      }
    _suggestions.value = (listOf(suggestion) + filtered).take(MAX_SUGGESTIONS)
  }

  fun dismiss(id: String) {
    _suggestions.value = _suggestions.value.filterNot { it.id == id }
  }

  fun clearAll() {
    _suggestions.value = emptyList()
  }
}

/**
 * Optional standard NotificationListenerService (NEVER AccessibilityService).
 * Extracts payout amount hints from notifications belonging to tracked apps
 * or containing explicit withdrawal/payout keywords.
 */
class ZafkielNotificationListener : NotificationListenerService() {
  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn?.notification ?: return
    val pkg = sbn.packageName ?: return
    if (pkg == applicationContext.packageName) return

    val prefs = ZafkielPreferences(applicationContext).state.value
    if (!prefs.notificationAutoCaptureEnabled) return

    val extras = notification.extras ?: return
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
    val text =
      (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
          ?: extras.getCharSequence(Notification.EXTRA_TEXT))
        ?.toString()
        .orEmpty()
        .trim()
    if (title.isBlank() && text.isBlank()) return

    val combinedLower = "$title $text".lowercase(Locale.ROOT)
    val isTrackedApp = PayoutSuggestionHub.trackedPackages.contains(pkg)
    val hasPayoutKeyword = PAYOUT_KEYWORDS.any { combinedLower.contains(it) }

    if (!isTrackedApp && !hasPayoutKeyword) return
    if (isTrackedApp && !hasPayoutKeyword && extractRupeeAmount(combinedLower) == null) return

    val amount = extractRupeeAmount("$title $text")
    val method = detectMethod(combinedLower)
    val profileKey =
      runCatching {
        val myHandle = android.os.Process.myUserHandle()
        if (sbn.user == myHandle) ProfileKeys.MAIN else ProfileKeys.ISLAND
      }.getOrDefault(ProfileKeys.MAIN)

    PayoutSuggestionHub.post(
      PayoutSuggestion(
        id = "${pkg}_${sbn.postTime}",
        packageName = pkg,
        profileKey = profileKey,
        title = title.ifBlank { pkg.substringAfterLast(".") },
        snippet = text.take(140),
        detectedAmount = amount,
        detectedMethod = method,
        timestamp = sbn.postTime,
      ),
    )
  }

  private fun extractRupeeAmount(raw: String): Double? {
    val match = AMOUNT_REGEX.find(raw) ?: return null
    val cleaned = match.groupValues.getOrNull(1)?.replace(",", "")?.trim() ?: return null
    return cleaned.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 1_000_000.0 }
  }

  private fun detectMethod(lower: String): String? =
    when {
      lower.contains("gift card") || lower.contains("google play") -> "Google Gift Card"
      lower.contains("imps") -> "IMPS"
      lower.contains("paypal") -> "PayPal"
      lower.contains("upi") -> "UPI"
      else -> null
    }

  companion object {
    private val PAYOUT_KEYWORDS =
      listOf("withdrawal", "withdraw", "redeem", "credited", "imps", "gift card", "payout")

    private val AMOUNT_REGEX =
      Regex("""(?:₹|rs\.?|inr)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)

    fun isListenerPermissionGranted(context: Context): Boolean =
      runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
      }.getOrDefault(false)

    fun openListenerSettings(context: Context) {
      val intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(intent) }
    }
  }
}
