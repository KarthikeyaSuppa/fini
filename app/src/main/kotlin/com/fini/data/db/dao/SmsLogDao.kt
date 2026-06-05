package com.fini.data.db.dao

import androidx.room.*
import com.fini.data.db.entity.SmsLogEntity

@Dao
interface SmsLogDao {

    @Query("SELECT EXISTS(SELECT 1 FROM sms_log WHERE smsId = :smsId)")
    suspend fun isProcessed(smsId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markProcessed(log: SmsLogEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markAllProcessed(logs: List<SmsLogEntity>)

    @Query("DELETE FROM sms_log WHERE processedAt < :beforeMs")
    suspend fun pruneOlderThan(beforeMs: Long)
}
