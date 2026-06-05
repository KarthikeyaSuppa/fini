package com.fini.data.repository

import com.fini.data.db.dao.UserSubscriptionDao
import com.fini.data.db.entity.UserSubscriptionEntity
import com.fini.domain.model.UserSubscription
import com.fini.domain.repository.UserSubscriptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserSubscriptionRepositoryImpl @Inject constructor(
    private val dao: UserSubscriptionDao,
) : UserSubscriptionRepository {

    override fun observeAll(): Flow<List<UserSubscription>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun add(sub: UserSubscription) =
        dao.insert(UserSubscriptionEntity.fromDomain(sub))

    override suspend fun update(sub: UserSubscription) =
        dao.update(UserSubscriptionEntity.fromDomain(sub))

    override suspend fun delete(id: String) = dao.deleteById(id)
}
