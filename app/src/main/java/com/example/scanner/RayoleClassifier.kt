package com.example.scanner

import com.example.data.local.AppRoles
import com.example.data.local.PlayStoreMetaCacheEntity
import com.example.data.local.TrackedAppEntity
import java.util.Locale

data class AppClassification(
  val isEarningMatch: Boolean,
  val companyName: String,
  val appRole: String,
  val supportedMethods: List<String>,
  val defaultMethod: String,
  val suggestedReason: String,
)

object RayoleClassifier {
  const val RAYOLE_SOFTWARE = "Rayole Software"
  const val RAYOLE_OPINION = "Rayole Opinion"
  const val CASHCRAFT_GAMES = "CashCraft Games LLC"
  const val RAYOLE_GAMES = "Rayole Games"

  val RAYOLE_MAIN_METHODS = listOf("Google Gift Card", "IMPS", "PayPal")
  val DEFAULT_UNIVERSAL_METHODS = listOf("IMPS", "Google Gift Card", "PayPal")
  val DEFAULT_EARNING_KEYWORDS =
    listOf("earn", "cash", "reward", "redeem", "coin", "quiz", "money", "paisa")

  private val RAYOLE_GROUPS = listOf(RAYOLE_SOFTWARE, RAYOLE_OPINION, CASHCRAFT_GAMES, RAYOLE_GAMES)

  fun classify(
    app: InstalledAppInfo,
    meta: PlayStoreMetaCacheEntity? = null,
    customKeywords: List<String> = emptyList(),
  ): AppClassification {
    val pkgLower = app.packageName.lowercase(Locale.ROOT)
    val nameLower = app.appName.lowercase(Locale.ROOT)
    val devLower = meta?.developerName.orEmpty().lowercase(Locale.ROOT)
    val categoryLower = meta?.category.orEmpty().lowercase(Locale.ROOT)

    // 1. Rayole 4-group publisher classification
    val matchedRayoleGroup =
      when {
        devLower.contains("rayole games") || pkgLower.contains("rayolegames") ||
          (pkgLower.contains("rayole") && (nameLower.contains("game") || categoryLower.contains("game"))) ->
          RAYOLE_GAMES
        devLower.contains("cashcraft") || pkgLower.contains("cashcraft") || nameLower.contains("cashcraft") ->
          CASHCRAFT_GAMES
        devLower.contains("rayole opinion") || pkgLower.contains("opinion") && pkgLower.contains("rayole") ||
          nameLower.contains("rayole opinion") ->
          RAYOLE_OPINION
        devLower.contains("rayole software") || devLower.contains("rayole") || pkgLower.contains("rayole") ->
          RAYOLE_SOFTWARE
        else -> null
      }

    if (matchedRayoleGroup != null) {
      val role =
        if (matchedRayoleGroup == RAYOLE_GAMES) {
          AppRoles.COMPANION_OFFERWALL
        } else {
          AppRoles.MAIN_PAYOUT
        }
      return AppClassification(
        isEarningMatch = true,
        companyName = matchedRayoleGroup,
        appRole = role,
        supportedMethods = RAYOLE_MAIN_METHODS,
        defaultMethod = RAYOLE_MAIN_METHODS.first(),
        suggestedReason = "Matched $matchedRayoleGroup",
      )
    }

    // 2. Universal non-Rayole keyword matching + Play Store enrichment hint
    val allKeywords =
      (DEFAULT_EARNING_KEYWORDS + customKeywords.map { it.trim().lowercase(Locale.ROOT) })
        .filter { it.isNotEmpty() }
        .distinct()

    val matchedKeyword =
      allKeywords.firstOrNull { kw ->
        nameLower.contains(kw) || pkgLower.contains(kw) || devLower.contains(kw)
      }

    if (matchedKeyword != null || meta?.isEarningSuspected == true) {
      val company =
        meta?.developerName?.takeIf { it.isNotBlank() } ?: "Other Earning"
      return AppClassification(
        isEarningMatch = true,
        companyName = company,
        appRole = AppRoles.MAIN_PAYOUT,
        supportedMethods = DEFAULT_UNIVERSAL_METHODS,
        defaultMethod = DEFAULT_UNIVERSAL_METHODS.first(),
        suggestedReason =
          if (matchedKeyword != null) "Keyword: $matchedKeyword" else "Play Store earning signal",
      )
    }

    return AppClassification(
      isEarningMatch = false,
      companyName = meta?.developerName?.takeIf { it.isNotBlank() } ?: "Installed Apps",
      appRole = AppRoles.MAIN_PAYOUT,
      supportedMethods = DEFAULT_UNIVERSAL_METHODS,
      defaultMethod = DEFAULT_UNIVERSAL_METHODS.first(),
      suggestedReason = "General app",
    )
  }

  fun isRayoleGroup(companyName: String): Boolean =
    RAYOLE_GROUPS.any { it.equals(companyName.trim(), ignoreCase = true) }

  fun suggestLinkedParentKey(
    companion: TrackedAppEntity,
    candidates: List<TrackedAppEntity>,
  ): String? {
    if (companion.appRole != AppRoles.COMPANION_OFFERWALL) return null
    val sameProfileMain =
      candidates.filter {
        !it.isExcluded &&
          it.appRole == AppRoles.MAIN_PAYOUT &&
          it.profileKey == companion.profileKey
      }
    return sameProfileMain.firstOrNull { isRayoleGroup(it.companyName) }?.compositeKey
      ?: sameProfileMain.firstOrNull()?.compositeKey
  }
}
