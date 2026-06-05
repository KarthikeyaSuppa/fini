package com.fini.data.chatbot

import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.Budget
import com.fini.domain.model.ChatActionResult
import com.fini.domain.model.LendRecord
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType
import com.fini.data.util.MathEvaluator
import com.fini.domain.model.Category
import com.fini.domain.model.NeedType
import com.fini.domain.repository.BudgetRepository
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.repository.LendRepository
import com.fini.domain.repository.TransactionRepository
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatBotAgent @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val lendRepo: LendRepository,
    private val categoryRepo: CategoryRepository,
) {

    fun querySpending(category: String?, analytics: AnalyticsSummary): ChatActionResult.SpendingQuery =
        if (category != null) {
            val amount = analytics.expensesByCategory[category] ?: 0.0
            ChatActionResult.SpendingQuery(
                breakdown = mapOf(category to amount),
                total = amount,
                categoryFilter = category,
            )
        } else {
            ChatActionResult.SpendingQuery(
                breakdown = analytics.expensesByCategory,
                total = analytics.totalExpenses,
                categoryFilter = null,
            )
        }

    suspend fun addTransaction(
        amount: Double,
        merchant: String?,
        category: String?,
        date: Long,
        type: TransactionType = TransactionType.DEBIT,
    ): ChatActionResult.TransactionCreated {
        val resolvedCategoryId = resolveOrCreateCategory(
            category,
            if (type == TransactionType.CREDIT) "salary" else "other"
        )
        val tx = Transaction(
            id = UUID.randomUUID().toString(),
            amount = amount,
            type = type,
            category = resolvedCategoryId,
            merchant = merchant ?: "Unknown",
            description = "Added via chat",
            date = date,
            source = TransactionSource.MANUAL,
            isVerified = true,
        )
        transactionRepo.add(tx)
        return ChatActionResult.TransactionCreated(tx)
    }

    private suspend fun resolveOrCreateCategory(keyword: String?, default: String): String {
        if (keyword.isNullOrBlank()) return default
        // Try to find an existing category matching the keyword
        categoryRepo.findByKeyword(keyword)?.let { return it.id }
        // Auto-create if not found
        val cleanId = keyword.lowercase().replace(Regex("[^a-z0-9]"), "_")
        val newCat = Category(
            id = cleanId,
            name = keyword.trim().replaceFirstChar { it.uppercase() },
            icon = "📦",
            colorHex = "#607D8B",
            needType = NeedType.WANT,
        )
        categoryRepo.add(newCat)
        return cleanId
    }

    /** Records money the user lent out (owed back to them) in the Lend tracker — NOT a transaction. */
    suspend fun addLend(
        person: String,
        amount: Double,
        dueDate: Long?,
        note: String,
    ): ChatActionResult.LendCreated {
        lendRepo.insert(
            LendRecord(
                id = UUID.randomUUID().toString(),
                friendName = person,
                description = "Lent via chat",
                amount = amount,
                date = System.currentTimeMillis(),
                reminderDate = dueDate,
                isRepaid = false,
                repaidAmount = 0.0,
                referenceId = "",
                notes = note,
            ),
        )
        return ChatActionResult.LendCreated(person, amount, dueDate)
    }

    // currentTransactions passed from ViewModel's StateFlow snapshot
    suspend fun deleteLastTransaction(
        merchant: String?,
        amount: Double?,
        currentTransactions: List<Transaction>,
    ): ChatActionResult.TransactionDeleted? {
        val target = currentTransactions
            .filter { it.type == TransactionType.DEBIT }
            .filter { merchant == null || it.merchant.contains(merchant, ignoreCase = true) }
            .filter { amount == null || kotlin.math.abs(it.amount - amount) < 1.0 }
            .maxByOrNull { it.date }
            ?: return null
        transactionRepo.delete(target.id)
        return ChatActionResult.TransactionDeleted(target.merchant, target.amount)
    }

    fun calculate(expression: String): ChatActionResult.MathResult {
        val result = MathEvaluator.evaluate(expression)
        val fmt = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
        val formatted = if (result == kotlin.math.floor(result) && !result.isInfinite())
            fmt.format(result.toLong())
        else fmt.format(result)
        return ChatActionResult.MathResult(expression, result, formatted)
    }

    suspend fun modifyTransaction(
        currentTransactions: List<Transaction>,
        merchant: String?,
        amount: Double?,
        newMerchant: String?,
        newAmount: Double?,
        newCategory: String?,
    ): ChatActionResult.TransactionUpdated? {
        val target = currentTransactions
            .filter { merchant == null || it.merchant.contains(merchant, ignoreCase = true) }
            .filter { amount == null || kotlin.math.abs(it.amount - amount) < 1.0 }
            .maxByOrNull { it.date } ?: return null
        val updated = target.copy(
            merchant = newMerchant?.replaceFirstChar { it.uppercase() } ?: target.merchant,
            amount = newAmount ?: target.amount,
            category = newCategory ?: target.category,
            isVerified = true,
        )
        transactionRepo.update(updated)
        return ChatActionResult.TransactionUpdated(
            beforeMerchant = target.merchant,
            beforeAmount = target.amount,
            afterMerchant = updated.merchant,
            afterAmount = updated.amount,
            afterCategory = updated.category,
        )
    }

    suspend fun setBudget(categoryId: String, limit: Double) {
        val cal = Calendar.getInstance()
        budgetRepo.add(
            Budget(
                id = "budget_${categoryId}_${cal.get(Calendar.MONTH) + 1}_${cal.get(Calendar.YEAR)}",
                month = cal.get(Calendar.MONTH) + 1,
                year = cal.get(Calendar.YEAR),
                categoryId = categoryId,
                limitAmount = limit,
            )
        )
    }
}
