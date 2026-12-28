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

# Sideloaded APK updater models (remote.json & GitHub Releases JSON)
-keep class com.example.updater.UpdateInfo { *; }
-keep class com.example.updater.ZafkielApkUpdater { *; }

# Optional NotificationListenerService & suggestion models
-keep class com.example.notifications.ZafkielNotificationListener { *; }
-keep class com.example.notifications.PayoutSuggestion { *; }

# BuildConfig & app version metadata
-keep class com.example.BuildConfig { *; }

# Keep org.json & standard reflection-friendly fields used by Room/OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
