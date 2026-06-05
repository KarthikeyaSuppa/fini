package com.fini.domain.usecase

import com.fini.domain.model.Subscription
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionType
import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class DetectSubscriptionsUseCase @Inject constructor(
    private val transactionRepo: TransactionRepository,
) {
    fun observe(): Flow<List<Subscription>> = transactionRepo.observeAll().map { all ->
        detect(all)
    }

    private fun detect(transactions: List<Transaction>): List<Subscription> {
        val debits = transactions.filter { it.type == TransactionType.DEBIT }
        val grouped = debits.groupBy { Pair(it.merchant.uppercase(), it.amount) }

        return grouped.mapNotNull { (key, txns) ->
            if (txns.size < 2) return@mapNotNull null
            val sorted = txns.sortedBy { it.date }
            val gaps = sorted.zipWithNext { a, b ->
                TimeUnit.MILLISECONDS.toDays(b.date - a.date)
            }
            val avgGap = gaps.average()
            if (avgGap !in 26.0..35.0) return@mapNotNull null

            val last = sorted.last()
            val nextExpectedMs = last.date + TimeUnit.DAYS.toMillis(avgGap.toLong())
            Subscription(
                merchant = key.first,
                amount = key.second,
                category = last.category,
                lastChargeDate = last.date,
                nextExpectedDate = nextExpectedMs,
                occurrences = txns.size,
            )
        }.sortedBy { it.nextExpectedDate }
    }
}
