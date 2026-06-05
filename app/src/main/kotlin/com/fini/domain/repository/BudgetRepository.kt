package com.fini.domain.repository

import com.fini.domain.model.Budget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeByMonth(month: Int, year: Int): Flow<List<Budget>>
    suspend fun add(budget: Budget)
    suspend fun update(budget: Budget)
    suspend fun updateSpent(id: String, spent: Double)
    suspend fun delete(budget: Budget)
}
