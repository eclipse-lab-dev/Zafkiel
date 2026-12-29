package com.example.data

import com.example.data.local.MegaOfferCoinEntity
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
  val schemaVersion: Int,
  val exportedAt: Long,
  val trackedApps: List<TrackedAppEntity>,
  val withdrawals: List<WithdrawalEntity>,
  val megaOfferCoins: List<MegaOfferCoinEntity>,
  val customKeywords: List<String>,
  val customMethods: List<String>,
)

/**
 * Offline JSON backup/restore serializer for tracked apps, withdrawal ledger (including UTR),
 * offer coin logs, and user preferences. Intentionally excludes Keystore-encrypted vault secrets.
 */
object BackupManager {
  const val CURRENT_SCHEMA_VERSION = 1

  fun encode(
    trackedApps: List<TrackedAppEntity>,
    withdrawals: List<WithdrawalEntity>,
    megaOfferCoins: List<MegaOfferCoinEntity>,
    customKeywords: List<String>,
    customMethods: List<String>,
    exportedAt: Long = System.currentTimeMillis(),
  ): String {
    val root = JSONObject()
    root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
    root.put("app", "Zafkiel")
    root.put("exportedAt", exportedAt)

    val appsArray = JSONArray()
    trackedApps.forEach { app ->
      appsArray.put(
        JSONObject()
          .put("packageName", app.packageName)
          .put("profileKey", app.profileKey)
          .put("profileLabel", app.profileLabel)
          .put("appName", app.appName)
          .put("companyName", app.companyName)
          .put("appRole", app.appRole)
          .put("linkedParentKey", app.linkedParentKey ?: JSONObject.NULL)
          .put("supportedMethodsCsv", app.supportedMethodsCsv)
          .put("defaultMethod", app.defaultMethod)
          .put("minWithdrawal", app.minWithdrawal ?: JSONObject.NULL)
          .put("milestoneNote", app.milestoneNote)
          .put("isExcluded", app.isExcluded)
          .put("isManualAdd", app.isManualAdd)
          .put("lastScannedAt", app.lastScannedAt)
          .put("coinsPerPayoutUnit", app.coinsPerPayoutUnit)
          .put("payoutUnitRupees", app.payoutUnitRupees),
      )
    }
    root.put("trackedApps", appsArray)

    val withdrawalsArray = JSONArray()
    withdrawals.forEach { w ->
      withdrawalsArray.put(
        JSONObject()
          .put("appPackageName", w.appPackageName)
          .put("appProfileKey", w.appProfileKey)
          .put("amount", w.amount)
          .put("method", w.method)
          .put("status", w.status)
          .put("timestamp", w.timestamp)
          .put("note", w.note)
          .put("source", w.source)
          .put("utrId", w.utrId),
      )
    }
    root.put("withdrawals", withdrawalsArray)

    val coinsArray = JSONArray()
    megaOfferCoins.forEach { c ->
      coinsArray.put(
        JSONObject()
          .put("parentAppPackageName", c.parentAppPackageName)
          .put("parentAppProfileKey", c.parentAppProfileKey)
          .put("companionAppPackageName", c.companionAppPackageName)
          .put("companionAppProfileKey", c.companionAppProfileKey)
          .put("companionAppName", c.companionAppName)
          .put("shownCoins", c.shownCoins)
          .put("actualCoins", c.actualCoins)
          .put("rupeeValue", c.rupeeValue)
          .put("offerType", c.offerType)
          .put("timestamp", c.timestamp)
          .put("note", c.note),
      )
    }
    root.put("megaOfferCoins", coinsArray)

    root.put("customKeywords", JSONArray(customKeywords))
    root.put("customMethods", JSONArray(customMethods))

    return root.toString(2)
  }

