package com.example.data.local

import java.text.NumberFormat
import java.util.Locale

data class PayoutTierOption(
  val primaryLabel: String,
  val coins: Int,
  val amountRupees: Double,
  val noteHint: String = "",
)

object PayoutTiers {
  private val GOOGLE_GIFT_CARD_RUPEES = listOf(15, 30, 50, 100, 250)
  private val IMPS_RUPEES = listOf(25, 50, 100, 150, 250)
  private val DIRECT_RUPEE_TIERS = listOf(10, 25, 50, 100, 250, 500)
  private val PAYPAL_USD_TIERS =
    listOf(
      5 to 128_000,
      10 to 256_000,
      15 to 384_000,
      20 to 512_000,
    )

  fun forMethod(method: String, app: TrackedAppEntity?): List<PayoutTierOption> {
    val normalized = method.trim().lowercase(Locale.ROOT)
    if (app?.hasCoinRate != true) {
      return if (normalized.contains("paypal")) {
        PAYPAL_USD_TIERS.map { (usd, _) ->
          PayoutTierOption(
            primaryLabel = "$$usd",
            coins = 0,
            amountRupees = (usd * 80).toDouble(),
            noteHint = "PayPal $$usd",
          )
        }
      } else {
        DIRECT_RUPEE_TIERS.map { rs ->
          PayoutTierOption(
            primaryLabel = "₹$rs",
            coins = 0,
            amountRupees = rs.toDouble(),
          )
        }
      }
    }

    val coinsPerRupee = app.coinsPerRupee
    val scaleFrom8000 = coinsPerRupee / 320.0

    return when {
      normalized.contains("google") || normalized.contains("gift") -> {
        GOOGLE_GIFT_CARD_RUPEES.map { rs ->
          val coins = Math.round(rs * coinsPerRupee).toInt()
          PayoutTierOption(
            primaryLabel = "₹$rs",
            coins = coins,
            amountRupees = rs.toDouble(),
          )
        }
      }
      normalized.contains("imps") -> {
        IMPS_RUPEES.map { rs ->
          val coins = Math.round(rs * coinsPerRupee).toInt()
          PayoutTierOption(
            primaryLabel = "₹$rs",
            coins = coins,
            amountRupees = rs.toDouble(),
          )
        }
      }
      normalized.contains("paypal") -> {
        PAYPAL_USD_TIERS.map { (usd, baseCoins) ->
          val displayCoins =
            if (app?.isEightThousandRate != false) baseCoins
            else Math.round(baseCoins * scaleFrom8000).toInt()
          // At standard 8000 = ₹25 (320 coins/₹), 128,000 coins = ₹400 ($5 @ ₹80/$).
          val rupeeEquivalent = (usd * 80).toDouble()
          PayoutTierOption(
            primaryLabel = "$$usd (${formatCoins(displayCoins)})",
            coins = displayCoins,
            amountRupees = rupeeEquivalent,
            noteHint = "PayPal $$usd",
          )
        }
      }
      else -> emptyList()
    }
  }

  fun formatCoins(coins: Int): String =
    NumberFormat.getNumberInstance(Locale("en", "US")).format(coins)

  fun formatCoinsPerRupee(coinsPerRupee: Double): String {
    return if (coinsPerRupee % 1.0 == 0.0) {
      coinsPerRupee.toLong().toString()
    } else {
      String.format(Locale.US, "%.1f", coinsPerRupee)
    }
  }
}
