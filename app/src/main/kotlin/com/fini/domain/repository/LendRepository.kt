package com.fini.domain.repository

import com.fini.domain.model.LendRecord
import kotlinx.coroutines.flow.Flow

interface LendRepository {
    fun observeAll(): Flow<List<LendRecord>>
    fun observeActive(): Flow<List<LendRecord>>
    fun observeRepaid(): Flow<List<LendRecord>>
    fun search(query: String): Flow<List<LendRecord>>
    suspend fun findByReferenceId(refId: String): LendRecord?
    suspend fun getById(id: String): LendRecord?
    suspend fun insert(record: LendRecord)
    suspend fun update(record: LendRecord)
    suspend fun deleteById(id: String)
    suspend fun markRepaid(id: String, repaidAmount: Double)
    fun observeOfflineLentTotal(): Flow<Double>
    suspend fun linkTransaction(lendId: String, txnId: String)
    suspend fun markRepaidOnline(lendId: String, repaidTxnId: String, repaidAmount: Double)
}
