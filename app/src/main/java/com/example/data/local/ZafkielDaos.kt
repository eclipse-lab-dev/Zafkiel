package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackedAppDao {
  @Query("SELECT * FROM tracked_apps ORDER BY companyName ASC, appName ASC, profileKey ASC")
  fun observeAllApps(): Flow<List<TrackedAppEntity>>

  @Query("SELECT * FROM tracked_apps WHERE isExcluded = 0 ORDER BY companyName ASC, appName ASC")
  fun observeActiveApps(): Flow<List<TrackedAppEntity>>

  @Query("SELECT * FROM tracked_apps WHERE packageName = :packageName AND profileKey = :profileKey LIMIT 1")
  suspend fun getApp(packageName: String, profileKey: String): TrackedAppEntity?

  @Query("SELECT * FROM tracked_apps")
  suspend fun getAllAppsOnce(): List<TrackedAppEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertApp(app: TrackedAppEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnoreAll(apps: List<TrackedAppEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(apps: List<TrackedAppEntity>)

  @Update
  suspend fun updateApp(app: TrackedAppEntity)

  @Query("UPDATE tracked_apps SET isExcluded = :excluded WHERE packageName = :packageName AND profileKey = :profileKey")
  suspend fun setExcluded(packageName: String, profileKey: String, excluded: Boolean)

  @Query("DELETE FROM tracked_apps WHERE packageName = :packageName AND profileKey = :profileKey")
  suspend fun deleteApp(packageName: String, profileKey: String)
}

@Dao
interface WithdrawalDao {
  @Query("SELECT * FROM withdrawals ORDER BY timestamp DESC, id DESC")
  fun observeAllWithdrawals(): Flow<List<WithdrawalEntity>>

  @Query("SELECT * FROM withdrawals ORDER BY timestamp DESC, id DESC")
  suspend fun getAllWithdrawalsOnce(): List<WithdrawalEntity>

  @Query("SELECT * FROM withdrawals WHERE appPackageName = :packageName AND appProfileKey = :profileKey ORDER BY timestamp DESC")
  fun observeForApp(packageName: String, profileKey: String): Flow<List<WithdrawalEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWithdrawal(withdrawal: WithdrawalEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnoreAll(withdrawals: List<WithdrawalEntity>): List<Long>

  @Update
  suspend fun updateWithdrawal(withdrawal: WithdrawalEntity)

  @Query("UPDATE withdrawals SET status = :status WHERE id = :id")
  suspend fun updateStatus(id: Long, status: String)

  @Query("DELETE FROM withdrawals WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("SELECT COUNT(*) FROM withdrawals WHERE appPackageName = :packageName AND appProfileKey = :profileKey")
  suspend fun countWithdrawalsForApp(packageName: String, profileKey: String): Int
}

@Dao
interface PlayStoreMetaDao {
  @Query("SELECT * FROM play_store_meta_cache WHERE packageName = :packageName LIMIT 1")
  suspend fun getByPackage(packageName: String): PlayStoreMetaCacheEntity?

  @Query("SELECT * FROM play_store_meta_cache")
  fun observeAllMeta(): Flow<List<PlayStoreMetaCacheEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(meta: PlayStoreMetaCacheEntity)
}

@Dao
interface MegaOfferCoinDao {
  @Query("SELECT * FROM mega_offer_coins ORDER BY timestamp DESC, id DESC")
  fun observeAllLogs(): Flow<List<MegaOfferCoinEntity>>

  @Query("SELECT * FROM mega_offer_coins ORDER BY timestamp DESC, id DESC")
  suspend fun getAllLogsOnce(): List<MegaOfferCoinEntity>

  @Query(
    "SELECT * FROM mega_offer_coins WHERE companionAppPackageName = :companionPkg AND companionAppProfileKey = :companionProfile ORDER BY timestamp DESC, id DESC",
  )
  fun observeForCompanion(
    companionPkg: String,
    companionProfile: String,
  ): Flow<List<MegaOfferCoinEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: MegaOfferCoinEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnoreAll(logs: List<MegaOfferCoinEntity>): List<Long>

  @Query("DELETE FROM mega_offer_coins WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query(
    "SELECT COUNT(*) FROM mega_offer_coins WHERE companionAppPackageName = :packageName AND companionAppProfileKey = :profileKey",
  )
  suspend fun countLogsForCompanion(packageName: String, profileKey: String): Int
}
