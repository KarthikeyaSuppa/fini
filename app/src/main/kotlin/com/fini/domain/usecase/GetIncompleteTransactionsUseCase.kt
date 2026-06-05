package com.fini.domain.usecase

import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetIncompleteTransactionsUseCase @Inject constructor(
    private val repo: TransactionRepository,
) {
    fun observe(): Flow<List<Transaction>> = repo.observeAll().map { all ->
        all.filter { isIncomplete(it) }
    }

    companion object {
        fun isIncomplete(t: Transaction): Boolean =
            t.merchant.equals("Unknown", ignoreCase = true) ||
            (t.source == TransactionSource.SMS && t.description.isBlank()) ||
            (t.source == TransactionSource.SMS && t.category.equals("other", ignoreCase = true))
    }
}
