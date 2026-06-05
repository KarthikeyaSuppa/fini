package com.fini.domain.model

enum class NeedType { NEED, WANT, SAVINGS }

data class Category(
    val id: String,
    val name: String,
    val icon: String,
    val colorHex: String,
    val monthlyBudget: Double? = null,
    val needType: NeedType = NeedType.WANT,
)

val DefaultCategories = listOf(
    Category("food", "Food", "🍔", "#FF7043", needType = NeedType.NEED),
    Category("transport", "Transport", "🚗", "#42A5F5", needType = NeedType.NEED),
    Category("rent", "Rent", "🏠", "#AB47BC", needType = NeedType.NEED),
    Category("utilities", "Utilities", "💡", "#26C6DA", needType = NeedType.NEED),
    Category("healthcare", "Healthcare", "🏥", "#EF5350", needType = NeedType.NEED),
    Category("emi", "EMI", "🏦", "#7E57C2", needType = NeedType.NEED),
    Category("shopping", "Shopping", "🛍️", "#FF7043", needType = NeedType.WANT),
    Category("entertainment", "Entertainment", "🎬", "#66BB6A", needType = NeedType.WANT),
    Category("dining", "Dining Out", "🍽️", "#FFA726", needType = NeedType.WANT),
    Category("investment", "Investment", "📈", "#26A69A", needType = NeedType.SAVINGS),
    Category("transfer", "Transfer", "↔️", "#78909C", needType = NeedType.WANT),
    Category("salary", "Salary", "💰", "#4CAF50", needType = NeedType.SAVINGS),
    Category("other", "Other", "📦", "#BDBDBD", needType = NeedType.WANT),
    Category("lent", "Lent", "🤝", "#FF7043", needType = NeedType.WANT),
    Category("lend_repaid", "Repaid Lend", "✅", "#4CAF50", needType = NeedType.WANT),
    Category("recharge", "Recharge", "📱", "#42A5F5", needType = NeedType.NEED),
    Category("subscriptions", "Subscriptions", "🔄", "#AB47BC", needType = NeedType.WANT),
)
