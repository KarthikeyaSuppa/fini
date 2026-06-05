package com.fini.presentation.chatbot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.chatbot.ChatBotAgent
import com.fini.data.chatbot.FinancialIntentParser
import com.fini.data.chatbot.IntentType
import com.fini.data.chatbot.ParsedIntent
import com.fini.data.chatbot.tools.ToolRegistry
import com.fini.data.llm.ChatTurn
import com.fini.data.llm.LlamaEngine
import com.fini.data.llm.LlmStatus
import com.fini.data.preferences.AppPreferences
import com.fini.data.util.MathEvaluator
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.ChatActionResult
import com.fini.domain.model.ChatFormRequest
import com.fini.domain.model.ChatMessage
import com.fini.domain.model.ChatRole
import com.fini.domain.model.FormField
import com.fini.domain.model.LendRecord
import com.fini.domain.model.Subscription
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType
import com.fini.domain.model.ChatSession
import com.fini.domain.repository.ChatSessionRepository
import com.fini.domain.repository.LendRepository
import com.fini.domain.repository.TransactionRepository
import com.fini.domain.usecase.DetectSubscriptionsUseCase
import com.fini.domain.usecase.GetAnalyticsUseCase
import com.fini.domain.usecase.GetIncompleteTransactionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// ── Filling state machine for guided incomplete-transaction repair ─────────────

enum class FillingStep { ASK_MERCHANT, ASK_DESCRIPTION, CONFIRM }

data class FillingState(
    val transaction: Transaction,
    val step: FillingStep,
    val merchant: String,
    val description: String,
)

