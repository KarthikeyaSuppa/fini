package com.fini.domain.repository

import com.fini.domain.model.UserSubscription
import kotlinx.coroutines.flow.Flow

interface UserSubscriptionRepository {
    fun observeAll(): Flow<List<UserSubscription>>
    suspend fun add(sub: UserSubscription)
    suspend fun update(sub: UserSubscription)
    suspend fun delete(id: String)
}
