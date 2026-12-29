package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "withdrawals")
data class WithdrawalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val appPackageName: String,
  val appProfileKey: String,
  val amount: Double,
  val method: String,
  val status: String,
  val timestamp: Long = System.currentTimeMillis(),
  val note: String = "",
  val source: String = WithdrawalSources.MANUAL,
  @ColumnInfo(defaultValue = "")
  val utrId: String = "",
) {
  val appCompositeKey: String
    get() = "$appPackageName::$appProfileKey"
}

object WithdrawalStatuses {
  const val PENDING = "PENDING"
  const val RECEIVED = "RECEIVED"
  const val FAILED = "FAILED"

  val all = listOf(RECEIVED, PENDING, FAILED)
}

object WithdrawalSources {
  const val MANUAL = "MANUAL"
  const val NOTIFICATION = "NOTIFICATION"
}
