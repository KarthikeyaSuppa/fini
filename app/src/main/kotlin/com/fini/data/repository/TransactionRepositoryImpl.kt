package com.fini.data.repository

import com.fini.data.db.dao.CategorySum
import com.fini.data.db.dao.TransactionDao
import com.fini.data.db.entity.TransactionEntity
import com.fini.domain.model.Transaction
import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TransactionRepositoryImpl @Inject constructor(
    private val dao: TransactionDao,
) : TransactionRepository {

    override fun observeAll(): Flow<List<Transaction>> =
        dao.observeAll().map { it.map(TransactionEntity::toDomain) }

    override fun observeByDateRange(startMs: Long, endMs: Long): Flow<List<Transaction>> =
        dao.observeByDateRange(startMs, endMs).map { it.map(TransactionEntity::toDomain) }

    override fun observeUnverified(): Flow<List<Transaction>> =
        dao.observeUnverified().map { it.map(TransactionEntity::toDomain) }

    override fun search(query: String): Flow<List<Transaction>> =
        dao.search(query).map { it.map(TransactionEntity::toDomain) }

    override suspend fun add(transaction: Transaction) =
        dao.insert(TransactionEntity.fromDomain(transaction))

    override suspend fun addAll(transactions: List<Transaction>) =
        dao.insertAll(transactions.map(TransactionEntity::fromDomain))

    override suspend fun update(transaction: Transaction) =
        dao.update(TransactionEntity.fromDomain(transaction))

    override suspend fun delete(id: String) = dao.deleteById(id)

    override suspend fun sumCredits(startMs: Long, endMs: Long): Double =
        dao.sumCredits(startMs, endMs) ?: 0.0

    override suspend fun sumDebits(startMs: Long, endMs: Long): Double =
        dao.sumDebits(startMs, endMs) ?: 0.0

    override suspend fun expensesByCategory(startMs: Long, endMs: Long): Map<String, Double> =
        dao.sumByCategory(startMs, endMs).associate { it.category to it.total }

    override suspend fun dailyDebits(startMs: Long, endMs: Long): Map<Long, Double> =
        dao.dailyDebits(startMs, endMs).associate { it.date to it.total }

    override suspend fun findSimilar(amountMin: Double, amountMax: Double, dateFrom: Long, dateTo: Long): List<Transaction> =
        dao.findSimilar(amountMin, amountMax, dateFrom, dateTo).map(TransactionEntity::toDomain)
}
