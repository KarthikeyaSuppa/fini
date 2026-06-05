package com.fini.data.db.dao

import androidx.room.*
import com.fini.data.db.entity.UserSubscriptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSubscriptionDao {
    @Query("SELECT * FROM user_subscriptions ORDER BY name ASC")
    fun observeAll(): Flow<List<UserSubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sub: UserSubscriptionEntity)

    @Update
    suspend fun update(sub: UserSubscriptionEntity)

    @Query("DELETE FROM user_subscriptions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM user_subscriptions WHERE id = :id")
    suspend fun getById(id: String): UserSubscriptionEntity?
}
