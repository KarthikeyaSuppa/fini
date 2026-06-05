package com.fini.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fini.domain.model.UserSubscription

@Entity(tableName = "user_subscriptions")
data class UserSubscriptionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    @ColumnInfo(defaultValue = "other") val category: String,
    @ColumnInfo(defaultValue = "monthly") val billingCycle: String,
    val nextDueDate: Long,
    @ColumnInfo(defaultValue = "") val linkedTransactionId: String,
    @ColumnInfo(defaultValue = "#607D8B") val colorHex: String,
) {
    fun toDomain() = UserSubscription(
        id = id,
        name = name,
        amount = amount,
        category = category,
        billingCycle = billingCycle,
        nextDueDate = nextDueDate,
        linkedTransactionId = linkedTransactionId,
        colorHex = colorHex,
    )

    companion object {
        fun fromDomain(s: UserSubscription) = UserSubscriptionEntity(
            id = s.id,
            name = s.name,
            amount = s.amount,
            category = s.category,
            billingCycle = s.billingCycle,
            nextDueDate = s.nextDueDate,
            linkedTransactionId = s.linkedTransactionId,
            colorHex = s.colorHex,
        )
    }
}
