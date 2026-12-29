package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    TrackedAppEntity::class,
    WithdrawalEntity::class,
    PlayStoreMetaCacheEntity::class,
    MegaOfferCoinEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
abstract class ZafkielDatabase : RoomDatabase() {
  abstract fun trackedAppDao(): TrackedAppDao
  abstract fun withdrawalDao(): WithdrawalDao
  abstract fun playStoreMetaDao(): PlayStoreMetaDao
  abstract fun megaOfferCoinDao(): MegaOfferCoinDao

  companion object {
    @Volatile private var instance: ZafkielDatabase? = null

    val MIGRATION_1_2: Migration =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE tracked_apps ADD COLUMN coinsPerPayoutUnit INTEGER NOT NULL DEFAULT 8000",
          )
          db.execSQL(
            "ALTER TABLE tracked_apps ADD COLUMN payoutUnitRupees REAL NOT NULL DEFAULT 25.0",
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS mega_offer_coins (
              id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              parentAppPackageName TEXT NOT NULL,
              parentAppProfileKey TEXT NOT NULL,
              companionAppPackageName TEXT NOT NULL,
              companionAppProfileKey TEXT NOT NULL,
              companionAppName TEXT NOT NULL,
              shownCoins INTEGER NOT NULL,
              actualCoins INTEGER NOT NULL,
              rupeeValue REAL NOT NULL,
              offerType TEXT NOT NULL,
              timestamp INTEGER NOT NULL,
              note TEXT NOT NULL
            )
            """.trimIndent(),
          )
        }
      }

    val MIGRATION_2_3: Migration =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE withdrawals ADD COLUMN utrId TEXT NOT NULL DEFAULT ''",
          )
        }
      }

    fun getInstance(context: Context): ZafkielDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                ZafkielDatabase::class.java,
                "zafkiel_hub.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .build()
              .also { instance = it }
        }
  }
}
