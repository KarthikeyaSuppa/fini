package com.fini.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fini.domain.model.SavingsPot
import com.fini.domain.model.SavingsPotStatus

@Entity(tableName = "savings_pots")
data class SavingsPotEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    @ColumnInfo(defaultValue = "") val note: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "ACTIVE") val status: String,
    val resolvedAt: Long? = null,
) {
    fun toDomain() = SavingsPot(
        id = id,
        name = name,
        amount = amount,
        note = note,
        createdAt = createdAt,
        status = SavingsPotStatus.valueOf(status),
        resolvedAt = resolvedAt,
    )

    companion object {
        fun fromDomain(p: SavingsPot) = SavingsPotEntity(
            id = p.id,
            name = p.name,
            amount = p.amount,
            note = p.note,
            createdAt = p.createdAt,
            status = p.status.name,
            resolvedAt = p.resolvedAt,
        )
    }
}
