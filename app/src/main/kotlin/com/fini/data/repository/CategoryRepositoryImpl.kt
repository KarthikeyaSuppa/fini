package com.fini.data.repository

import com.fini.data.db.dao.CategoryDao
import com.fini.data.db.entity.CategoryEntity
import com.fini.domain.model.Category
import com.fini.domain.model.DefaultCategories
import com.fini.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CategoryRepositoryImpl @Inject constructor(
    private val dao: CategoryDao,
) : CategoryRepository {

    override fun observeAll(): Flow<List<Category>> =
        dao.observeAll().map { it.map(CategoryEntity::toDomain) }

    override suspend fun getById(id: String): Category? =
        dao.getById(id)?.toDomain()

    override suspend fun add(category: Category) =
        dao.insert(CategoryEntity.fromDomain(category))

    override suspend fun update(category: Category) =
        dao.update(CategoryEntity.fromDomain(category))

    override suspend fun delete(category: Category) =
        dao.delete(CategoryEntity.fromDomain(category))

    override suspend fun seedDefaults() {
        dao.insertAll(DefaultCategories.map(CategoryEntity::fromDomain))
    }

    override suspend fun findByKeyword(text: String): Category? {
        val lower = text.lowercase().trim()
        val all = dao.getAll()
        return all.map { it.toDomain() }.find { cat ->
            // Match if category name or ID prefix contains the search text, or vice versa
            cat.name.lowercase().contains(lower) ||
            cat.id.substringBefore("_").contains(lower) ||
            lower.contains(cat.name.lowercase()) ||
            lower.contains(cat.id.substringBefore("_"))
        }
    }
}
