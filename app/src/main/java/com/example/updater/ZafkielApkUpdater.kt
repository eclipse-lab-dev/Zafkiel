package com.example.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class UpdateInfo(
  val latestVersionCode: Int,
  val latestVersionName: String,
  val apkUrl: String,
  val releaseNotes: String,
  val source: String,
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
  data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
  data class OfflineOrError(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadState {
  data object Idle : UpdateDownloadState
  data class Downloading(val progress: Float, val statusLabel: String) : UpdateDownloadState
  data object Verifying : UpdateDownloadState
  data class NeedsInstallPermission(val message: String) : UpdateDownloadState
  data class InstallerLaunched(val message: String) : UpdateDownloadState
  data class Error(val message: String) : UpdateDownloadState
}

/**
 * Sideloaded GitHub Releases APK updater with dual-source checking (remote.json -> Releases API fallback),
 * ZIP/APK validation, signing-certificate compatibility verification, and FileProvider installation.
 */
class ZafkielApkUpdater(
  private val context: Context,
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .callTimeout(60, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build(),
) {
  suspend fun checkForUpdates(): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      // 1. Primary check: remote.json on GitHub raw
      val remoteInfo = fetchRemoteJson()
      val resolvedInfo = remoteInfo ?: fetchGitHubLatestRelease()

      if (resolvedInfo == null) {
        return@withContext UpdateCheckResult.OfflineOrError(
          "Could not reach update server. Check your internet connection and try again.",
        )
      }

      if (!isAllowedHttpsUrl(resolvedInfo.apkUrl)) {
        return@withContext UpdateCheckResult.OfflineOrError(
          "Update metadata contained an unsupported download URL.",
        )
      }

      val isNewer =
        if (resolvedInfo.latestVersionCode > 0) {
          resolvedInfo.latestVersionCode > BuildConfig.VERSION_CODE
        } else {
          compareSemanticVersions(resolvedInfo.latestVersionName, BuildConfig.VERSION_NAME) > 0
        }

      if (isNewer) {
        UpdateCheckResult.UpdateAvailable(resolvedInfo)
      } else {
        UpdateCheckResult.UpToDate(
          currentVersionName = BuildConfig.VERSION_NAME,
          currentVersionCode = BuildConfig.VERSION_CODE,
        )
      }
    }

  private fun fetchRemoteJson(): UpdateInfo? =
    runCatching {
      val request =
        Request.Builder()
          .url(REMOTE_JSON_URL)
          .header("Accept", "application/json")
          .header("Cache-Control", "no-cache")
          .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        val body = response.body?.string().orEmpty()
        if (body.isBlank()) return@use null
        val json = JSONObject(body)
        val versionCode = json.optInt("latestVersionCode", 0)
        val versionName = json.optString("latestVersionName", "").trim()
        val apkUrl = json.optString("apkUrl", "").trim()
        val notes = json.optString("releaseNotes", "").trim()
        if (versionName.isBlank() || apkUrl.isBlank()) return@use null
        UpdateInfo(
          latestVersionCode = versionCode,
          latestVersionName = versionName,
          apkUrl = apkUrl,
          releaseNotes = notes.ifBlank { "Bug fixes and stability improvements." },
          source = "remote.json",
        )
      }
    }.getOrNull()

  private fun fetchGitHubLatestRelease(): UpdateInfo? =
    runCatching {
      val request =
        Request.Builder()
          .url(GITHUB_RELEASES_API_URL)
          .header("Accept", "application/vnd.github+json")
          .header("User-Agent", "Zafkiel-Updater/${BuildConfig.VERSION_NAME}")
          .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        val body = response.body?.string().orEmpty()
        if (body.isBlank()) return@use null
        val json = JSONObject(body)
        val tagName = json.optString("tag_name", "").trim().removePrefix("v").removePrefix("V")
        val notes = json.optString("body", "").trim()
        val assets = json.optJSONArray("assets") ?: return@use null

        var apkUrl: String? = null
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name", "").lowercase(Locale.ROOT)
          val downloadUrl = asset.optString("browser_download_url", "").trim()
          if (name.endsWith(".apk") && downloadUrl.isNotBlank()) {
            apkUrl = downloadUrl
            break
          }
        }
        val finalUrl = apkUrl ?: return@use null
        if (tagName.isBlank()) return@use null

        UpdateInfo(
          latestVersionCode = 0, // Fallback uses semantic version comparison
          latestVersionName = tagName,
          apkUrl = finalUrl,
          releaseNotes = notes.ifBlank { "Latest GitHub Release build." },
          source = "GitHub Releases",
        )
      }
    }.getOrNull()

  suspend fun downloadAndVerifyApk(
    info: UpdateInfo,
    onProgress: (Float) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      if (!isAllowedHttpsUrl(info.apkUrl)) {
        return@withContext Result.failure(IllegalArgumentException("Untrusted update URL."))
      }

      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      // Clear stale APK downloads before fetching
      updatesDir.listFiles()?.forEach { file ->
        if (file.isFile && file.name.endsWith(".apk")) {
          runCatching { file.delete() }
        }
      }

      val targetFile = File(updatesDir, "Zafkiel-update.apk")
      val canonicalBase = updatesDir.canonicalPath + File.separator
      if (!targetFile.canonicalPath.startsWith(canonicalBase)) {
        return@withContext Result.failure(SecurityException("Invalid update file path."))
      }

      try {
        val request =
          Request.Builder()
            .url(info.apkUrl)
            .header("User-Agent", "Zafkiel-Updater/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
          if (response.code != 200) {
            return@withContext Result.failure(
              IllegalStateException("Download failed with HTTP ${response.code}."),
            )
          }
          val finalHost = response.request.url.host.lowercase(Locale.ROOT)
          if (!ALLOWED_DOWNLOAD_HOSTS.any { finalHost == it || finalHost.endsWith(".$it") }) {
            return@withContext Result.failure(
              SecurityException("Download redirected to an untrusted host: $finalHost"),
            )
          }

          val body = response.body
            ?: return@withContext Result.failure(IllegalStateException("Empty download response."))
          val totalBytes = body.contentLength()
          var downloadedBytes = 0L

          body.byteStream().use { input ->
            FileOutputStream(targetFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloadedBytes += read
                if (totalBytes > 0L) {
                  onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
              }
              output.flush()
            }
          }
        }

        // Verify non-empty file & PK ZIP magic header
        if (!targetFile.exists() || targetFile.length() < 1024L) {
          targetFile.delete()
          return@withContext Result.failure(
            IllegalStateException("Downloaded file is empty or incomplete."),
          )
        }
        if (!hasZipMagicHeader(targetFile)) {
          targetFile.delete()
          return@withContext Result.failure(
            IllegalStateException("Downloaded file is not a valid APK archive."),
          )
        }

        // Verify APK parse & signing certificate compatibility
        val verifyError = verifyArchiveAndSignature(targetFile)
        if (verifyError != null) {
          targetFile.delete()
          return@withContext Result.failure(SecurityException(verifyError))
        }

        Result.success(targetFile)
      } catch (t: Throwable) {
        runCatching { targetFile.delete() }
        Result.failure(
          IllegalStateException(t.message ?: "Failed to download update APK."),
        )
      }
    }

  private fun hasZipMagicHeader(file: File): Boolean =
    runCatching {
      FileInputStream(file).use { fis ->
        val header = ByteArray(2)
        fis.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
      }
    }.getOrDefault(false)

  private fun verifyArchiveAndSignature(apkFile: File): String? {
    val pm = context.packageManager
    val archiveInfo = getPackageArchiveInfoCompat(pm, apkFile.absolutePath)
      ?: return "Downloaded APK could not be parsed by Android PackageManager."

    val installedInfo = getInstalledPackageInfoCompat(pm, context.packageName)
      ?: return "Could not verify the currently installed app signature."

    val archiveSigners = extractSignerDigests(archiveInfo)
    val installedSigners = extractSignerDigests(installedInfo)

    if (archiveSigners.isEmpty()) {
      return "Downloaded APK has no verifiable signing certificate."
    }
    if (installedSigners.isNotEmpty() && archiveSigners.intersect(installedSigners).isEmpty()) {
      return "Update signature mismatch — aborting install to protect your app data and Keystore vault. Install only APKs signed with the same release key."
    }
    return null
  }

  @Suppress("DEPRECATION")
  private fun getPackageArchiveInfoCompat(pm: PackageManager, path: String): PackageInfo? {
    val flags =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
      } else {
        PackageManager.GET_SIGNATURES
      }
    return pm.getPackageArchiveInfo(path, flags)
  }

  @Suppress("DEPRECATION")
  private fun getInstalledPackageInfoCompat(pm: PackageManager, pkg: String): PackageInfo? {
    val flags =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
      } else {
        PackageManager.GET_SIGNATURES
      }
    return runCatching { pm.getPackageInfo(pkg, flags) }.getOrNull()
  }

  @Suppress("DEPRECATION")
  private fun extractSignerDigests(info: PackageInfo): Set<String> {
    val digest = MessageDigest.getInstance("SHA-256")
    val rawCerts =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signingInfo = info.signingInfo ?: return emptySet()
        if (signingInfo.hasMultipleSigners()) {
          signingInfo.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
          signingInfo.signingCertificateHistory?.map { it.toByteArray() }.orEmpty()
        }
      } else {
        info.signatures?.map { it.toByteArray() }.orEmpty()
      }

    return rawCerts
      .map { certBytes ->
        digest.digest(certBytes).joinToString("") { "%02x".format(it) }
      }
      .toSet()
  }

  fun canRequestPackageInstalls(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }

  fun openUnknownSourcesSettings() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val intent =
        Intent(
          Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
          Uri.parse("package:${context.packageName}"),
        ).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(intent) }
    }
  }

  fun launchInstaller(apkFile: File): UpdateDownloadState {
    if (!canRequestPackageInstalls()) {
      openUnknownSourcesSettings()
      return UpdateDownloadState.NeedsInstallPermission(
        "Allow 'Install unknown apps' for Zafkiel, then tap Install again.",
      )
    }

    return runCatching {
      val uri =
        FileProvider.getUriForFile(
          context,
          "${BuildConfig.APPLICATION_ID}.fileprovider",
          apkFile,
        )
      val intent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/vnd.android.package-archive")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
      UpdateDownloadState.InstallerLaunched(
        "Installer opened — follow Android prompt to complete update.",
      )
    }.getOrElse { err ->
      UpdateDownloadState.Error(err.message ?: "Unable to open Android package installer.")
    }
  }

  private fun isAllowedHttpsUrl(url: String): Boolean {
    val parsed = runCatching { URI(url) }.getOrNull() ?: return false
    if (!"https".equals(parsed.scheme, ignoreCase = true)) return false
    val host = parsed.host?.lowercase(Locale.ROOT) ?: return false
    return ALLOWED_DOWNLOAD_HOSTS.any { host == it || host.endsWith(".$it") }
  }

  private fun compareSemanticVersions(a: String, b: String): Int {
    val partsA = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val partsB = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val maxLen = maxOf(partsA.size, partsB.size)
    for (i in 0 until maxLen) {
      val va = partsA.getOrElse(i) { 0 }
      val vb = partsB.getOrElse(i) { 0 }
      if (va != vb) return va.compareTo(vb)
    }
    return 0
  }

  companion object {
    const val REMOTE_JSON_URL =
      "https://raw.githubusercontent.com/eclipse-lab-dev/Zafkiel/main/remote.json"
    const val GITHUB_RELEASES_API_URL =
      "https://api.github.com/repos/eclipse-lab-dev/Zafkiel/releases/latest"

    private val ALLOWED_DOWNLOAD_HOSTS =
      setOf(
        "github.com",
        "api.github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
      )
  }
}
