package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "play_store_meta_cache")
data class PlayStoreMetaCacheEntity(
  @PrimaryKey val packageName: String,
  val developerName: String,
  val category: String,
  val isEarningSuspected: Boolean,
  val fetchedAt: Long,
)
