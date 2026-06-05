package com.fini.domain.repository

import com.fini.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    suspend fun getById(id: String): Category?
    suspend fun add(category: Category)
    suspend fun update(category: Category)
    suspend fun delete(category: Category)
    suspend fun seedDefaults()
    suspend fun findByKeyword(text: String): Category?
}
