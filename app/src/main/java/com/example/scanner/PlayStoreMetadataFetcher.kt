package com.example.scanner

import com.example.data.local.PlayStoreMetaCacheEntity
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Lightweight, cached Play Store metadata fetcher with strict timeouts and graceful offline fallback.
 */
class PlayStoreMetadataFetcher(
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(4, TimeUnit.SECONDS)
      .readTimeout(4, TimeUnit.SECONDS)
      .callTimeout(5, TimeUnit.SECONDS)
      .followRedirects(true)
      .build(),
) {
  suspend fun fetchMetadata(packageName: String): PlayStoreMetaCacheEntity? =
    withContext(Dispatchers.IO) {
      if (packageName.isBlank() || packageName.startsWith("android")) return@withContext null
      runCatching {
        val url = "https://play.google.com/store/apps/details?id=$packageName&hl=en_IN"
        val request =
          Request.Builder()
            .url(url)
            .header(
              "User-Agent",
              "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36",
            )
            .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) return@withContext null
          val html = response.body?.string().orEmpty()
          if (html.isBlank()) return@withContext null

          val developerName =
            DEVELOPER_REGEX.find(html)?.groupValues?.getOrNull(1)?.cleanHtml().orEmpty()
          val category =
            CATEGORY_REGEX.find(html)?.groupValues?.getOrNull(1)?.cleanHtml().orEmpty()
          val metaDescription =
            META_DESC_REGEX.find(html)?.groupValues?.getOrNull(1)?.cleanHtml().orEmpty()

          val haystack = "$developerName $category $metaDescription".lowercase(Locale.ROOT)
          val earningSuspected =
            EARNING_HINTS.any { haystack.contains(it) } ||
              developerName.lowercase(Locale.ROOT).contains("rayole") ||
              developerName.lowercase(Locale.ROOT).contains("cashcraft")

          PlayStoreMetaCacheEntity(
            packageName = packageName,
            developerName = developerName,
            category = category,
            isEarningSuspected = earningSuspected,
            fetchedAt = System.currentTimeMillis(),
          )
        }
      }.getOrNull()
    }

  private fun String.cleanHtml(): String =
    this.replace("&amp;", "&")
      .replace("&#39;", "'")
      .replace("&quot;", "\"")
      .trim()

  companion object {
    const val CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L

    private val DEVELOPER_REGEX =
      Regex("""href="/store/apps/dev(?:eloper)?\?id=[^"]+"[^>]*>([^<]{2,64})<""")
    private val CATEGORY_REGEX =
      Regex("\"genre\"\\s*:\\s*\"([^\"]{2,40})\"")
    private val META_DESC_REGEX =
      Regex("""<meta[^>]+name="description"[^>]+content="([^"]{10,300})"""")

    private val EARNING_HINTS =
      listOf("earn", "cash", "reward", "redeem", "gift card", "withdrawal", "payout", "paisa")
  }
}
