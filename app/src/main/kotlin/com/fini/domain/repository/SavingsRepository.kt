package com.fini.domain.repository

import com.fini.domain.model.SavingsPot
import com.fini.domain.model.SavingsPotStatus
import kotlinx.coroutines.flow.Flow

interface SavingsRepository {
    fun observeAll(): Flow<List<SavingsPot>>
    fun observeActive(): Flow<List<SavingsPot>>
    fun observeActiveTotal(): Flow<Double>
    suspend fun add(pot: SavingsPot)
    suspend fun setStatus(id: String, status: SavingsPotStatus, resolvedAt: Long? = null)
    suspend fun delete(id: String)
}
