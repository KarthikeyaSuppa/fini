package com.fini.data.db.dao

import androidx.room.*
import com.fini.data.db.entity.LendEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LendDao {

    @Query("SELECT * FROM lend_records ORDER BY date DESC")
    fun observeAll(): Flow<List<LendEntity>>

    @Query("SELECT * FROM lend_records WHERE isRepaid = 0 ORDER BY date DESC")
    fun observeActive(): Flow<List<LendEntity>>

    @Query("SELECT * FROM lend_records WHERE isRepaid = 1 ORDER BY date DESC")
    fun observeRepaid(): Flow<List<LendEntity>>

    @Query("SELECT * FROM lend_records WHERE referenceId = :refId AND isRepaid = 0")
    suspend fun findByReferenceId(refId: String): LendEntity?

    @Query("SELECT * FROM lend_records WHERE friendName LIKE '%' || :q || '%' OR referenceId LIKE '%' || :q || '%'")
    fun search(q: String): Flow<List<LendEntity>>

    @Query("SELECT * FROM lend_records WHERE id = :id")
    suspend fun getById(id: String): LendEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LendEntity)

    @Update
    suspend fun update(entity: LendEntity)

    @Query("DELETE FROM lend_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM lend_records WHERE isOnline = 0 AND isRepaid = 0")
    fun observeOfflineLentTotal(): Flow<Double>
}
