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
  val coinsPerPayoutUnit: Int = TrackedAppEntity.NO_COIN_RATE,
  val payoutUnitRupees: Double = 0.0,
)

data class RayoleAppPreset(
  val companyName: String,
  val appRole: String,
  val coinsPerPayoutUnit: Int,
  val payoutUnitRupees: Double,
  val matchedName: String,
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

  // CashCraft Games LLC — 2000 coins = ₹25 (Shown 675, Actual 680 = ₹8.5)
  private val CASHCRAFT_2000_NAMES =
    listOf(
      "Cash Panda",
      "Cash Mafia",
      "Cash Rocket 2",
      "Tap & Earn 2",
      "Cash Romeo",
      "Cash Monkey",
      "Cash Jungle",
      "Cash Thug",
    )

  // Rayole Opinion — 8000 coins = ₹25 (Shown 2700, Actual 2720 = ₹8.5)
  private val RAYOLE_OPINION_8000_NAMES =
    listOf(
      "Solve & Earn",
      "Tap Rush",
    )

  // Rayole Software — 8000 coins = ₹25 (Shown 2700, Actual 2720 = ₹8.5)
  private val RAYOLE_SOFTWARE_8000_NAMES =
    listOf(
      "Emoji Cash",
      "Basket Rewards",
    )

  // CashCraft Games LLC — 8000 coins = ₹25 (Shown 2700, Actual 2720 = ₹8.5)
  private val CASHCRAFT_8000_NAMES =
    listOf(
      "Count & Earn 2",
      "Match Ninja",
      "Puzzle Master",
    )

  // Rayole Games — OfferPro Mega Offer companion apps (NOT direct withdrawal apps)
  val RAYOLE_GAMES_COMPANION_NAMES =
    listOf(
      "Sort Master",
      "Color Link",
      "Match Play 3D",
      "Gold Miner",
      "Flying Emoji",
      "Jungle Escape",
      "Knife Ninja",
      "Bird Climb",
      "Basket Shot",
      "Stack Blocks",
      "Umbrella Escape",
      "Tap Jump",
      "Dungeon Escape",
      "Basket Dunk",
      "Cube Jump",
      "Bouncy Cube",
      "Bouncy Ball 2",
      "Ball Hop",
      "Spin Rush",
      "Spiral Smash",
      "Birdy Jump",
      "Marble ZigZag",
    )

  private fun compactKey(raw: String): String =
    raw
      .lowercase(Locale.ROOT)
      .replace(" and ", "")
      .replace("&", "")
      .replace(Regex("[^a-z0-9]"), "")

  private fun matchesPresetName(appKey: String, presetName: String): Boolean {
    val presetKey = compactKey(presetName)
    if (presetKey.isNotEmpty() && appKey.contains(presetKey)) return true
    if (presetName.contains("&")) {
      val andKey = compactKey(presetName.replace("&", "and"))
      if (andKey.isNotEmpty() && appKey.contains(andKey)) return true
    }
    return false
  }

  fun isRayoleCompany(companyName: String): Boolean =
    RAYOLE_GROUPS.any { it.equals(companyName.trim(), ignoreCase = true) }

  fun matchPresetByName(appName: String): RayoleAppPreset? {
    val appKey = compactKey(appName)
    if (appKey.isEmpty()) return null

    CASHCRAFT_2000_NAMES.firstOrNull { matchesPresetName(appKey, it) }?.let { matched ->
      return RayoleAppPreset(
        companyName = CASHCRAFT_GAMES,
        appRole = AppRoles.MAIN_PAYOUT,
        coinsPerPayoutUnit = TrackedAppEntity.RATE_2000_COINS,
        payoutUnitRupees = TrackedAppEntity.DEFAULT_UNIT_RUPEES,
        matchedName = matched,
      )
    }

    RAYOLE_OPINION_8000_NAMES.firstOrNull { matchesPresetName(appKey, it) }?.let { matched ->
      return RayoleAppPreset(
        companyName = RAYOLE_OPINION,
        appRole = AppRoles.MAIN_PAYOUT,
        coinsPerPayoutUnit = TrackedAppEntity.DEFAULT_COINS_PER_UNIT,
        payoutUnitRupees = TrackedAppEntity.DEFAULT_UNIT_RUPEES,
        matchedName = matched,
      )
    }

    RAYOLE_SOFTWARE_8000_NAMES.firstOrNull { matchesPresetName(appKey, it) }?.let { matched ->
      return RayoleAppPreset(
        companyName = RAYOLE_SOFTWARE,
        appRole = AppRoles.MAIN_PAYOUT,
        coinsPerPayoutUnit = TrackedAppEntity.DEFAULT_COINS_PER_UNIT,
        payoutUnitRupees = TrackedAppEntity.DEFAULT_UNIT_RUPEES,
        matchedName = matched,
      )
    }

    CASHCRAFT_8000_NAMES.firstOrNull { matchesPresetName(appKey, it) }?.let { matched ->
      return RayoleAppPreset(
        companyName = CASHCRAFT_GAMES,
        appRole = AppRoles.MAIN_PAYOUT,
        coinsPerPayoutUnit = TrackedAppEntity.DEFAULT_COINS_PER_UNIT,
        payoutUnitRupees = TrackedAppEntity.DEFAULT_UNIT_RUPEES,
        matchedName = matched,
      )
    }

    RAYOLE_GAMES_COMPANION_NAMES.firstOrNull { matchesPresetName(appKey, it) }?.let { matched ->
      return RayoleAppPreset(
        companyName = RAYOLE_GAMES,
        appRole = AppRoles.COMPANION_OFFERWALL,
        coinsPerPayoutUnit = TrackedAppEntity.DEFAULT_COINS_PER_UNIT,
        payoutUnitRupees = TrackedAppEntity.DEFAULT_UNIT_RUPEES,
        matchedName = matched,
      )
    }

    return null
  }

  fun classify(
    app: InstalledAppInfo,
    meta: PlayStoreMetaCacheEntity? = null,
    customKeywords: List<String> = emptyList(),
  ): AppClassification {
    // 0. Exact pre-configured Rayole 15 main payout apps & 22 OfferPro companion apps
    matchPresetByName(app.appName)?.let { preset ->
      return AppClassification(
        isEarningMatch = true,
        companyName = preset.companyName,
        appRole = preset.appRole,
        supportedMethods = RAYOLE_MAIN_METHODS,
        defaultMethod = RAYOLE_MAIN_METHODS.first(),
        suggestedReason = "Preset: ${preset.matchedName} (${preset.companyName})",
        coinsPerPayoutUnit = preset.coinsPerPayoutUnit,
        payoutUnitRupees = preset.payoutUnitRupees,
      )
    }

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
        coinsPerPayoutUnit = TrackedAppEntity.DEFAULT_COINS_PER_UNIT,
        payoutUnitRupees = TrackedAppEntity.DEFAULT_UNIT_RUPEES,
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
        coinsPerPayoutUnit = TrackedAppEntity.NO_COIN_RATE,
        payoutUnitRupees = 0.0,
      )
    }

    return AppClassification(
      isEarningMatch = false,
      companyName = meta?.developerName?.takeIf { it.isNotBlank() } ?: "Installed Apps",
      appRole = AppRoles.MAIN_PAYOUT,
      supportedMethods = DEFAULT_UNIVERSAL_METHODS,
      defaultMethod = DEFAULT_UNIVERSAL_METHODS.first(),
      suggestedReason = "General app",
      coinsPerPayoutUnit = TrackedAppEntity.NO_COIN_RATE,
      payoutUnitRupees = 0.0,
    )
  }

  fun isRayoleGroup(companyName: String): Boolean = isRayoleCompany(companyName)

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
