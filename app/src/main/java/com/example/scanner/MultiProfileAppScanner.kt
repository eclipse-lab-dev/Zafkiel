package com.example.scanner

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.DisplayMetrics
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import com.example.data.local.ProfileKeys
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Multi-profile installed app scanner covering Main Space, Island (managed/work profile),
 * and OEM Dual App / clone profiles exposed via LauncherApps.
 */
class MultiProfileAppScanner(private val context: Context) {
  private val launcherApps: LauncherApps? =
    context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
  private val userManager: UserManager? =
    context.getSystemService(Context.USER_SERVICE) as? UserManager

  private val iconCache =
    object : LruCache<String, Bitmap>(
      minOf(32 * 1024 * 1024, (Runtime.getRuntime().maxMemory() / 8L).toInt().coerceAtLeast(4 * 1024 * 1024)),
    ) {
      override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

  @Volatile
  private var componentMap: Map<String, Pair<ComponentName, UserHandle>> = emptyMap()
  private val profileHandleMap = ConcurrentHashMap<String, UserHandle>()

  @Volatile
  var lastDiagnostics: ProfileDiagnostics = ProfileDiagnostics()
    private set

  private var activeCallback: LauncherApps.Callback? = null

  suspend fun scanAllProfiles(): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val service = launcherApps ?: return@withContext emptyList()
      val myHandle = Process.myUserHandle()
      val profiles = runCatching { service.profiles }.getOrDefault(listOf(myHandle))
      val results = mutableListOf<InstalledAppInfo>()
      val seenKeys = mutableSetOf<String>()
      val freshComponentMap = HashMap<String, Pair<ComponentName, UserHandle>>()
      val iconDensity =
        maxOf(context.resources.displayMetrics.densityDpi, DisplayMetrics.DENSITY_XXXHIGH)

      var hasIsland = false
      var hasDual = false

      profiles.forEach { userHandle ->
        val profileKey = classifyProfileKey(userHandle, myHandle)
        val profileLabel = ProfileKeys.defaultLabel(profileKey)
        profileHandleMap[profileKey] = userHandle
        if (profileKey == ProfileKeys.ISLAND) hasIsland = true
        if (profileKey == ProfileKeys.DUAL_APP) hasDual = true

        val activities: List<LauncherActivityInfo> =
          runCatching { service.getActivityList(null, userHandle) }.getOrDefault(emptyList())

        activities.forEach { info ->
          val pkg = info.applicationInfo.packageName ?: return@forEach
          if (pkg == context.packageName) return@forEach
          val compositeKey = "$pkg::$profileKey"
          if (!seenKeys.add(compositeKey)) return@forEach

          val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg
          freshComponentMap[compositeKey] = info.componentName to userHandle

          // Pre-warm crisp original-resolution badged icon cache off the main thread
          if (iconCache.get(compositeKey) == null) {
            runCatching {
              val badged = info.getBadgedIcon(iconDensity)
              val targetPx =
                if (badged.intrinsicWidth > 0 && badged.intrinsicHeight > 0) {
                  maxOf(badged.intrinsicWidth, badged.intrinsicHeight).coerceIn(192, 256)
                } else {
                  192
                }
              val bmp =
                badged.toBitmap(
                  width = targetPx,
                  height = targetPx,
                  config = Bitmap.Config.ARGB_8888,
                )
              iconCache.put(compositeKey, bmp)
            }
          }

          results.add(
            InstalledAppInfo(
              packageName = pkg,
              profileKey = profileKey,
              profileLabel = profileLabel,
              appName = label,
              componentName = info.componentName.flattenToString(),
            ),
          )
        }
      }

      // Atomically swap componentMap so uninstalled apps never linger in memory
      componentMap = freshComponentMap

      // Prune stale iconCache entries not present in the fresh scan
      // (MAIN icons of installed apps remain in seenKeys for manual DUAL_APP fallback)
      val cachedKeys = iconCache.snapshot().keys.toList()
      for (cachedKey in cachedKeys) {
        if (!seenKeys.contains(cachedKey)) {
          iconCache.remove(cachedKey)
        }
      }

      lastDiagnostics =
        ProfileDiagnostics(
          totalProfilesExposed = profiles.size.coerceAtLeast(1),
          hasMainSpace = true,
          hasIslandProfile = hasIsland,
          hasDualProfile = hasDual,
          totalInstalledEntries = results.size,
        )

      results.sortedWith(compareBy({ it.appName.lowercase() }, { it.profileKey }))
    }

