package com.fini.data.db.dao

import androidx.room.*
import com.fini.data.db.entity.SavingsPotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsPotDao {
    @Query("SELECT * FROM savings_pots ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavingsPotEntity>>

    @Query("SELECT * FROM savings_pots WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<SavingsPotEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM savings_pots WHERE status = 'ACTIVE'")
    fun observeActiveTotal(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pot: SavingsPotEntity)

    @Update
    suspend fun update(pot: SavingsPotEntity)

    @Query("SELECT * FROM savings_pots WHERE id = :id")
    suspend fun getById(id: String): SavingsPotEntity?

    @Query("DELETE FROM savings_pots WHERE id = :id")
    suspend fun deleteById(id: String)
}
