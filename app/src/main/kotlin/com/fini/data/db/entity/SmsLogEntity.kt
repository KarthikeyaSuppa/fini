package com.fini.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sms_log")
data class SmsLogEntity(
    @PrimaryKey val smsId: Long,
    val processedAt: Long,
)
