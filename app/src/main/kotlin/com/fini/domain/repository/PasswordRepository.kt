package com.fini.domain.repository

import com.fini.domain.model.PasswordEntry
import kotlinx.coroutines.flow.Flow

interface PasswordRepository {
    fun observeAll(): Flow<List<PasswordEntry>>
    fun search(query: String): Flow<List<PasswordEntry>>
    suspend fun getById(id: String): PasswordEntry?
    suspend fun insert(entry: PasswordEntry)
    suspend fun update(entry: PasswordEntry)
    suspend fun deleteById(id: String)
}
