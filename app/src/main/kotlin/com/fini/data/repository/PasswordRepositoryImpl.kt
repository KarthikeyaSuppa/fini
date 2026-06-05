package com.fini.data.repository

import com.fini.data.db.dao.PasswordDao
import com.fini.data.db.entity.PasswordEntity
import com.fini.domain.model.PasswordEntry
import com.fini.domain.repository.PasswordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordRepositoryImpl @Inject constructor(
    private val dao: PasswordDao,
) : PasswordRepository {

    override fun observeAll(): Flow<List<PasswordEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun search(query: String): Flow<List<PasswordEntry>> =
        dao.search(query).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): PasswordEntry? =
        dao.getById(id)?.toDomain()

    override suspend fun insert(entry: PasswordEntry) =
        dao.insert(PasswordEntity.fromDomain(entry))

    override suspend fun update(entry: PasswordEntry) =
        dao.insert(PasswordEntity.fromDomain(entry)) // REPLACE strategy handles update

    override suspend fun deleteById(id: String) =
        dao.deleteById(id)
}
