package com.fini.data.chatbot

import com.fini.domain.model.TransactionType
import java.util.Calendar

enum class IntentType {
    QUERY_SPENDING, QUERY_BALANCE, QUERY_SUBSCRIPTIONS, QUERY_BUDGET,
    ADD_TRANSACTION, DELETE_TRANSACTION, MODIFY_TRANSACTION, SET_BUDGET,
    ADD_LEND,
    CALCULATE,
    CONFIRM_YES, CONFIRM_NO,
    UNKNOWN,
}

data class ParsedIntent(
    val type: IntentType,
    val amount: Double? = null,
    val merchant: String? = null,
    val category: String? = null,
    val rawText: String,
    // ADD_TRANSACTION only: whether this is money out (DEBIT) or in (CREDIT).
    val txnType: TransactionType? = null,
    // ADD_LEND only: who owes the money back, and an optional due/reminder time.
    val person: String? = null,
    val dueDate: Long? = null,
    // CALCULATE only: the extracted math expression string.
    val mathExpr: String? = null,
)

object FinancialIntentParser {
    // Currency-prefixed amount: ₹500, Rs.200, INR 1,500.50
    private val AMOUNT_CURRENCY_RE = Regex(
        """(?:₹|rs\.?|inr)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE,
    )
    // Suffix-currency amount: "200rs", "200 rs", "1,500 rupees", "200/-"
    private val AMOUNT_SUFFIX_RE = Regex(
        """([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(?:rs\.?|inr|rupees|/-)""",
        RegexOption.IGNORE_CASE,
    )
    // Bare number: "500", "1500", "1,500" — at word boundary
    private val AMOUNT_BARE_RE = Regex(
        """\b([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]{2,}(?:\.[0-9]{1,2})?)\b""",
    )
    private val MERCHANT_RE = Regex(
        """(?:at|on|to|for|from)\s+([a-z][a-z0-9\s]{1,24})""",
        RegexOption.IGNORE_CASE,
    )

    // Person name for lend: "<name> took/borrowed/owes", or "lent/gave [..] to <name>".
    private val PERSON_BEFORE_VERB_RE = Regex(
        """(?:my\s+)?([a-z]{2,})\s+(?:took|borrowed|owes|owe|returned|will\s+return|returns)""",
        RegexOption.IGNORE_CASE,
    )
    private val PERSON_AFTER_TO_RE = Regex(
        """(?:lent|gave|loaned|paid|owe)\s+(?:to\s+)?(?:₹|rs\.?|inr)?\s*[0-9,. ]*\s*to\s+([a-z]{2,})""",
        RegexOption.IGNORE_CASE,
    )
    private val PERSON_AFTER_VERB_RE = Regex(
        """(?:lent|gave|loaned)\s+(?:to\s+)?([a-z]{2,})""",
        RegexOption.IGNORE_CASE,
    )
    private val NON_NAMES = setOf(
        "me", "i", "it", "the", "a", "an", "my", "to", "from", "back", "him", "her", "them", "rs", "inr",
    )

    private val CATEGORY_KEYWORDS = mapOf(
        "food" to listOf("food", "grocery", "groceries", "kirana", "vegetables"),
        "dining" to listOf("dining", "restaurant", "zomato", "swiggy", "cafe", "coffee", "eat", "eating"),
        "transport" to listOf("transport", "travel", "uber", "ola", "rapido", "metro", "auto", "cab", "petrol", "fuel", "bus"),
        "rent" to listOf("rent", "house", "apartment", "pg", "hostel"),
        "utilities" to listOf("utilities", "electricity", "bescom", "water", "gas", "wifi", "internet", "broadband", "airtel", "jio"),
        "healthcare" to listOf("healthcare", "medical", "doctor", "hospital", "medicine", "pharma", "health", "pharmacy"),
        "shopping" to listOf("shopping", "amazon", "flipkart", "myntra", "clothes", "apparel", "meesho"),
        "entertainment" to listOf("entertainment", "movie", "netflix", "spotify", "prime", "hotstar", "games", "gaming"),
        "investment" to listOf("investment", "invest", "sip", "mutual fund", "stocks", "zerodha", "groww", "upstox", "nifty"),
        "salary" to listOf("salary", "income", "payroll", "credited"),
        "emi" to listOf("emi", "loan", "instalment", "installment", "lic"),
    )

    private val CREDIT_CUES = listOf("received", "got ", "credited", "refund", "refunded", "salary", "income", "deposited", "cashback", "earned")
    private val DEBIT_CUES = listOf("i spent", "i paid", "spent ", "paid ", "bought", "purchase", "sent ", "withdrew")

    private val YES_WORDS = setOf("yes", "y", "ok", "sure", "confirm", "proceed", "yep", "yeah", "haan", "done", "go", "agree")
    private val NO_WORDS = setOf("no", "n", "cancel", "nope", "stop", "nahi", "na", "don't", "dont", "reject")

    private val MATH_QUESTION_PREFIX_RE = Regex(
        """^\s*(?:calculate|compute|what\s+is|how\s+much\s+is|eval(?:uate)?|solve)[\s:]*""",
        RegexOption.IGNORE_CASE,
    )
    private val PURE_MATH_RE = Regex("""^[\s0-9+\-*/%^().]+$""")

    fun parse(text: String): ParsedIntent {
        val lower = text.lowercase().trim()

        if (lower in YES_WORDS) return ParsedIntent(IntentType.CONFIRM_YES, rawText = text)
        if (lower in NO_WORDS) return ParsedIntent(IntentType.CONFIRM_NO, rawText = text)

        val amount = extractAmount(text)
        val category = extractCategory(lower)
        val merchant = extractMerchant(lower)
        val lend = isLend(lower)
        val creditCue = CREDIT_CUES.any { lower.contains(it) }
        val debitCue = DEBIT_CUES.any { lower.contains(it) }

        // Math: "calculate 500 * 12" or "what is 200 + 50" or a pure arithmetic string
        val mathExpr = extractMathExpression(lower)

        val type = when {
            mathExpr != null -> IntentType.CALCULATE
            matches(lower, "fix", "update", "change", "edit", "correct", "modify") &&
                matches(lower, "transaction", "amount", "merchant", "category", "last") -> IntentType.MODIFY_TRANSACTION
            matches(lower, "set budget", "change budget", "update budget", "budget.*to") && amount != null -> IntentType.SET_BUDGET
            matches(lower, "delete", "remove", "undo transaction", "cancel transaction") -> IntentType.DELETE_TRANSACTION
            // Lend BEFORE generic transaction, so "friend took ₹200 from me" isn't filed as a spend.
            lend && amount != null -> IntentType.ADD_LEND
            (debitCue || creditCue || matches(lower, "add transaction", "add ")) && amount != null -> IntentType.ADD_TRANSACTION
            amount != null && (merchant != null || category != null) && !lend &&
                !matches(lower, "how much", "total", "show") -> IntentType.ADD_TRANSACTION
            matches(lower, "subscription", "recurring", "repeat charge", "monthly charge") -> IntentType.QUERY_SUBSCRIPTIONS
            matches(lower, "budget", "limit for", "budget left", "budget status") && !matches(lower, "set budget", "change budget") -> IntentType.QUERY_BUDGET
            matches(lower, "balance", "net ", "how much do i have", "left this month", "this month total", "total income", "total expense", "how much money") -> IntentType.QUERY_BALANCE
            matches(lower, "how much", "spent on", "spending on", "spend on", "total.*spend", "expense.*on", "money.*on", "show.*spend") -> IntentType.QUERY_SPENDING
            else -> IntentType.UNKNOWN
        }

        val txnType = when (type) {
            IntentType.ADD_TRANSACTION -> if (creditCue && !debitCue) TransactionType.CREDIT else TransactionType.DEBIT
            else -> null
        }
        val person = if (type == IntentType.ADD_LEND) extractPerson(lower) else null
        val dueDate = if (type == IntentType.ADD_LEND) DatePhraseParser.parse(lower) else null

        return ParsedIntent(
            type = type,
            amount = amount,
            merchant = merchant,
            category = category,
            rawText = text,
            txnType = txnType,
            person = person,
            dueDate = dueDate,
            mathExpr = mathExpr,
        )
    }

    private fun extractMathExpression(lower: String): String? {
        // Strip question prefix and check if remainder is arithmetic
        val stripped = MATH_QUESTION_PREFIX_RE.replace(lower, "").trim()
        if (MATH_QUESTION_PREFIX_RE.containsMatchIn(lower) && stripped.isNotBlank()) return stripped
        // Or if the whole thing is a pure arithmetic expression (no rupee signs)
        if (PURE_MATH_RE.matches(lower) && lower.any { it.isDigit() } &&
            lower.any { it == '+' || it == '-' || it == '*' || it == '/' || it == '^' }
        ) return lower
        return null
    }

    // "my friend took ₹200 from me", "X owes me", "I lent 500 to Y", "will pay back", "returns it"
    private fun isLend(lower: String): Boolean {
        if (matches(lower, "owes me", "owe me")) return true
        if (matches(lower, "lent", "loaned")) return true
        if (matches(lower, "from me") && matches(lower, "took", "borrowed", "loan", "had")) return true
        if (matches(lower, "will return", "returns", "return it", "give it back", "gives it back", "pay back", "payback", "pay me back")) return true
        if (matches(lower, "i gave", "gave ") && matches(lower, " to ")) return true
        return false
    }

    private fun extractPerson(lower: String): String {
        listOf(PERSON_BEFORE_VERB_RE, PERSON_AFTER_TO_RE, PERSON_AFTER_VERB_RE).forEach { re ->
            re.find(lower)?.groupValues?.getOrNull(1)?.trim()?.let { name ->
                if (name.isNotBlank() && name !in NON_NAMES && !name.all { it.isDigit() }) {
                    return name.replaceFirstChar { it.uppercase() }
                }
            }
        }
        return "Friend"
    }

    private fun extractAmount(text: String): Double? {
        AMOUNT_CURRENCY_RE.find(text)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()
            ?.let { return it }
        AMOUNT_SUFFIX_RE.find(text)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()
            ?.let { return it }
        AMOUNT_BARE_RE.find(text)?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toDoubleOrNull()
            ?.let { if (it > 0) return it }
        return null
    }

    private fun extractCategory(lower: String): String? {
        for ((cat, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { lower.contains(it) }) return cat
        }
        return null
    }

    private fun extractMerchant(lower: String): String? =
        MERCHANT_RE.find(lower)?.groupValues?.getOrNull(1)?.trim()
            ?.replaceFirstChar { it.uppercase() }
            ?.takeIf { it.length > 1 }

    private fun matches(text: String, vararg patterns: String): Boolean =
        patterns.any { text.contains(it) }
}

/**
 * Lightweight natural-language date parser for chatbot reminders.
 * Handles "today", "tomorrow", "day after tomorrow", "in N days/weeks", "next week",
 * weekday names, and a time-of-day ("9pm", "9 pm", "9:30pm", "21:00", "at 9").
 * Returns epoch millis, or null if no date phrase is found. If a date is present but
 * no time, defaults to 9:00 PM (a sensible reminder time).
 */
object DatePhraseParser {
    private val IN_N_RE = Regex("""in\s+(\d{1,3})\s+(day|days|week|weeks)""", RegexOption.IGNORE_CASE)
    private val TIME_RE = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)""", RegexOption.IGNORE_CASE)
    private val TIME_24_RE = Regex("""\b(\d{1,2}):(\d{2})\b""")
    private val WEEKDAYS = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")

    fun parse(text: String): Long? {
        val lower = text.lowercase()
        val cal = Calendar.getInstance()
        var matched = false

        when {
            lower.contains("day after tomorrow") -> { cal.add(Calendar.DAY_OF_YEAR, 2); matched = true }
            lower.contains("tomorrow") -> { cal.add(Calendar.DAY_OF_YEAR, 1); matched = true }
            lower.contains("today") || lower.contains("tonight") -> { matched = true }
            lower.contains("next week") -> { cal.add(Calendar.DAY_OF_YEAR, 7); matched = true }
            else -> {
                IN_N_RE.find(lower)?.let { m ->
                    val n = m.groupValues[1].toIntOrNull() ?: 0
                    val unit = m.groupValues[2].lowercase()
                    cal.add(Calendar.DAY_OF_YEAR, if (unit.startsWith("week")) n * 7 else n)
                    matched = true
                }
                if (!matched) {
                    val wd = WEEKDAYS.indexOfFirst { lower.contains(it) }
                    if (wd >= 0) {
                        val target = wd + 1 // Calendar.SUNDAY == 1
                        var delta = (target - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                        if (delta == 0) delta = 7 // "monday" means the next monday
                        cal.add(Calendar.DAY_OF_YEAR, delta)
                        matched = true
                    }
                }
            }
        }

        // Time of day
        var hour = 21
        var minute = 0
        var hasTime = false
        TIME_RE.find(lower)?.let { m ->
            hour = (m.groupValues[1].toIntOrNull() ?: 21).coerceIn(0, 12)
            minute = m.groupValues[2].toIntOrNull() ?: 0
            val ampm = m.groupValues[3].lowercase()
            if (ampm == "pm" && hour < 12) hour += 12
            if (ampm == "am" && hour == 12) hour = 0
            hasTime = true
        } ?: TIME_24_RE.find(lower)?.let { m ->
            hour = (m.groupValues[1].toIntOrNull() ?: 21).coerceIn(0, 23)
            minute = (m.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
            hasTime = true
        }

        if (!matched && !hasTime) return null

        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        // If only a time was given and it's already past for today, roll to tomorrow.
        if (!matched && hasTime && cal.timeInMillis < System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