  fun decode(rawJson: String): Result<BackupPayload> =
    runCatching {
      require(rawJson.isNotBlank()) { "Backup file is empty." }
      val root = JSONObject(rawJson)
      val schemaVersion = root.optInt("schemaVersion", 0)
      require(schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
        "Unsupported backup schema version: $schemaVersion"
      }

      val apps = mutableListOf<TrackedAppEntity>()
      val appsArray = root.optJSONArray("trackedApps") ?: JSONArray()
      for (i in 0 until appsArray.length()) {
        val obj = appsArray.optJSONObject(i) ?: continue
        val pkg = obj.optString("packageName", "").trim()
        val profileKey = obj.optString("profileKey", "").trim()
        if (pkg.isEmpty() || profileKey.isEmpty()) continue
        val minW =
          if (obj.isNull("minWithdrawal")) null else obj.optDouble("minWithdrawal").takeIf { !it.isNaN() }
        val linkedParent =
          if (obj.isNull("linkedParentKey")) null
          else obj.optString("linkedParentKey", "").trim().ifEmpty { null }
        apps.add(
          TrackedAppEntity(
            packageName = pkg,
            profileKey = profileKey,
            profileLabel = obj.optString("profileLabel", profileKey),
            appName = obj.optString("appName", pkg),
            companyName = obj.optString("companyName", ""),
            appRole = obj.optString("appRole", "MAIN_PAYOUT"),
            linkedParentKey = linkedParent,
            supportedMethodsCsv = obj.optString("supportedMethodsCsv", ""),
            defaultMethod = obj.optString("defaultMethod", "Google Gift Card"),
            minWithdrawal = minW,
            milestoneNote = obj.optString("milestoneNote", ""),
            isExcluded = obj.optBoolean("isExcluded", false),
            isManualAdd = obj.optBoolean("isManualAdd", false),
            lastScannedAt = obj.optLong("lastScannedAt", System.currentTimeMillis()),
            coinsPerPayoutUnit = obj.optInt("coinsPerPayoutUnit", TrackedAppEntity.NO_COIN_RATE),
            payoutUnitRupees = obj.optDouble("payoutUnitRupees", 0.0).let { if (it.isNaN()) 0.0 else it },
          ),
        )
      }

      val withdrawals = mutableListOf<WithdrawalEntity>()
      val wArray = root.optJSONArray("withdrawals") ?: JSONArray()
      for (i in 0 until wArray.length()) {
        val obj = wArray.optJSONObject(i) ?: continue
        val pkg = obj.optString("appPackageName", "").trim()
        val profileKey = obj.optString("appProfileKey", "").trim()
        val amount = obj.optDouble("amount", Double.NaN)
        if (pkg.isEmpty() || profileKey.isEmpty() || amount.isNaN() || amount <= 0.0) continue
        withdrawals.add(
          WithdrawalEntity(
            id = 0L,
            appPackageName = pkg,
            appProfileKey = profileKey,
            amount = amount,
            method = obj.optString("method", "IMPS"),
            status = obj.optString("status", "PENDING"),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            note = obj.optString("note", ""),
            source = obj.optString("source", "MANUAL"),
            utrId = obj.optString("utrId", ""),
          ),
        )
      }

      val coins = mutableListOf<MegaOfferCoinEntity>()
      val cArray = root.optJSONArray("megaOfferCoins") ?: JSONArray()
      for (i in 0 until cArray.length()) {
        val obj = cArray.optJSONObject(i) ?: continue
        val parentPkg = obj.optString("parentAppPackageName", "").trim()
        val companionPkg = obj.optString("companionAppPackageName", "").trim()
        if (parentPkg.isEmpty() || companionPkg.isEmpty()) continue
        coins.add(
          MegaOfferCoinEntity(
            id = 0L,
            parentAppPackageName = parentPkg,
            parentAppProfileKey = obj.optString("parentAppProfileKey", "MAIN"),
            companionAppPackageName = companionPkg,
            companionAppProfileKey = obj.optString("companionAppProfileKey", "MAIN"),
            companionAppName = obj.optString("companionAppName", companionPkg),
            shownCoins = obj.optInt("shownCoins", 0),
            actualCoins = obj.optInt("actualCoins", 0),
            rupeeValue = obj.optDouble("rupeeValue", 0.0).let { if (it.isNaN()) 0.0 else it },
            offerType = obj.optString("offerType", "MEGA_OFFER"),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            note = obj.optString("note", ""),
          ),
        )
      }

      val keywords = mutableListOf<String>()
      val kwArray = root.optJSONArray("customKeywords") ?: JSONArray()
      for (i in 0 until kwArray.length()) {
        val value = kwArray.optString(i, "").trim().lowercase()
        if (value.isNotEmpty()) keywords.add(value)
      }

      val methods = mutableListOf<String>()
      val mArray = root.optJSONArray("customMethods") ?: JSONArray()
      for (i in 0 until mArray.length()) {
        val value = mArray.optString(i, "").trim()
        if (value.isNotEmpty()) methods.add(value)
      }

      BackupPayload(
        schemaVersion = schemaVersion,
        exportedAt = root.optLong("exportedAt", 0L),
        trackedApps = apps,
        withdrawals = withdrawals,
        megaOfferCoins = coins,
        customKeywords = keywords.distinct(),
        customMethods = methods.distinctBy { it.lowercase() },
      )
    }
}
