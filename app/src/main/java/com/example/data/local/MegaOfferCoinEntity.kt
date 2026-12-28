package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mega_offer_coins")
data class MegaOfferCoinEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val parentAppPackageName: String,
  val parentAppProfileKey: String,
  val companionAppPackageName: String,
  val companionAppProfileKey: String,
  val companionAppName: String,
  val shownCoins: Int,
  val actualCoins: Int,
  val rupeeValue: Double,
  val offerType: String = OfferCoinTypes.MEGA_OFFER,
  val timestamp: Long = System.currentTimeMillis(),
  val note: String = "",
) {
  val parentCompositeKey: String
    get() = "$parentAppPackageName::$parentAppProfileKey"

  val companionCompositeKey: String
    get() = "$companionAppPackageName::$companionAppProfileKey"

  val bonusDiff: Int
    get() = actualCoins - shownCoins
}

object OfferCoinTypes {
  const val MEGA_OFFER = "MEGA_OFFER"
  const val REVIEW_EARN = "REVIEW_EARN"
  const val VIEW_EARN = "VIEW_EARN"
  const val OTHER = "OTHER"

  val ALL = listOf(MEGA_OFFER, REVIEW_EARN, VIEW_EARN, OTHER)

  fun label(type: String): String =
    when (type) {
      MEGA_OFFER -> "Mega Offer"
      REVIEW_EARN -> "Review Earn"
      VIEW_EARN -> "View Earn"
      else -> "Other"
    }
}
