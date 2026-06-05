package com.fini.domain.model

data class Budget(
    val id: String,
    val month: Int,
    val year: Int,
    val categoryId: String?,
    val limitAmount: Double,
    val spentAmount: Double = 0.0,
) {
    val percentUsed: Double get() = if (limitAmount > 0) spentAmount / limitAmount else 0.0
    val remaining: Double get() = limitAmount - spentAmount
    val isOverBudget: Boolean get() = spentAmount > limitAmount
}

data class BudgetStatus(
    val budget: Budget,
    val category: Category,
)