  private fun classifyProfileKey(handle: UserHandle, myHandle: UserHandle): String {
    if (handle == myHandle) return ProfileKeys.MAIN

    // Best-effort check for managed / work profile (Island)
    if (isManagedProfileHandle(handle)) {
      return ProfileKeys.ISLAND
    }

    // Any other secondary profile exposed by Android 14+/OEMs is treated as Dual App
    return ProfileKeys.DUAL_APP
  }

  private fun isManagedProfileHandle(handle: UserHandle): Boolean {
    val um = userManager ?: return false
    // Safe check via public APIs / profile label fallback without crashing on restricted APIs
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      // On API 30+, UserManager.getUserProfiles() returns profiles; check serial or hidden helper gracefully
      runCatching {
        val method = um.javaClass.getMethod("isManagedProfile", Int::class.javaPrimitiveType)
        val userIdMethod = UserHandle::class.java.getMethod("getIdentifier")
        val uid = userIdMethod.invoke(handle) as? Int ?: return@runCatching false
        return method.invoke(um, uid) as? Boolean ?: false
      }
    }
    val desc = handle.toString().lowercase()
    return desc.contains("work") ||
      desc.contains("managed") ||
      Regex("""\b10\b""").containsMatchIn(desc)
  }

  fun getCachedIcon(packageName: String, profileKey: String): Bitmap? {
    val key = "$packageName::$profileKey"
    iconCache.get(key)?.let { return it }
    // Fallback to MAIN profile icon for manually duplicated DUAL_APP entries
    if (profileKey == ProfileKeys.DUAL_APP) {
      return iconCache.get("$packageName::${ProfileKeys.MAIN}")
    }
    return null
  }

  fun launchApp(packageName: String, profileKey: String): LaunchResult {
    val service = launcherApps ?: return LaunchResult.RestrictedOrMissing("Launcher service unavailable")
    val key = "$packageName::$profileKey"
    val target = componentMap[key]

    if (target != null) {
      return runCatching {
        service.startMainActivity(target.first, target.second, null, null)
        LaunchResult.Success
      }.getOrElse {
        LaunchResult.RestrictedOrMissing(
          "Android restricted launching this ${ProfileKeys.defaultLabel(profileKey)} app.",
        )
      }
    }

    // Fallback when user manually added a DUAL_APP copy on an OEM that hides clone profiles
    if (profileKey == ProfileKeys.DUAL_APP) {
      return LaunchResult.RestrictedOrMissing(
        "Your device hides Dual Apps from launchers. Open the cloned app from your home screen.",
      )
    }

    // Try standard package launch intent for MAIN profile
    if (profileKey == ProfileKeys.MAIN) {
      val intent = context.packageManager.getLaunchIntentForPackage(packageName)
      if (intent != null) {
        return runCatching {
          intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
          context.startActivity(intent)
          LaunchResult.Success
        }.getOrElse {
          LaunchResult.RestrictedOrMissing("Could not launch $packageName.")
        }
      }
    }

    return LaunchResult.RestrictedOrMissing(
      "App not exposed in ${ProfileKeys.defaultLabel(profileKey)}. Try rescanning.",
    )
  }

  fun registerPackageCallback(onChanged: () -> Unit) {
    unregisterPackageCallback()
    val service = launcherApps ?: return
    val callback =
      object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = onChanged()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = onChanged()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = onChanged()
        override fun onPackagesAvailable(
          packageNames: Array<out String>?,
          user: UserHandle?,
          replacing: Boolean,
        ) = onChanged()
        override fun onPackagesUnavailable(
          packageNames: Array<out String>?,
          user: UserHandle?,
          replacing: Boolean,
        ) = onChanged()
      }
    runCatching {
      service.registerCallback(callback, Handler(Looper.getMainLooper()))
      activeCallback = callback
    }
  }

  fun unregisterPackageCallback() {
    val cb = activeCallback ?: return
    runCatching { launcherApps?.unregisterCallback(cb) }
    activeCallback = null
  }
}
