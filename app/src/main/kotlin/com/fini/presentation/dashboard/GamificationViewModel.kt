package com.fini.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.domain.model.TransactionType
import com.fini.domain.repository.TransactionRepository
import com.fini.domain.usecase.GetAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

data class WeekStats(
    val weekSpend: Double,
    val topCategory: String,
    val streakDays: Int,
    val personalityEmoji: String,
    val personalityName: String,
    val personalityDesc: String,
)

@HiltViewModel
class GamificationViewModel @Inject constructor(
    private val transactionRepo: TransactionRepository,
    analyticsUseCase: GetAnalyticsUseCase,
) : ViewModel() {

    val weekStats: StateFlow<WeekStats> = combine(
        transactionRepo.observeAll(),
        analyticsUseCase.observeCurrentMonth(),
    ) { transactions, analytics ->
        val now = System.currentTimeMillis()
        val sevenDaysAgo = now - 7 * 86_400_000L

        val weekTxns = transactions.filter { it.date >= sevenDaysAgo }
        val weekSpend = weekTxns.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
        val topCategory = weekTxns
            .filter { it.type == TransactionType.DEBIT }
            .groupBy { it.category }
            .maxByOrNull { it.value.size }
            ?.key ?: "other"

        val streakDays = computeStreak(transactions)

        val (emoji, name, desc) = computePersonality(analytics.savingsRate, topCategory, analytics.netBalance)

        WeekStats(
            weekSpend = weekSpend,
            topCategory = topCategory,
            streakDays = streakDays,
            personalityEmoji = emoji,
            personalityName = name,
            personalityDesc = desc,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyWeekStats())

    private fun computeStreak(transactions: List<com.fini.domain.model.Transaction>): Int {
        val cal = Calendar.getInstance()
        val todayKey = dayKey(cal)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayKey = dayKey(cal)

        val activeDays = transactions
            .map { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.date }
                dayKey(c)
            }
            .toSet()

        val startKey = when {
            activeDays.contains(todayKey) -> todayKey
            activeDays.contains(yesterdayKey) -> yesterdayKey
            else -> return 0
        }

        var streak = 0
        val c = Calendar.getInstance()
        if (!activeDays.contains(todayKey)) c.add(Calendar.DAY_OF_YEAR, -1)
        while (activeDays.contains(dayKey(c))) {
            streak++
            c.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun dayKey(cal: Calendar): String =
        "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"

    private fun computePersonality(savingsRate: Double, topCat: String, netBalance: Double): Triple<String, String, String> {
        val foodCats = setOf("food", "dining")
        return when {
            savingsRate >= 30 -> Triple("🦉", "The Saver", "You keep more than you spend")
            topCat in foodCats -> Triple("🍽️", "The Foodie", "Your wallet knows good taste")
            netBalance < 0 -> Triple("🚀", "The Big Spender", "Living life at full throttle")
            else -> Triple("⚖️", "The Balancer", "Steady and consistent")
        }
    }

    private fun emptyWeekStats() = WeekStats(
        weekSpend = 0.0,
        topCategory = "other",
        streakDays = 0,
        personalityEmoji = "⚖️",
        personalityName = "The Balancer",
        personalityDesc = "Steady and consistent",
    )
}
