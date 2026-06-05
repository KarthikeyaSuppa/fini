package com.fini.data.repository

import com.fini.data.db.dao.LendDao
import com.fini.data.db.entity.LendEntity
import com.fini.domain.model.LendRecord
import com.fini.domain.repository.LendRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LendRepositoryImpl @Inject constructor(
    private val dao: LendDao,
) : LendRepository {

    override fun observeAll(): Flow<List<LendRecord>> =
        dao.observeAll().map { it.map { e -> e.toDomain() } }

    override fun observeActive(): Flow<List<LendRecord>> =
        dao.observeActive().map { it.map { e -> e.toDomain() } }

    override fun observeRepaid(): Flow<List<LendRecord>> =
        dao.observeRepaid().map { it.map { e -> e.toDomain() } }

    override fun search(query: String): Flow<List<LendRecord>> =
        dao.search(query).map { it.map { e -> e.toDomain() } }

    override suspend fun findByReferenceId(refId: String): LendRecord? =
        dao.findByReferenceId(refId)?.toDomain()

    override suspend fun getById(id: String): LendRecord? =
        dao.getById(id)?.toDomain()

    override suspend fun insert(record: LendRecord) =
        dao.insert(LendEntity.fromDomain(record))

    override suspend fun update(record: LendRecord) =
        dao.insert(LendEntity.fromDomain(record))

    override suspend fun deleteById(id: String) =
        dao.deleteById(id)

    override suspend fun markRepaid(id: String, repaidAmount: Double) {
        val entity = dao.getById(id) ?: return
        dao.insert(entity.copy(isRepaid = true, repaidAmount = repaidAmount))
    }

    override fun observeOfflineLentTotal(): Flow<Double> = dao.observeOfflineLentTotal()

    override suspend fun linkTransaction(lendId: String, txnId: String) {
        val entity = dao.getById(lendId) ?: return
        dao.insert(entity.copy(linkedTransactionId = txnId, isOnline = true))
    }

    override suspend fun markRepaidOnline(lendId: String, repaidTxnId: String, repaidAmount: Double) {
        val entity = dao.getById(lendId) ?: return
        dao.insert(entity.copy(
            isRepaid = true,
            repaidAmount = repaidAmount,
            repaidTransactionId = repaidTxnId,
            repaidDate = System.currentTimeMillis(),
            repaidOnline = true,
        ))
    }
}
