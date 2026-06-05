package com.fini.domain.model

import java.util.UUID

enum class ChatRole { USER, BOT }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionResult: ChatActionResult? = null,
)

sealed class ChatActionResult {
    data class SpendingQuery(
        val breakdown: Map<String, Double>,
        val total: Double,
        val categoryFilter: String?,
    ) : ChatActionResult()

    data class BalanceQuery(
        val income: Double,
        val expenses: Double,
        val net: Double,
    ) : ChatActionResult()

    data class BudgetQuery(val statuses: List<BudgetStatus>) : ChatActionResult()

    data class TransactionCreated(val transaction: Transaction) : ChatActionResult()

    data class TransactionDeleted(val merchant: String, val amount: Double) : ChatActionResult()

    data class TransactionUpdated(
        val beforeMerchant: String,
        val beforeAmount: Double,
        val afterMerchant: String,
        val afterAmount: Double,
        val afterCategory: String,
    ) : ChatActionResult()

    data class BudgetSet(val category: String, val limit: Double) : ChatActionResult()

    data class LendCreated(
        val person: String,
        val amount: Double,
        val dueDate: Long?,
    ) : ChatActionResult()

    data class MathResult(
        val expression: String,
        val result: Double,
        val formatted: String,
    ) : ChatActionResult()

    data class ToolCall(
        val toolName: String,
        val args: String,
    ) : ChatActionResult()

    data class ToolResult(
        val toolName: String,
        val result: String,
    ) : ChatActionResult()

    data class BatchEditProposal(
        val matchCount: Int,
        val targetIds: List<String>,
        val newCategory: String,
        val newMerchant: String?,
        val summary: String,
    ) : ChatActionResult()
}

// ── Structured form request (transient UI state — not persisted) ──────────────

sealed class FormField(open val key: String, open val label: String) {
    data class TextInput(
        override val key: String,
        override val label: String,
        val hint: String = "",
        val prefill: String = "",
    ) : FormField(key, label)

    data class AmountInput(
        override val key: String,
        override val label: String,
        val prefill: String = "",
    ) : FormField(key, label)

    data class Picker(
        override val key: String,
        override val label: String,
        val options: List<String>,
        val prefill: String = "",
    ) : FormField(key, label)
}

sealed class ChatFormRequest {
    data class AddTransaction(
        val fields: List<FormField>,
        val prefilled: Map<String, String> = emptyMap(),
    ) : ChatFormRequest()

    data class AddLend(
        val fields: List<FormField>,
        val prefilled: Map<String, String> = emptyMap(),
    ) : ChatFormRequest()

    data class ModifyTransaction(
        val targetId: String,
        val fields: List<FormField>,
        val prefilled: Map<String, String> = emptyMap(),
    ) : ChatFormRequest()
}
