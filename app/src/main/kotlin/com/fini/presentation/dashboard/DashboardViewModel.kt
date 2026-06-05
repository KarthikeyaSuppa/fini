package com.fini.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.llm.LlamaEngine
import com.fini.data.preferences.AppPreferences
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.Subscription
import com.fini.domain.usecase.DetectSubscriptionsUseCase
import com.fini.domain.usecase.GetAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    getAnalyticsUseCase: GetAnalyticsUseCase,
    detectSubscriptionsUseCase: DetectSubscriptionsUseCase,
    private val llamaEngine: LlamaEngine,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    val analytics: StateFlow<AnalyticsSummary> = getAnalyticsUseCase
        .observeCurrentMonth()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary.Empty)

    val subscriptions: StateFlow<List<Subscription>> = detectSubscriptionsUseCase
        .observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capital: StateFlow<Double> = appPreferences.capital
    val hasSetCapital: Boolean get() = appPreferences.hasSetCapital
    val incomePatterns: StateFlow<List<String>> = appPreferences.incomePatterns

    private val _insight = MutableStateFlow("")
    val insight: StateFlow<String> = _insight
    private var llmInsightDone = false

    init {
        viewModelScope.launch {
            analytics.collect { a ->
                if (!llmInsightDone) _insight.value = templatedInsight(a)
            }
        }
        viewModelScope.launch {
            val a = analytics.first { it != AnalyticsSummary.Empty }
            llamaEngine.statusFlow.map { it.isReady }.first { it }
            val reply = llamaEngine.chat(
                userMessage = insightPrompt(a),
                systemPrompt = "You are Fini, a concise personal-finance assistant. " +
                    "Reply with ONE short, specific, encouraging insight (max 25 words). " +
                    "No greeting, no preamble, no lists.",
                maxTokens = 60,
            )
            if (reply.isNotBlank()) {
                _insight.value = reply.trim()
                llmInsightDone = true
            }
        }
    }

    fun setCapital(amount: Double) = appPreferences.setCapital(amount)

    fun addIncomePattern(pattern: String) = appPreferences.addIncomePattern(pattern)
    fun removeIncomePattern(pattern: String) = appPreferences.removeIncomePattern(pattern)

    private fun insightPrompt(a: AnalyticsSummary): String {
        val top = a.expensesByCategory.maxByOrNull { it.value }?.key ?: "—"
        return "This month: income ₹${a.totalIncome.toLong()}, expenses ₹${a.totalExpenses.toLong()}, " +
            "savings rate ${"%.0f".format(a.savingsRate)}%, top category $top. Give one insight."
    }

    private fun templatedInsight(a: AnalyticsSummary): String {
        if (a == AnalyticsSummary.Empty || (a.totalIncome == 0.0 && a.totalExpenses == 0.0)) {
            return "Add a transaction or scan your SMS to see personalised insights here."
        }
        val rate = a.savingsRate
        val top = a.expensesByCategory.maxByOrNull { it.value }?.key?.replaceFirstChar { it.uppercase() }
        return when {
            rate >= 20 -> "Great month — you're saving ${"%.0f".format(rate)}% of your income." +
                (top?.let { " Biggest spend: $it." } ?: "")
            rate >= 0 -> "You're saving ${"%.0f".format(rate)}% so far." +
                (top?.let { " Watch your $it spending to save more." } ?: "")
            else -> "You're spending more than you earn this month." +
                (top?.let { " $it is your largest category." } ?: "")
        }
    }
}
