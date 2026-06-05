package com.fini.domain.model

data class AnalyticsSummary(
    val totalIncome: Double,       // only CREDIT transactions matching income patterns
    val totalExpenses: Double,     // all DEBIT transactions
    val savingsRate: Double,
    val needsAmount: Double,
    val wantsAmount: Double,
    val savingsAmount: Double,
    val emergencyFundMonths: Double,
    val monthlyBurnRate: Double,
    val sipTotal: Double,
    val budgetStatuses: List<BudgetStatus>,
    val expensesByCategory: Map<String, Double>,
    val dailySpend: Map<Long, Double>,
    val capital: Double = 0.0,     // user-declared bank balance (the "NET" display value)
    val allCreditsTotal: Double = 0.0, // sum of ALL credits (for analytics tabs, no pattern filter)
) {
    // NET shown on Dashboard = capital (the user's actual declared balance)
    // For analytics comparisons, still expose the income-minus-expenses figure
    val netBalance: Double get() = capital

    companion object {
        val Empty = AnalyticsSummary(
            totalIncome = 0.0,
            totalExpenses = 0.0,
            savingsRate = 0.0,
            needsAmount = 0.0,
            wantsAmount = 0.0,
            savingsAmount = 0.0,
            emergencyFundMonths = 0.0,
            monthlyBurnRate = 0.0,
            sipTotal = 0.0,
            budgetStatuses = emptyList(),
            expensesByCategory = emptyMap(),
            dailySpend = emptyMap(),
            capital = 0.0,
            allCreditsTotal = 0.0,
        )
    }
}

data class Subscription(
    val merchant: String,
    val amount: Double,
    val category: String,
    val lastChargeDate: Long,
    val nextExpectedDate: Long,
    val occurrences: Int,
)
