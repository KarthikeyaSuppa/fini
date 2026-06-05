package com.fini.data.repository

import com.fini.data.db.dao.BudgetDao
import com.fini.data.db.entity.BudgetEntity
import com.fini.domain.model.Budget
import com.fini.domain.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class BudgetRepositoryImpl @Inject constructor(
    private val dao: BudgetDao,
) : BudgetRepository {

    override fun observeByMonth(month: Int, year: Int): Flow<List<Budget>> =
        dao.observeByMonth(month, year).map { it.map(BudgetEntity::toDomain) }

    override suspend fun add(budget: Budget) =
        dao.insert(BudgetEntity.fromDomain(budget))

    override suspend fun update(budget: Budget) =
        dao.update(BudgetEntity.fromDomain(budget))

    override suspend fun updateSpent(id: String, spent: Double) =
        dao.updateSpent(id, spent)

    override suspend fun delete(budget: Budget) =
        dao.delete(BudgetEntity.fromDomain(budget))
}
