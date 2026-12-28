package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
  tableName = "tracked_apps",
  primaryKeys = ["packageName", "profileKey"],
)
data class TrackedAppEntity(
  val packageName: String,
  val profileKey: String,
  val profileLabel: String,
  val appName: String,
  val companyName: String,
  val appRole: String,
  val linkedParentKey: String? = null,
  val supportedMethodsCsv: String,
  val defaultMethod: String,
  val minWithdrawal: Double? = null,
  val milestoneNote: String = "",
  val isExcluded: Boolean = false,
  val isManualAdd: Boolean = false,
  val lastScannedAt: Long = System.currentTimeMillis(),
  @ColumnInfo(defaultValue = "8000")
  val coinsPerPayoutUnit: Int = DEFAULT_COINS_PER_UNIT,
  @ColumnInfo(defaultValue = "25.0")
  val payoutUnitRupees: Double = DEFAULT_UNIT_RUPEES,
) {
  val compositeKey: String
    get() = "$packageName::$profileKey"

  val supportedMethods: List<String>
    get() =
      supportedMethodsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

  val hasCoinRate: Boolean
    get() = coinsPerPayoutUnit > 0 && payoutUnitRupees > 0.0

  val coinsPerRupee: Double
    get() =
      if (hasCoinRate) {
        coinsPerPayoutUnit.toDouble() / payoutUnitRupees
      } else {
        DEFAULT_COINS_PER_UNIT.toDouble() / DEFAULT_UNIT_RUPEES
      }

  val isTwoThousandRate: Boolean
    get() = coinsPerPayoutUnit == RATE_2000_COINS && payoutUnitRupees == DEFAULT_UNIT_RUPEES

  val isEightThousandRate: Boolean
    get() = coinsPerPayoutUnit == DEFAULT_COINS_PER_UNIT && payoutUnitRupees == DEFAULT_UNIT_RUPEES

  val defaultShownCoins: Int
    get() =
      when {
        isTwoThousandRate -> 675
        isEightThousandRate -> 2700
        else -> Math.round(8.4375 * coinsPerRupee).toInt()
      }

  val defaultActualCoins: Int
    get() =
      when {
        isTwoThousandRate -> 680
        isEightThousandRate -> 2720
        else -> Math.round(8.5 * coinsPerRupee).toInt()
      }

  fun coinsToRupees(coins: Int): Double {
    val cpr = coinsPerRupee
    return if (cpr > 0.0) coins.toDouble() / cpr else 0.0
  }

  companion object {
    const val NO_COIN_RATE = 0
    const val DEFAULT_COINS_PER_UNIT = 8000
    const val RATE_2000_COINS = 2000
    const val DEFAULT_UNIT_RUPEES = 25.0
  }
}

object ProfileKeys {
  const val MAIN = "MAIN"
  const val ISLAND = "ISLAND"
  const val DUAL_APP = "DUAL_APP"

  fun defaultLabel(profileKey: String): String =
    when (profileKey) {
      ISLAND -> "Island"
      DUAL_APP -> "Dual App"
      else -> "Main Space"
    }
}

object AppRoles {
  const val MAIN_PAYOUT = "MAIN_PAYOUT"
  const val COMPANION_OFFERWALL = "COMPANION_OFFERWALL"
}