@HiltViewModel
class ChatBotViewModel @Inject constructor(
    private val chatBotAgent: ChatBotAgent,
    private val llamaEngine: LlamaEngine,
    private val appPreferences: AppPreferences,
    private val transactionRepo: TransactionRepository,
    private val chatSessionRepo: ChatSessionRepository,
    private val toolRegistry: ToolRegistry,
    lendRepository: LendRepository,
    analyticsUseCase: GetAnalyticsUseCase,
    detectSubscriptionsUseCase: DetectSubscriptionsUseCase,
    getIncompleteTransactionsUseCase: GetIncompleteTransactionsUseCase,
) : ViewModel() {

    val analytics: StateFlow<AnalyticsSummary> = analyticsUseCase
        .observeCurrentMonth()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary.Empty)

    val subscriptions: StateFlow<List<Subscription>> = detectSubscriptionsUseCase
        .observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<Transaction>> = transactionRepo
        .observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incompleteTransactions: StateFlow<List<Transaction>> = getIncompleteTransactionsUseCase
        .observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeLends: StateFlow<List<LendRecord>> = lendRepository
        .observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText

    private val _fillingState = MutableStateFlow<FillingState?>(null)
    val fillingState: StateFlow<FillingState?> = _fillingState

    private val _activeFormRequest = MutableStateFlow<com.fini.domain.model.ChatFormRequest?>(null)
    val activeFormRequest: StateFlow<com.fini.domain.model.ChatFormRequest?> = _activeFormRequest

    val llmStatus: StateFlow<LlmStatus> = llamaEngine.statusFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), llamaEngine.statusFlow.value)

    val pastSessions: StateFlow<List<ChatSession>> = chatSessionRepo
        .observePastSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _viewingSession = MutableStateFlow<Pair<ChatSession, List<ChatMessage>>?>(null)
    val viewingSession: StateFlow<Pair<ChatSession, List<ChatMessage>>?> = _viewingSession

    private val isLlmReady get() = llamaEngine.isReady
    private val isLlmBusy get() = llamaEngine.statusFlow.value.let { it.isInitializing || it.isWarmingUp }

    private var pendingIntent: ParsedIntent? = null
    private var currentSessionId: String = UUID.randomUUID().toString()

    init {
        val history = appPreferences.loadChatHistory()
        _messages.value = if (history.isNotEmpty()) history else listOf(welcome())

        // Create Room session for this app open
        viewModelScope.launch {
            chatSessionRepo.createSession(
                ChatSession(id = currentSessionId, startedAt = System.currentTimeMillis()),
            )
            llamaEngine.initialize()
            if (llamaEngine.isReady && !llamaEngine.statusFlow.value.warmupPassed) {
                llamaEngine.runWarmupTest()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        val msgs = _messages.value
        val userMsgs = msgs.filter { it.role == ChatRole.USER }
        if (userMsgs.isEmpty()) return  // don't persist empty sessions
        val title = userMsgs.firstOrNull()?.text?.take(50) ?: ""
        viewModelScope.launch {
            chatSessionRepo.endSession(currentSessionId, msgs.size, title)
        }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val userMsg = ChatMessage(role = ChatRole.USER, text = trimmed)
        addMessage(userMsg)
        _isThinking.value = true
        viewModelScope.launch {
            chatSessionRepo.saveMessage(userMsg, currentSessionId)
            try {
                if (_fillingState.value != null) handleFillingMessage(trimmed)
                else processMessage(trimmed)
            } finally { _isThinking.value = false }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            // End current session (discard if no user messages)
            chatSessionRepo.deleteSession(currentSessionId)
            // Start fresh session
            currentSessionId = UUID.randomUUID().toString()
            chatSessionRepo.createSession(
                ChatSession(id = currentSessionId, startedAt = System.currentTimeMillis()),
            )
        }
        _messages.value = listOf(welcome())
        appPreferences.clearChatHistory()
    }

    fun viewPastSession(session: ChatSession) {
        viewModelScope.launch {
            val msgs = chatSessionRepo.getMessages(session.id)
            _viewingSession.value = session to msgs
        }
    }

    fun closeSessionViewer() { _viewingSession.value = null }

    fun deletePastSession(sessionId: String) {
        viewModelScope.launch { chatSessionRepo.deleteSession(sessionId) }
    }

    fun deleteAllPastSessions() {
        viewModelScope.launch { chatSessionRepo.deleteAllPast() }
    }

    // ── Incomplete transaction fill-in flow ────────────────────────────────────

    fun startFilling(transaction: Transaction) {
        val needsMerchant = transaction.merchant.equals("Unknown", ignoreCase = true)
        val needsDesc = transaction.source == TransactionSource.SMS && transaction.description.isBlank()
        val initialStep = when {
            needsMerchant -> FillingStep.ASK_MERCHANT
            needsDesc     -> FillingStep.ASK_DESCRIPTION
            else          -> FillingStep.CONFIRM
        }
        val state = FillingState(
            transaction = transaction,
            step = initialStep,
            merchant = transaction.merchant,
            description = transaction.description,
        )
        _fillingState.value = state
        val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(transaction.date))
        val msg = when (initialStep) {
            FillingStep.ASK_MERCHANT ->
                "Let's complete this transaction:\n${fmt(transaction.amount)} on $dateStr\n\nWhat was the merchant name?"
            FillingStep.ASK_DESCRIPTION ->
                "Add a note for ${fmt(transaction.amount)} at ${transaction.merchant} on $dateStr?\n(or say 'skip' to leave blank)"
            FillingStep.CONFIRM -> buildConfirmMsg(state)
        }
        addBotMessage(msg)
    }

    fun cancelFilling() {
        _fillingState.value = null
        addBotMessage("Cancelled. No changes made.")
    }

    fun dismissForm() { _activeFormRequest.value = null }

    fun confirmBatchEdit(targetIds: List<String>, newCategory: String, newMerchant: String?) {
        _isThinking.value = true
        viewModelScope.launch {
            try {
                val txns = allTransactions.value.filter { it.id in targetIds }
                txns.forEach { txn ->
                    val updated = txn.copy(
                        category = newCategory,
                        merchant = newMerchant ?: txn.merchant,
                        isVerified = true
                    )
                    transactionRepo.update(updated)
                }
                addBotMessage("✓ Successfully updated ${txns.size} transactions.")
            } catch (e: Exception) {
                addBotMessage("Error performing batch update: ${e.message}")
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun submitForm(values: Map<String, String>) {
        val form = _activeFormRequest.value ?: return
        _activeFormRequest.value = null
        _isThinking.value = true
        viewModelScope.launch {
            try {
                when (form) {
                    is ChatFormRequest.AddTransaction -> {
                        val amount = values["amount"]?.replace(",", "")?.toDoubleOrNull()
                        if (amount == null || amount <= 0) {
                            addBotMessage("Invalid amount — please try again.")
                            return@launch
                        }
                        val merchant = values["merchant"]?.trim()?.ifBlank { null }
                        val category = values["category"]?.ifBlank { null }
                        val type = if (values["type"]?.contains("Income") == true)
                            TransactionType.CREDIT else TransactionType.DEBIT
                        val result = chatBotAgent.addTransaction(amount, merchant, category, System.currentTimeMillis(), type)
                        addBotMessage("Transaction added!", result)
                    }
                    is ChatFormRequest.AddLend -> {
                        val person = values["person"]?.trim()?.ifBlank { "Friend" } ?: "Friend"
                        val amount = values["amount"]?.replace(",", "")?.toDoubleOrNull()
                        if (amount == null || amount <= 0) {
                            addBotMessage("Invalid amount — please try again.")
                            return@launch
                        }
                        val note = values["note"]?.trim() ?: ""
                        val result = chatBotAgent.addLend(person, amount, null, note)
                        addBotMessage(
                            "Lend recorded! ₹${amount.toLong()} to $person. View it in Analytics → Lend.", result
                        )
                    }
                    is ChatFormRequest.ModifyTransaction -> {
                        val txn = allTransactions.value.find { it.id == form.targetId }
                        if (txn == null) { addBotMessage("Transaction no longer found."); return@launch }
                        val newMerchant = values["merchant"]?.trim()?.ifBlank { null }
                        val newAmount = values["amount"]?.replace(",", "")?.toDoubleOrNull()
                        val newCategory = values["category"]?.trim()?.ifBlank { null }
                        val result = chatBotAgent.modifyTransaction(
                            listOf(txn), txn.merchant, txn.amount, newMerchant, newAmount, newCategory
                        )
                        if (result != null) addBotMessage("Transaction updated!", result)
                        else addBotMessage("Couldn't update the transaction.")
                    }
                }
            } finally { _isThinking.value = false }
        }
    }

    fun refreshLlm() {
        viewModelScope.launch {
            llamaEngine.release()
            llamaEngine.resetInit()
            llamaEngine.initialize()
            if (llamaEngine.isReady && !llamaEngine.statusFlow.value.warmupPassed) {
                llamaEngine.runWarmupTest()
            }
        }
    }

    private suspend fun handleFillingMessage(text: String) {
        val state = _fillingState.value ?: return
        when (state.step) {
            FillingStep.ASK_MERCHANT -> {
                val newMerchant = text.trim().replaceFirstChar { it.uppercase() }
                val needsDesc = state.transaction.source == TransactionSource.SMS && state.transaction.description.isBlank()
                if (needsDesc) {
                    val next = state.copy(merchant = newMerchant, step = FillingStep.ASK_DESCRIPTION)
                    _fillingState.value = next
                    addBotMessage("Got it — $newMerchant. Add a short note? (or say 'skip')")
                } else {
                    val next = state.copy(merchant = newMerchant, step = FillingStep.CONFIRM)
                    _fillingState.value = next
                    addBotMessage(buildConfirmMsg(next))
                }
            }
            FillingStep.ASK_DESCRIPTION -> {
                val newDesc = if (text.trim().equals("skip", ignoreCase = true)) "" else text.trim()
                val next = state.copy(description = newDesc, step = FillingStep.CONFIRM)
                _fillingState.value = next
                addBotMessage(buildConfirmMsg(next))
            }
            FillingStep.CONFIRM -> {
                val intent = FinancialIntentParser.parse(text)
                when (intent.type) {
                    IntentType.CONFIRM_YES -> {
                        val updated = state.transaction.copy(
                            merchant = state.merchant,
                            description = state.description,
                            isVerified = true,
                        )
                        transactionRepo.update(updated)
                        _fillingState.value = null
                        addBotMessage("Done! ${state.merchant} transaction is now complete.")
                    }
                    IntentType.CONFIRM_NO -> {
                        _fillingState.value = null
                        addBotMessage("Cancelled. No changes made.")
                    }
                    else -> addBotMessage("Reply 'yes' to save or 'no' to cancel.")
                }
            }
        }
    }

    private fun buildConfirmMsg(state: FillingState): String = buildString {
        val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(state.transaction.date))
        append("Save changes for ${fmt(state.transaction.amount)} on $dateStr?\n")
        append("• Merchant: ${state.merchant}\n")
        if (state.description.isNotBlank()) append("• Note: ${state.description}\n")
        append("\nReply 'yes' to save or 'no' to cancel.")
    }

    // ── Message routing ────────────────────────────────────────────────────────

    private suspend fun processMessage(text: String) {
        val intent   = FinancialIntentParser.parse(text)
        val analytics = analytics.value
        val subs      = subscriptions.value
        val txns      = allTransactions.value

        when (intent.type) {
            IntentType.CONFIRM_YES -> {
                val pending = pendingIntent.also { pendingIntent = null }
                if (pending != null) executeAction(pending, txns)
                else addBotMessage("No pending action to confirm.")
            }

            IntentType.CONFIRM_NO -> {
                pendingIntent = null
                addBotMessage("Cancelled.")
            }

            IntentType.QUERY_SPENDING -> {
                val result   = chatBotAgent.querySpending(intent.category, analytics)
                addBotMessage(buildSpendingResponse(intent.category, result), result)
            }

            IntentType.QUERY_BALANCE -> {
                val result = ChatActionResult.BalanceQuery(
                    analytics.totalIncome, analytics.totalExpenses, analytics.netBalance)
                addBotMessage(buildBalanceResponse(analytics), result)
            }

            IntentType.QUERY_SUBSCRIPTIONS -> {
                if (subs.isEmpty()) {
                    addBotMessage("No recurring subscriptions detected yet. They appear after 2+ monthly payments to the same merchant.")
                } else {
                    addBotMessage(
                        "Found ${subs.size} subscription${if (subs.size > 1) "s" else ""}:\n" +
                        subs.joinToString("\n") { "• ${it.merchant}: ${fmt(it.amount)}/month" }
                    )
                }
            }

            IntentType.QUERY_BUDGET -> {
                val result = ChatActionResult.BudgetQuery(analytics.budgetStatuses)
                addBotMessage(buildBudgetResponse(analytics), result)
            }

            IntentType.CALCULATE -> {
                val expr = intent.mathExpr ?: intent.rawText
                try {
                    val result = chatBotAgent.calculate(expr)
                    addBotMessage("${result.expression} = **${result.formatted}**", result)
                } catch (e: Exception) {
                    addBotMessage("I couldn't evaluate that expression. Try something like: calculate 500 * 12")
                }
            }

            IntentType.MODIFY_TRANSACTION -> {
                // Show a modify form pre-filled with the best matching transaction
                val matched = txns
                    .filter { intent.merchant == null || it.merchant.contains(intent.merchant, ignoreCase = true) }
                    .filter { intent.amount == null || kotlin.math.abs(it.amount - intent.amount) < 1.0 }
                    .maxByOrNull { it.date }
                    ?: txns.maxByOrNull { it.date }

                if (matched == null) {
                    addBotMessage("No transactions found to modify.")
                } else {
                    val categories = listOf("food", "dining", "transport", "rent", "utilities",
                        "healthcare", "shopping", "entertainment", "investment", "salary", "emi", "other")
                    _activeFormRequest.value = ChatFormRequest.ModifyTransaction(
                        targetId = matched.id,
                        fields = listOf(
                            FormField.TextInput("merchant", "Merchant", prefill = matched.merchant),
                            FormField.AmountInput("amount", "Amount", prefill = matched.amount.toString()),
                            FormField.Picker("category", "Category", categories, prefill = matched.category),
                        ),
                        prefilled = mapOf("merchant" to matched.merchant, "amount" to matched.amount.toString()),
                    )
                    addBotMessage("Edit the transaction (${matched.merchant}, ${fmt(matched.amount)}):")
                }
            }

            IntentType.ADD_TRANSACTION -> {
                if (intent.amount == null || intent.amount <= 0) {
                    // Show structured form
                    val categories = listOf("food", "dining", "transport", "rent", "utilities",
                        "healthcare", "shopping", "entertainment", "investment", "salary", "emi", "other")
                    _activeFormRequest.value = ChatFormRequest.AddTransaction(
                        fields = listOf(
                            FormField.AmountInput("amount", "Amount (₹)"),
                            FormField.TextInput("merchant", "Merchant / Paid to", hint = "e.g. Zomato"),
                            FormField.Picker("category", "Category", categories),
                            FormField.Picker("type", "Type", listOf("Expense (Debit)", "Income (Credit)")),
                        ),
                    )
                    addBotMessage("Fill in the transaction details:")
                } else {
                    val merchant = intent.merchant?.replaceFirstChar { it.uppercase() } ?: "Unknown"
                    val cat      = intent.category ?: "other"
                    val dir      = if (intent.txnType == TransactionType.CREDIT) "Income (+)" else "Expense (−)"
                    pendingIntent = intent
                    addBotMessage(
                        "Add transaction:\n• ${fmt(intent.amount)} at $merchant\n• $dir · Category: ${cat.replaceFirstChar { it.uppercase() }}\n\nReply 'yes' to confirm or 'no' to cancel."
                    )
                }
            }

            IntentType.ADD_LEND -> {
                val person = intent.person ?: "someone"
                if (intent.amount == null || intent.amount <= 0) {
                    _activeFormRequest.value = ChatFormRequest.AddLend(
                        fields = listOf(
                            FormField.TextInput("person", "Person's name", prefill = if (person != "someone") person else ""),
                            FormField.AmountInput("amount", "Amount (₹)"),
                            FormField.TextInput("note", "Note (optional)", hint = "What's it for?"),
                        ),
                    )
                    addBotMessage("Fill in the lend details:")
                } else {
                    pendingIntent = intent
                    val due = intent.dueDate?.let { "\n• Due: ${fmtDateTime(it)}" } ?: ""
                    addBotMessage(
                        "Record a lend (money owed back to you):\n• ${fmt(intent.amount)} — $person$due\n\nReply 'yes' to confirm or 'no' to cancel."
                    )
                }
            }

            IntentType.DELETE_TRANSACTION -> {
                val target = txns
                    .filter { intent.merchant == null || it.merchant.contains(intent.merchant, ignoreCase = true) }
                    .filter { intent.amount == null || kotlin.math.abs(it.amount - intent.amount) < 1.0 }
                    .maxByOrNull { it.date }

                if (target == null) addBotMessage("Couldn't find a matching transaction.")
                else {
                    pendingIntent = intent
                    addBotMessage("Delete: ${fmt(target.amount)} at ${target.merchant}?\n\nReply 'yes' to confirm.")
                }
            }

            IntentType.SET_BUDGET -> {
                if (intent.amount == null || intent.category == null) {
                    addBotMessage("Try: \"Set budget for food to ₹5000\"")
                } else {
                    pendingIntent = intent
                    addBotMessage(
                        "Set ${intent.category.replaceFirstChar { it.uppercase() }} budget to ${fmt(intent.amount)} for this month?\n\nReply 'yes' to confirm."
                    )
                }
            }

            IntentType.UNKNOWN -> {
                // Try LLM extraction (Unified Mode)
                routeToAgentLlmForIntent(text, analytics)
            }
        }
    }

    // Token-aware sliding window: 1 token ≈ 4 chars; keeps history within safe context budget.
    private fun buildSlidingHistory(allHistory: List<ChatTurn>, currentQuery: String): List<ChatTurn> {
        val available = 520 - (currentQuery.length / 4).coerceAtMost(200) // ~520 history tokens max
        var used = 0
        val window = mutableListOf<ChatTurn>()
        for (turn in allHistory.reversed()) {
            val cost = (turn.text.length / 4).coerceAtLeast(1)
            if (used + cost > available) break
            window.add(0, turn)
            used += cost
        }
        return window
    }

    private suspend fun routeToLlm(text: String, analytics: AnalyticsSummary) {
        val status = llamaEngine.statusFlow.value
        when {
            isLlmReady -> {
                val rawHistory = _messages.value
                    .dropLast(1)
                    .filter { it.text.isNotBlank() }
                    .map { ChatTurn(isUser = it.role == ChatRole.USER, text = it.text) }
                val history = buildSlidingHistory(rawHistory, text)

                val displayText = StringBuilder()
                val jsonBuffer = StringBuilder()
                var isJsonMode = false
                _streamingText.value = ""

                val fullReply = withTimeoutOrNull(15_000L) {
                    llamaEngine.chatStreaming(text, buildSystemPrompt(analytics), history) { token ->
                        when {
                            !isJsonMode && token.trimStart().startsWith("{") -> {
                                isJsonMode = true
                                jsonBuffer.append(token)
                            }
                            isJsonMode -> {
                                jsonBuffer.append(token)
                                if (jsonBuffer.contains("}") || jsonBuffer.length > 1500) {
                                    displayText.append(jsonBuffer)
                                    jsonBuffer.clear()
                                    isJsonMode = false
                                    _streamingText.value = displayText.toString()
                                }
                            }
                            else -> {
                                displayText.append(token)
                                _streamingText.value = displayText.toString()
                            }
                        }
                    }
                }

                _streamingText.value = null

                if (fullReply == null) {
                    addBotMessage("⏱ The model is taking too long — your device may be under load. Try again in a moment.")
                    return
                }
                if (jsonBuffer.isNotEmpty()) displayText.append(jsonBuffer)
                val finalText = if (displayText.isNotEmpty()) displayText.toString().trim() else fullReply
                if (finalText.isNotBlank()) addBotMessage(finalText)
                else addBotMessage(fallbackHelp())
            }
            isLlmBusy -> {
                addBotMessage("AI model is warming up, please wait a moment and try again.")
            }
            status.initFailed -> {
                addBotMessage(
                    "On-device AI couldn't start.\nError: ${status.initError}\n\n" +
                    "Tap the AI icon in the header for details. Try: Settings → AI Model → Delete → re-download."
                )
            }
            status.isDownloaded -> {
                viewModelScope.launch {
                    llamaEngine.initialize()
                    if (llamaEngine.isReady) llamaEngine.runWarmupTest()
                }
                addBotMessage("AI model found, starting up… tap the AI icon to watch progress, then try again.")
            }
            else -> addBotMessage(fallbackHelp())
        }
    }

    // ── Agent Mode LLM intent extraction ─────────────────────────────────────

    private data class AgentExtracted(
        val action: String,
        val amount: Double?,
        val merchant: String?,
        val category: String?,
        val txnType: String?,
        val person: String?,
        val note: String?,
        val toolName: String? = null,
        val toolArgs: JSONObject? = null,
        val humanSummary: String,
    ) {
        fun toPrefillMap(): Map<String, String> = buildMap {
            amount?.let { put("amount", it.toLong().toString()) }
            merchant?.let { if (it.isNotBlank()) put("merchant", it) }
            category?.let { if (it.isNotBlank()) put("category", it) }
            txnType?.let { put("type", if (it == "credit") "Income (Credit)" else "Expense (Debit)") }
            person?.let { if (it.isNotBlank()) put("person", it) }
            note?.let { if (it.isNotBlank()) put("note", it) }
        }
    }

    private suspend fun routeToAgentLlmForIntent(text: String, analytics: AnalyticsSummary) {
        val categories = listOf("food", "dining", "transport", "rent", "utilities",
            "healthcare", "shopping", "entertainment", "investment", "salary", "emi",
            "recharge", "subscriptions", "lent", "other")

        if (!isLlmReady) {
            // Model not ready — show a generic add-transaction form so the user can still proceed
            _activeFormRequest.value = ChatFormRequest.AddTransaction(
                fields = listOf(
                    FormField.AmountInput("amount", "Amount (₹)"),
                    FormField.TextInput("merchant", "Merchant / Paid to", hint = "e.g. Swiggy"),
                    FormField.Picker("category", "Category", categories),
                    FormField.Picker("type", "Type", listOf("Expense (Debit)", "Income (Credit)")),
                ),
            )
            addBotMessage("I'm not fully sure what you meant — fill in the details:")
            return
        }

        val systemPrompt = buildAgentExtractionSystemPrompt(analytics)
        val reply = withTimeoutOrNull(15_000L) {
            llamaEngine.chat(userMessage = text, systemPrompt = systemPrompt, maxTokens = 150)
        }
        if (reply == null) {
            _activeFormRequest.value = ChatFormRequest.AddTransaction(
                fields = listOf(
                    FormField.AmountInput("amount", "Amount (₹)"),
                    FormField.TextInput("merchant", "Merchant / Paid to", hint = "e.g. Swiggy"),
                    FormField.Picker("category", "Category", categories),
                    FormField.Picker("type", "Type", listOf("Expense (Debit)", "Income (Credit)")),
                ),
            )
            addBotMessage("⏱ Model timed out — fill in the details manually:")
            return
        }

        val extracted = parseAgentLlmResponse(reply)

        when (extracted.action) {
            "call_tool" -> {
                val toolName = extracted.toolName ?: return
                val tool = toolRegistry.getTool(toolName)
                if (tool == null) {
                    addBotMessage("I tried to use tool '$toolName' but it was not found.")
                    return
                }
                val args = extracted.toolArgs ?: JSONObject()
                try {
                    val result = tool.execute(args)
                    if (toolName == "batch_edit_proposal") {
                        val proposal = ChatActionResult.BatchEditProposal(
                            matchCount = result.getInt("match_count"),
                            targetIds = (0 until result.getJSONArray("target_ids").length()).map { i -> result.getJSONArray("target_ids").getString(i) },
                            newCategory = result.getString("new_category"),
                            newMerchant = result.optString("new_merchant").takeIf { it.isNotBlank() },
                            summary = result.getString("human_summary")
                        )
                        addBotMessage("${extracted.humanSummary}", proposal)
                    } else {
                        addBotMessage(
                            "${extracted.humanSummary}",
                            ChatActionResult.ToolResult(toolName, result.toString(2))
                        )
                    }
                } catch (e: Exception) {
                    addBotMessage("Error executing tool '$toolName': ${e.message}")
                }
            }
            "add_transaction" -> {
                _activeFormRequest.value = ChatFormRequest.AddTransaction(
                    fields = listOf(
                        FormField.AmountInput("amount", "Amount (₹)", prefill = extracted.amount?.toLong()?.toString() ?: ""),
                        FormField.TextInput("merchant", "Merchant / Paid to", hint = "e.g. Swiggy", prefill = extracted.merchant ?: ""),
                        FormField.Picker("category", "Category", categories, prefill = extracted.category ?: ""),
                        FormField.Picker("type", "Type", listOf("Expense (Debit)", "Income (Credit)"),
                            prefill = if (extracted.txnType == "credit") "Income (Credit)" else "Expense (Debit)"),
                    ),
                    prefilled = extracted.toPrefillMap(),
                )
                addBotMessage("${extracted.humanSummary}\n\nConfirm the details:")
            }
            "add_lend" -> {
                _activeFormRequest.value = ChatFormRequest.AddLend(
                    fields = listOf(
                        FormField.TextInput("person", "Person's name", prefill = extracted.person ?: ""),
                        FormField.AmountInput("amount", "Amount (₹)", prefill = extracted.amount?.toLong()?.toString() ?: ""),
                        FormField.TextInput("note", "Note (optional)", hint = "What's it for?", prefill = extracted.note ?: ""),
                    ),
                    prefilled = extracted.toPrefillMap(),
                )
                addBotMessage("${extracted.humanSummary}\n\nConfirm the lend details:")
            }
            "modify_transaction" -> {
                val matched = allTransactions.value
                    .filter { extracted.merchant == null || it.merchant.contains(extracted.merchant, ignoreCase = true) }
                    .filter { extracted.amount == null || kotlin.math.abs(it.amount - extracted.amount) < 1.0 }
                    .maxByOrNull { it.date }
                    ?: allTransactions.value.maxByOrNull { it.date }

                if (matched == null) {
                    addBotMessage("No transactions found to modify.")
                } else {
                    _activeFormRequest.value = ChatFormRequest.ModifyTransaction(
                        targetId = matched.id,
                        fields = listOf(
                            FormField.TextInput("merchant", "Merchant", prefill = extracted.merchant ?: matched.merchant),
                            FormField.AmountInput("amount", "Amount", prefill = (extracted.amount ?: matched.amount).toString()),
                            FormField.Picker("category", "Category", categories, prefill = extracted.category ?: matched.category),
                        ),
                        prefilled = extracted.toPrefillMap(),
                    )
                    addBotMessage("${extracted.humanSummary}\n\nEdit the transaction:")
                }
            }
            "delete_transaction" -> {
                val target = allTransactions.value
                    .filter { extracted.merchant == null || it.merchant.contains(extracted.merchant, ignoreCase = true) }
                    .filter { extracted.amount == null || kotlin.math.abs(it.amount - extracted.amount) < 1.0 }
                    .maxByOrNull { it.date }
                if (target == null) {
                    addBotMessage("${extracted.humanSummary}\n\nCouldn't find a matching transaction.")
                } else {
                    pendingIntent = ParsedIntent(
                        type = IntentType.DELETE_TRANSACTION,
                        amount = target.amount,
                        merchant = target.merchant,
                        rawText = text,
                    )
                    addBotMessage("${extracted.humanSummary}\n\nDelete: ${fmt(target.amount)} at ${target.merchant}?\n\nReply 'yes' to confirm.")
                }
            }
            "query" -> {
                // It's a question — route to regular LLM Q&A
                routeToLlm(text, analytics)
            }
            "reply" -> {
                // LLM already formed a reply
                addBotMessage(extracted.humanSummary)
            }
            else -> {
                // LLM was uncertain — show LLM's response if it makes sense, otherwise help text
                val cleanReply = reply.trim()
                val isJson = cleanReply.trimStart().startsWith("{")
                addBotMessage(if (!isJson && cleanReply.length > 10) cleanReply else fallbackHelp())
            }
        }
    }

    private fun buildAgentExtractionSystemPrompt(analytics: AnalyticsSummary): String {
        val toolsDesc = toolRegistry.getToolsDescription()
        return """
You are a financial intent extractor and assistant for the Fini app.
The user has Agent Mode ON. You can perform actions OR call tools to get more data.
Extract a JSON object describing what to do.

Available Tools:
$toolsDesc

JSON schema:
{
  "action": "add_transaction" | "add_lend" | "modify_transaction" | "delete_transaction" | "call_tool" | "reply" | "query" | "unknown",
  "toolName": "<name of tool to call if action is call_tool>",
  "toolArgs": <JSON object for tool arguments>,
  "amount": <number or null>,
  "merchant": "<string or null>",
  "category": "<category name or null>",
  "txnType": "debit" | "credit" | null,
  "person": "<name or null>",
  "note": "<short description or null>",
  "humanSummary": "<one short sentence of what you understood or the direct reply if action is reply>"
}

User's context: income ₹${analytics.totalIncome.toLong()}, expenses ₹${analytics.totalExpenses.toLong()}, net ₹${analytics.netBalance.toLong()}

Rules:
- If you need to search for specific transactions, call 'search_transactions'.
- If you need trend analysis, call 'deep_analytics'.
- If the user wants to categorize many transactions, call 'batch_edit_proposal'.
- For simple questions like "What is my income?" or casual talk, use 'reply' and put your answer in 'humanSummary'.
- For complex questions that need a full chat response with history, use 'query'.
- For basic adding/deleting, use the standard actions.
- Respond with ONLY the JSON.
""".trimIndent()
    }

    private fun parseAgentLlmResponse(reply: String): AgentExtracted {
        return try {
            val cleaned = reply.trim()
                .removePrefix("```json").removePrefix("```")
                .removeSuffix("```").trim()
            val json = JSONObject(cleaned)
            AgentExtracted(
                action = json.optString("action", "unknown"),
                amount = json.optDouble("amount").takeIf { !it.isNaN() },
                merchant = json.optString("merchant").ifBlank { null },
                category = json.optString("category").ifBlank { null },
                txnType = json.optString("txnType").ifBlank { null },
                person = json.optString("person").ifBlank { null },
                note = json.optString("note").ifBlank { null },
                toolName = json.optString("toolName").ifBlank { null },
                toolArgs = json.optJSONObject("toolArgs"),
                humanSummary = json.optString("humanSummary", "Got it."),
            )
        } catch (e: Exception) {
            AgentExtracted("unknown", null, null, null, null, null, null, null, null, "I need a bit more detail.")
        }
    }

    // ── LLM system prompt ──────────────────────────────────────────────────────

    private fun buildSystemPrompt(analytics: AnalyticsSummary): String {
        val hour    = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeStr = when { hour < 12 -> "morning"; hour < 17 -> "afternoon"; else -> "evening" }
        val budgetLine = analytics.budgetStatuses.let { bs ->
            if (bs.isEmpty()) "No budgets configured"
            else "${bs.count { it.budget.isOverBudget }} of ${bs.size} category budgets over limit"
        }
        val lends = activeLends.value
        val lendLine = if (lends.isEmpty()) "None"
        else "${lends.size} active, ₹${lends.sumOf { it.amount }.toLong()} owed back to you"
        val subsCount = subscriptions.value.size
        val reviewCount = incompleteTransactions.value.size
        return """
You are Fini, a personal finance assistant running privately on the user's Android phone.
All data stays on-device. Good $timeStr!

User's finances this month:
• Income: ₹${analytics.totalIncome.toLong()}
• Expenses: ₹${analytics.totalExpenses.toLong()}
• Net balance: ₹${analytics.netBalance.toLong()}
• Savings rate: ${"%.1f".format(analytics.savingsRate)}%
• $budgetLine
• Lends (money owed to you): $lendLine
• Subscriptions detected: $subsCount
• Transactions needing review: $reviewCount

Be warm, direct, and concise. For casual chat keep it to 1-2 sentences.
For financial questions give clear, specific answers using the numbers above.
Vary your tone — don't start every reply the same way.

You CAN perform actions for the user (add/edit/delete transactions, record lends, set budgets).
If the user wants to record something, you can help them.
""".trimIndent()
    }

    // ── Agent actions ──────────────────────────────────────────────────────────

    private suspend fun executeAction(intent: ParsedIntent, txns: List<Transaction>) {
        when (intent.type) {
            IntentType.ADD_TRANSACTION -> {
                val result = chatBotAgent.addTransaction(
                    amount   = intent.amount ?: 0.0,
                    merchant = intent.merchant?.replaceFirstChar { it.uppercase() },
                    category = intent.category,
                    date     = System.currentTimeMillis(),
                    type     = intent.txnType ?: TransactionType.DEBIT,
                )
                val sign = if (result.transaction.type == TransactionType.CREDIT) "+" else "−"
                addBotMessage(
                    "✓ Transaction added!\n$sign${fmt(result.transaction.amount)} at ${result.transaction.merchant}",
                    result
                )
            }

            IntentType.ADD_LEND -> {
                val result = chatBotAgent.addLend(
                    person  = intent.person ?: "Friend",
                    amount  = intent.amount ?: 0.0,
                    dueDate = intent.dueDate,
                    note    = intent.rawText,
                )
                val due = result.dueDate?.let { ", due ${fmtDateTime(it)}" } ?: ""
                addBotMessage(
                    "✓ Lend recorded: ${fmt(result.amount)} — ${result.person}$due.\nTrack & settle it in Analytics → Lend.",
                    result
                )
            }
            IntentType.DELETE_TRANSACTION -> {
                val result = chatBotAgent.deleteLastTransaction(intent.merchant, intent.amount, txns)
                if (result != null) addBotMessage("✓ Deleted: ${fmt(result.amount)} at ${result.merchant}", result)
                else addBotMessage("Couldn't find a matching transaction to delete.")
            }
            IntentType.SET_BUDGET -> {
                chatBotAgent.setBudget(intent.category ?: "other", intent.amount ?: 0.0)
                val result = ChatActionResult.BudgetSet(
                    category = intent.category ?: "other",
                    limit    = intent.amount ?: 0.0,
                )
                addBotMessage(
                    "✓ Budget set: ${intent.category?.replaceFirstChar { it.uppercase() }} → ${fmt(intent.amount ?: 0.0)}",
                    result
                )
            }
            else -> addBotMessage("Done.")
        }
    }

    // ── Response builders ──────────────────────────────────────────────────────

    private fun buildSpendingResponse(category: String?, result: ChatActionResult.SpendingQuery): String {
        return if (category != null) {
            val amount = result.breakdown[category] ?: 0.0
            if (amount == 0.0) "No $category spending recorded this month."
            else "You spent ${fmt(amount)} on ${category.replaceFirstChar { it.uppercase() }} this month."
        } else {
            if (result.breakdown.isEmpty()) "No expenses recorded this month."
            else "Top spending this month:\n" +
                result.breakdown.entries.sortedByDescending { it.value }.take(5)
                    .joinToString("\n") { (cat, amt) ->
                        "• ${cat.replaceFirstChar { it.uppercase() }}: ${fmt(amt)}"
                    } + "\n\nTotal: ${fmt(result.total)}"
        }
    }

    private fun buildBalanceResponse(analytics: AnalyticsSummary): String {
        val sign = if (analytics.netBalance >= 0) "+" else ""
        return "This month:\n" +
            "• Income: ${fmt(analytics.totalIncome)}\n" +
            "• Expenses: ${fmt(analytics.totalExpenses)}\n" +
            "• Net: $sign${fmt(analytics.netBalance)}\n" +
            "• Savings rate: ${"%.1f".format(analytics.savingsRate)}%"
    }

    private fun buildBudgetResponse(analytics: AnalyticsSummary): String {
        if (analytics.budgetStatuses.isEmpty())
            return "No budgets set. Open the Budget tab to create spending limits."
        return "Budget summary:\n" + analytics.budgetStatuses.joinToString("\n") { status ->
            val pct = (status.budget.percentUsed * 100).toInt()
            val dot = when { pct > 100 -> "🔴"; pct > 80 -> "🟡"; else -> "🟢" }
            "$dot ${status.category.icon} ${status.category.name}: ${fmt(status.budget.spentAmount)} / ${fmt(status.budget.limitAmount)} ($pct%)"
        }
    }

    private fun fallbackHelp() =
        "I can help with:\n" +
        "• \"How much did I spend on food?\"\n" +
        "• \"What's my balance this month?\"\n" +
        "• \"Show my subscriptions\"\n" +
        "• \"What's my budget status?\"\n\n" +
        "With Agent Mode on:\n" +
        "• \"Add ₹200 at Swiggy food\"\n" +
        "• \"I lent ₹500 to Rahul, returns Friday\"\n" +
        "• \"Delete last Zomato transaction\"\n" +
        "• \"Set budget for shopping to ₹3000\"\n\n" +
        "Download the AI model in Settings for natural conversation."

    // ── Helpers ────────────────────────────────────────────────────────────────

    private fun addMessage(msg: ChatMessage) {
        _messages.value = _messages.value + msg
    }

    private fun addBotMessage(text: String, result: ChatActionResult? = null) {
        val msg = ChatMessage(role = ChatRole.BOT, text = text, actionResult = result)
        addMessage(msg)
        viewModelScope.launch {
            appPreferences.saveChatHistory(_messages.value)
            chatSessionRepo.saveMessage(msg, currentSessionId)
        }
    }

    private fun fmt(amount: Double): String =
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(amount)

    private fun fmtDateTime(ms: Long): String =
        SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(ms))

    private fun welcome() = ChatMessage(
        role = ChatRole.BOT,
        text = "Hi! I'm your Fini assistant.\n\nAsk me about your spending, budgets, or subscriptions — or just say hello.\n\nI can also help you add or edit transactions if you describe them naturally.",
    )
}
