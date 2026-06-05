package com.fini.data.db.dao

import androidx.room.*
import com.fini.data.db.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE date >= :startMs AND date < :endMs ORDER BY date DESC")
    fun observeByDateRange(startMs: Long, endMs: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isVerified = 0 ORDER BY date DESC")
    fun observeUnverified(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE category = :categoryId AND date >= :startMs AND date < :endMs")
    suspend fun getByCategory(categoryId: String, startMs: Long, endMs: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'CREDIT' AND date >= :startMs AND date < :endMs")
    suspend fun sumCredits(startMs: Long, endMs: Long): Double?

    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'DEBIT' AND date >= :startMs AND date < :endMs")
    suspend fun sumDebits(startMs: Long, endMs: Long): Double?

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE type = 'DEBIT' AND date >= :startMs AND date < :endMs GROUP BY category")
    suspend fun sumByCategory(startMs: Long, endMs: Long): List<CategorySum>

    @Query("SELECT date, SUM(amount) as total FROM transactions WHERE type = 'DEBIT' AND date >= :startMs AND date < :endMs GROUP BY date / 86400000")
    suspend fun dailyDebits(startMs: Long, endMs: Long): List<DailySum>

    @Query("SELECT * FROM transactions WHERE merchant LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY date DESC")
    fun search(query: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE amount BETWEEN :amountMin AND :amountMax AND date BETWEEN :dateFrom AND :dateTo LIMIT 5")
    suspend fun findSimilar(amountMin: Double, amountMax: Double, dateFrom: Long, dateTo: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE category = :categoryId ORDER BY date DESC LIMIT 1")
    suspend fun getLatestByCategory(categoryId: String): TransactionEntity?
}

data class CategorySum(val category: String, val total: Double)
data class DailySum(val date: Long, val total: Double)
