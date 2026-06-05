package com.fini.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amount: Double,
    val type: String,
    val category: String,
    val merchant: String,
    val description: String,
    val date: Long,
    val source: String,
    val smsBody: String?,
    val isVerified: Boolean,
    val balance: Double?,
    val rawSmsAddress: String?,
    @ColumnInfo(defaultValue = "NULL") val color: Int? = null,
    @ColumnInfo(defaultValue = "NULL") val additionalSmsData: String? = null,
    @ColumnInfo(defaultValue = "") val investmentPlatform: String = "",
) {
    fun toDomain() = Transaction(
        id = id,
        amount = amount,
        type = TransactionType.valueOf(type),
        category = category,
        merchant = merchant,
        description = description,
        date = date,
        source = TransactionSource.valueOf(source),
        smsBody = smsBody,
        isVerified = isVerified,
        balance = balance,
        rawSmsAddress = rawSmsAddress,
        color = color,
        additionalSmsData = additionalSmsData,
        investmentPlatform = investmentPlatform,
    )

    companion object {
        fun fromDomain(t: Transaction) = TransactionEntity(
            id = t.id,
            amount = t.amount,
            type = t.type.name,
            category = t.category,
            merchant = t.merchant,
            description = t.description,
            date = t.date,
            source = t.source.name,
            smsBody = t.smsBody,
            isVerified = t.isVerified,
            balance = t.balance,
            rawSmsAddress = t.rawSmsAddress,
            color = t.color,
            additionalSmsData = t.additionalSmsData,
            investmentPlatform = t.investmentPlatform,
        )
    }
}
