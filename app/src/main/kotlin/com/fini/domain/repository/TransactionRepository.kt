package com.fini.domain.repository

import com.fini.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    fun observeByDateRange(startMs: Long, endMs: Long): Flow<List<Transaction>>
    fun observeUnverified(): Flow<List<Transaction>>
    fun search(query: String): Flow<List<Transaction>>
    suspend fun add(transaction: Transaction)
    suspend fun addAll(transactions: List<Transaction>)
    suspend fun update(transaction: Transaction)
    suspend fun delete(id: String)
    suspend fun sumCredits(startMs: Long, endMs: Long): Double
    suspend fun sumDebits(startMs: Long, endMs: Long): Double
    suspend fun expensesByCategory(startMs: Long, endMs: Long): Map<String, Double>
    suspend fun dailyDebits(startMs: Long, endMs: Long): Map<Long, Double>
    suspend fun findSimilar(amountMin: Double, amountMax: Double, dateFrom: Long, dateTo: Long): List<Transaction>
}
