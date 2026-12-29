package com.example

import com.example.data.BackupManager
import com.example.data.CsvExporter
import com.example.data.local.AppRoles
import com.example.data.local.MegaOfferCoinEntity
import com.example.data.local.ProfileKeys
import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.local.WithdrawalStatuses
import com.example.scanner.InstalledAppInfo
import com.example.scanner.RayoleClassifier
import com.example.security.PayoutVaultProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZafkielCoreUnitTest {
  @Test
  fun `ifsc normalization and validation`() {
    assertEquals("SBIN0001234", PayoutVaultProfile.normalizeIfsc("sbin 000-1234"))
    assertTrue(PayoutVaultProfile.isIfscValid(""))
    assertTrue(PayoutVaultProfile.isIfscValid("SBIN0001234"))
    assertFalse(PayoutVaultProfile.isIfscValid("SBIN1001234"))
    assertFalse(PayoutVaultProfile.isIfscValid("SBIN00012"))
  }

  @Test
  fun `coin to rupee conversion matches presets`() {
    val cashCraft2000 =
      TrackedAppEntity(
        packageName = "com.test.panda",
        profileKey = ProfileKeys.MAIN,
        profileLabel = "Main Space",
        appName = "Cash Panda",
        companyName = RayoleClassifier.CASHCRAFT_GAMES,
        appRole = AppRoles.MAIN_PAYOUT,
        supportedMethodsCsv = "IMPS",
        defaultMethod = "IMPS",
        coinsPerPayoutUnit = 2000,
        payoutUnitRupees = 25.0,
      )
    assertEquals(25.0, cashCraft2000.coinsToRupees(2000), 0.001)
    assertEquals(8.5, cashCraft2000.coinsToRupees(680), 0.001)

    val rayole8000 = cashCraft2000.copy(coinsPerPayoutUnit = 8000, payoutUnitRupees = 25.0)
    assertEquals(25.0, rayole8000.coinsToRupees(8000), 0.001)
    assertEquals(8.5, rayole8000.coinsToRupees(2720), 0.001)
  }

  @Test
  fun `csv exporter includes utr and neutralizes formula injection`() {
    val app =
      TrackedAppEntity(
        packageName = "com.test.app",
        profileKey = ProfileKeys.MAIN,
        profileLabel = "Main Space",
        appName = "Cash Panda",
        companyName = RayoleClassifier.CASHCRAFT_GAMES,
        appRole = AppRoles.MAIN_PAYOUT,
        supportedMethodsCsv = "IMPS",
        defaultMethod = "IMPS",
      )
    val withdrawal =
      WithdrawalEntity(
        id = 1L,
        appPackageName = "com.test.app",
        appProfileKey = ProfileKeys.MAIN,
        amount = 25.5,
        method = "IMPS",
        status = WithdrawalStatuses.RECEIVED,
        timestamp = 1_700_000_000_000L,
        note = "=SUM(A1:A2)",
        utrId = "UTR123456789",
      )
    val csv = CsvExporter.buildWithdrawalsCsv(listOf(withdrawal), mapOf(app.compositeKey to app))
    assertTrue(csv.lines().first().contains("utr_id"))
    assertTrue(csv.contains("UTR123456789"))
    assertTrue(csv.contains("'=SUM(A1:A2)"))
  }

  @Test
  fun `rayole classifier matches known presets space-insensitively`() {
    val info =
      InstalledAppInfo(
        packageName = "com.cashcraft.mafia",
        profileKey = ProfileKeys.MAIN,
        profileLabel = "Main Space",
        appName = "CashMafia",
        componentName = "com.cashcraft.mafia/.MainActivity",
      )
    val cls = RayoleClassifier.classify(info)
    assertTrue(cls.isEarningMatch)
    assertEquals(RayoleClassifier.CASHCRAFT_GAMES, cls.companyName)
    assertEquals(2000, cls.coinsPerPayoutUnit)
  }

  @Test
  fun `backup json round trip preserves apps withdrawals utr and offer coins`() {
    val app =
      TrackedAppEntity(
        packageName = "com.test.panda",
        profileKey = ProfileKeys.ISLAND,
        profileLabel = "Island",
        appName = "Cash Panda",
        companyName = RayoleClassifier.CASHCRAFT_GAMES,
        appRole = AppRoles.MAIN_PAYOUT,
        supportedMethodsCsv = "IMPS, PayPal",
        defaultMethod = "IMPS",
        coinsPerPayoutUnit = 2000,
        payoutUnitRupees = 25.0,
      )
    val withdrawal =
      WithdrawalEntity(
        id = 7L,
        appPackageName = "com.test.panda",
        appProfileKey = ProfileKeys.ISLAND,
        amount = 50.0,
        method = "IMPS",
        status = WithdrawalStatuses.PENDING,
        timestamp = 1_700_000_000_000L,
        note = "test ref",
        utrId = "412345678901",
      )
    val coin =
      MegaOfferCoinEntity(
        id = 3L,
        parentAppPackageName = "com.test.panda",
        parentAppProfileKey = ProfileKeys.ISLAND,
        companionAppPackageName = "com.rayole.sort",
        companionAppProfileKey = ProfileKeys.ISLAND,
        companionAppName = "Sort Master",
        shownCoins = 675,
        actualCoins = 680,
        rupeeValue = 8.5,
      )

    val json =
      BackupManager.encode(
        trackedApps = listOf(app),
        withdrawals = listOf(withdrawal),
        megaOfferCoins = listOf(coin),
        customKeywords = listOf("bonus"),
        customMethods = listOf("UPI"),
        exportedAt = 1_700_000_000_000L,
      )
    val decoded = BackupManager.decode(json).getOrThrow()
    assertEquals(1, decoded.trackedApps.size)
    assertEquals(1, decoded.withdrawals.size)
    assertEquals("412345678901", decoded.withdrawals.first().utrId)
    assertEquals(1, decoded.megaOfferCoins.size)
    assertEquals(listOf("bonus"), decoded.customKeywords)
    assertEquals(listOf("UPI"), decoded.customMethods)
  }

  @Test
  fun `backup decode rejects empty or unsupported schema`() {
    assertTrue(BackupManager.decode("").isFailure)
    assertTrue(BackupManager.decode("""{"schemaVersion": 999}""").isFailure)
  }
}
