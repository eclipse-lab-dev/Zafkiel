package com.example.data.local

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
) {
  val compositeKey: String
    get() = "$packageName::$profileKey"

  val supportedMethods: List<String>
    get() =
      supportedMethodsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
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
