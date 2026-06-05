package com.fini.data.db.dao

import androidx.room.*
import com.fini.data.db.entity.PasswordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordDao {

    @Query("SELECT * FROM passwords ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PasswordEntity>>

    @Query("SELECT * FROM passwords WHERE id = :id")
    suspend fun getById(id: String): PasswordEntity?

    @Query("SELECT * FROM passwords WHERE title LIKE '%' || :q || '%' OR username LIKE '%' || :q || '%' OR url LIKE '%' || :q || '%'")
    fun search(q: String): Flow<List<PasswordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PasswordEntity)

    @Update
    suspend fun update(entry: PasswordEntity)

    @Delete
    suspend fun delete(entry: PasswordEntity)

    @Query("DELETE FROM passwords WHERE id = :id")
    suspend fun deleteById(id: String)
}
