package com.fini.domain.usecase

import com.fini.data.preferences.AppPreferences
import com.fini.domain.model.*
import com.fini.domain.repository.BudgetRepository
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import javax.inject.Inject

class GetAnalyticsUseCase @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val categoryRepo: CategoryRepository,
    private val appPreferences: AppPreferences,
) {
    fun observeCurrentMonth(): Flow<AnalyticsSummary> {
        val (startMs, endMs) = currentMonthRange()
        val cal = Calendar.getInstance()
        return combine(
            transactionRepo.observeByDateRange(startMs, endMs),
            budgetRepo.observeByMonth(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR)),
            categoryRepo.observeAll(),
            appPreferences.capital,
            appPreferences.incomePatterns,
        ) { transactions, budgets, categories, capital, incomePatterns ->
            compute(transactions, budgets, categories, startMs, endMs, capital, incomePatterns)
        }
    }

    fun observeForRange(startMs: Long, endMs: Long): Flow<AnalyticsSummary> {
        val cal = Calendar.getInstance()
        return combine(
            transactionRepo.observeByDateRange(startMs, endMs),
            budgetRepo.observeByMonth(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR)),
            categoryRepo.observeAll(),
            appPreferences.capital,
            appPreferences.incomePatterns,
        ) { transactions, budgets, categories, capital, incomePatterns ->
            compute(transactions, budgets, categories, startMs, endMs, capital, incomePatterns)
        }
    }

    private fun compute(
        transactions: List<Transaction>,
        budgets: List<Budget>,
        categories: List<Category>,
        startMs: Long,
        endMs: Long,
        capital: Double,
        incomePatterns: List<String>,
    ): AnalyticsSummary {
        val categoryMap = categories.associateBy { it.id }

        val credits = transactions.filter { it.type == TransactionType.CREDIT }
        val debits = transactions.filter { it.type == TransactionType.DEBIT }

        // Income = only credits matching salary/employer patterns
        val incomeCredits = if (incomePatterns.isEmpty()) {
            credits
        } else {
            credits.filter { tx ->
                incomePatterns.any { pattern ->
                    tx.merchant.contains(pattern, ignoreCase = true) ||
                    tx.description.contains(pattern, ignoreCase = true) ||
                    (tx.smsBody?.contains(pattern, ignoreCase = true) == true)
                }
            }
        }

        val totalIncome = incomeCredits.sumOf { it.amount }
        val allCreditsTotal = credits.sumOf { it.amount }
        val totalExpenses = debits.sumOf { it.amount }
        val savingsRate = if (allCreditsTotal > 0) (allCreditsTotal - totalExpenses) / allCreditsTotal * 100.0 else 0.0

        val expensesByCategory = debits.groupBy { it.category }
            .mapValues { (_, txns) -> txns.sumOf { it.amount } }

        val needsAmount = debits
            .filter { categoryMap[it.category]?.needType == NeedType.NEED }
            .sumOf { it.amount }
        val wantsAmount = debits
            .filter { categoryMap[it.category]?.needType == NeedType.WANT }
            .sumOf { it.amount }
        val savingsAmount = credits
            .filter { categoryMap[it.category]?.needType == NeedType.SAVINGS }
            .sumOf { it.amount }

        val sipTotal = transactions
            .filter { it.category == "investment" && it.type == TransactionType.DEBIT }
            .sumOf { it.amount }

        val daysInRange = ((endMs - startMs) / 86400000.0).coerceAtLeast(1.0)
        val monthlyBurnRate = (totalExpenses / daysInRange) * 30.0

        val emergencyFundMonths = if (monthlyBurnRate > 0) {
            val estimatedSavings = allCreditsTotal - totalExpenses
            estimatedSavings / monthlyBurnRate
        } else 0.0

        val dailySpend = debits
            .groupBy { it.date / 86400000 * 86400000 }
            .mapValues { (_, txns) -> txns.sumOf { it.amount } }

        val budgetStatuses = budgets.mapNotNull { budget ->
            val category = categoryMap[budget.categoryId ?: return@mapNotNull null]
                ?: return@mapNotNull null
            val spent = expensesByCategory[budget.categoryId] ?: 0.0
            BudgetStatus(budget.copy(spentAmount = spent), category)
        }

        return AnalyticsSummary(
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            savingsRate = savingsRate,
            needsAmount = needsAmount,
            wantsAmount = wantsAmount,
            savingsAmount = savingsAmount,
            emergencyFundMonths = emergencyFundMonths.coerceAtLeast(0.0),
            monthlyBurnRate = monthlyBurnRate,
            sipTotal = sipTotal,
            budgetStatuses = budgetStatuses,
            expensesByCategory = expensesByCategory,
            dailySpend = dailySpend,
            capital = capital,
            allCreditsTotal = allCreditsTotal,
        )
    }

    private fun currentMonthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startMs = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return startMs to cal.timeInMillis
    }
}
