package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    TrackedAppEntity::class,
    WithdrawalEntity::class,
    PlayStoreMetaCacheEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ZafkielDatabase : RoomDatabase() {
  abstract fun trackedAppDao(): TrackedAppDao
  abstract fun withdrawalDao(): WithdrawalDao
  abstract fun playStoreMetaDao(): PlayStoreMetaDao

  companion object {
    @Volatile private var instance: ZafkielDatabase? = null

    fun getInstance(context: Context): ZafkielDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                ZafkielDatabase::class.java,
                "zafkiel_hub.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
  }
}
