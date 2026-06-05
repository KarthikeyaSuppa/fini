package com.fini.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fini.domain.model.Budget

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String,
    val month: Int,
    val year: Int,
    val categoryId: String?,
    val limitAmount: Double,
    val spentAmount: Double,
) {
    fun toDomain() = Budget(
        id = id,
        month = month,
        year = year,
        categoryId = categoryId,
        limitAmount = limitAmount,
        spentAmount = spentAmount,
    )

    companion object {
        fun fromDomain(b: Budget) = BudgetEntity(
            id = b.id,
            month = b.month,
            year = b.year,
            categoryId = b.categoryId,
            limitAmount = b.limitAmount,
            spentAmount = b.spentAmount,
        )
    }
}
