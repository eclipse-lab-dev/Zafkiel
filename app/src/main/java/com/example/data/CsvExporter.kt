package com.example.data

import com.example.data.local.TrackedAppEntity
import com.example.data.local.WithdrawalEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {
  fun buildWithdrawalsCsv(
    withdrawals: List<WithdrawalEntity>,
    appsByKey: Map<String, TrackedAppEntity>,
  ): String {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    val sb = StringBuilder()
    sb.appendLine("id,timestamp,app_name,company,package_name,profile,amount_inr,method,status,source,utr_id,note")

    withdrawals.forEach { w ->
      val app = appsByKey[w.appCompositeKey]
      val row =
        listOf(
          w.id.toString(),
          dateFormat.format(Date(w.timestamp)),
          app?.appName ?: w.appPackageName.substringAfterLast("."),
          app?.companyName.orEmpty(),
          w.appPackageName,
          w.appProfileKey,
          w.amount.toString(),
          w.method,
          w.status,
          w.source,
          w.utrId,
          w.note,
        )
      sb.appendLine(row.joinToString(",") { escapeCsvCell(it) })
    }
    return sb.toString()
  }

  /**
   * RFC 4180 escaping plus spreadsheet formula-injection neutralization.
   */
  private fun escapeCsvCell(raw: String): String {
    val neutralized =
      if (raw.isNotEmpty() && raw[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
        "'$raw"
      } else {
        raw
      }
    val escaped = neutralized.replace("\"", "\"\"")
    return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
      "\"$escaped\""
    } else {
      escaped
    }
  }
}
