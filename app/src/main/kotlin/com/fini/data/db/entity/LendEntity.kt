package com.fini.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fini.domain.model.LendRecord

@Entity(
    tableName = "lend_records",
    indices = [Index(value = ["friendName"])]
)
data class LendEntity(
    @PrimaryKey val id: String,
    val friendName: String,
    val description: String,
    val amount: Double,
    val date: Long,
    val reminderDate: Long?,
    @ColumnInfo(defaultValue = "0") val isRepaid: Boolean,
    @ColumnInfo(defaultValue = "0.0") val repaidAmount: Double,
    @ColumnInfo(defaultValue = "") val referenceId: String,
    @ColumnInfo(defaultValue = "") val notes: String,
    // v7 lifecycle fields
    @ColumnInfo(defaultValue = "0") val isOnline: Boolean = false,
    @ColumnInfo(defaultValue = "") val linkedTransactionId: String = "",
    @ColumnInfo(defaultValue = "") val repaidTransactionId: String = "",
    val repaidDate: Long? = null,
    @ColumnInfo(defaultValue = "0") val repaidOnline: Boolean = false,
) {
    fun toDomain() = LendRecord(
        id = id,
        friendName = friendName,
        description = description,
        amount = amount,
        date = date,
        reminderDate = reminderDate,
        isRepaid = isRepaid,
        repaidAmount = repaidAmount,
        referenceId = referenceId,
        notes = notes,
        isOnline = isOnline,
        linkedTransactionId = linkedTransactionId,
        repaidTransactionId = repaidTransactionId,
        repaidDate = repaidDate,
        repaidOnline = repaidOnline,
    )

    companion object {
        fun fromDomain(r: LendRecord) = LendEntity(
            id = r.id,
            friendName = r.friendName,
            description = r.description,
            amount = r.amount,
            date = r.date,
            reminderDate = r.reminderDate,
            isRepaid = r.isRepaid,
            repaidAmount = r.repaidAmount,
            referenceId = r.referenceId,
            notes = r.notes,
            isOnline = r.isOnline,
            linkedTransactionId = r.linkedTransactionId,
            repaidTransactionId = r.repaidTransactionId,
            repaidDate = r.repaidDate,
            repaidOnline = r.repaidOnline,
        )
    }
}
