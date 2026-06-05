package com.fini.data.repository

import com.fini.data.db.dao.SavingsPotDao
import com.fini.data.db.entity.SavingsPotEntity
import com.fini.domain.model.SavingsPot
import com.fini.domain.model.SavingsPotStatus
import com.fini.domain.repository.SavingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavingsRepositoryImpl @Inject constructor(
    private val dao: SavingsPotDao,
) : SavingsRepository {

    override fun observeAll(): Flow<List<SavingsPot>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeActive(): Flow<List<SavingsPot>> =
        dao.observeActive().map { list -> list.map { it.toDomain() } }

    override fun observeActiveTotal(): Flow<Double> = dao.observeActiveTotal()

    override suspend fun add(pot: SavingsPot) = dao.insert(SavingsPotEntity.fromDomain(pot))

    override suspend fun setStatus(id: String, status: SavingsPotStatus, resolvedAt: Long?) {
        val existing = dao.getById(id) ?: return
        dao.update(existing.copy(status = status.name, resolvedAt = resolvedAt))
    }

    override suspend fun delete(id: String) = dao.deleteById(id)
}
