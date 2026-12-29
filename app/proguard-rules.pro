# Zafkiel R8 / ProGuard keep rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities, DAOs, and generated database implementation
-keep class androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.example.data.local.** { *; }
-keep @androidx.room.Dao interface com.example.data.local.** { *; }
-keep class com.example.data.local.ZafkielDatabase { *; }
-keep class com.example.data.local.ZafkielDatabase_Impl { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Encrypted Payout Vault JSON & AndroidKeyStore crypto helpers
-keep class com.example.security.PayoutVaultProfile { *; }
-keep class com.example.security.PayoutVaultProfile$** { *; }
-keep class com.example.security.PayoutVaultCrypto { *; }
-keep class com.example.security.PayoutVaultRepository { *; }
-keep class com.example.security.VaultAuthHelper { *; }

# Sideloaded APK updater models (remote.json & GitHub Releases JSON)
-keep class com.example.updater.UpdateInfo { *; }
-keep class com.example.updater.ZafkielApkUpdater { *; }

# Backup payload models
-keep class com.example.data.BackupManager { *; }
-keep class com.example.data.BackupPayload { *; }

# BuildConfig & app version metadata
-keep class com.example.BuildConfig { *; }

# Biometric prompt compatibility
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# Keep org.json & standard reflection-friendly fields used by Room/OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

