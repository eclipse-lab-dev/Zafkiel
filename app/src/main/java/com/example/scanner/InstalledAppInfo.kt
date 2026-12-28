package com.example.scanner

data class InstalledAppInfo(
  val packageName: String,
  val profileKey: String,
  val profileLabel: String,
  val appName: String,
  val componentName: String,
) {
  val compositeKey: String
    get() = "$packageName::$profileKey"
}

data class ProfileDiagnostics(
  val totalProfilesExposed: Int = 1,
  val hasMainSpace: Boolean = true,
  val hasIslandProfile: Boolean = false,
  val hasDualProfile: Boolean = false,
  val totalInstalledEntries: Int = 0,
)

sealed interface LaunchResult {
  data object Success : LaunchResult
  data class RestrictedOrMissing(val message: String) : LaunchResult
}
