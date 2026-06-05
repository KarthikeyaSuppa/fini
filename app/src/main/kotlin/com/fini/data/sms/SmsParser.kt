package com.fini.data.sms

import com.fini.domain.model.TransactionType

data class ParsedSms(
    val amount: Double,
    val type: TransactionType,
    val merchant: String?,
    val balance: Double?,
    val rawBody: String,
    val confidence: Float,
)

object SmsParser {

    private val AMOUNT_RE = Regex(
        """(?:INR|Rs\.?|₹)\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val DEBIT_RE = Regex(
        """(?:debited?|sent|paid|withdrawn|deducted|spent)""",
        RegexOption.IGNORE_CASE
    )
    private val CREDIT_RE = Regex(
        """(?:credited?|received|deposited|refund(?:ed)?|reversed?|cashback)""",
        RegexOption.IGNORE_CASE
    )
    private val MERCHANT_RE = Regex(
        """(?:to|at|from|by)\s+([A-Z@][A-Z0-9\s\-\.@]{2,29})""",
    )
    private val BALANCE_RE = Regex(
        """(?:Avl|Available|Bal(?:ance)?)[\s:]+(?:INR|Rs\.?|₹)\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val OTP_RE = Regex("""(?:OTP|One.?Time.?Password|passcode)""", RegexOption.IGNORE_CASE)

    fun parse(body: String): ParsedSms? {
        if (OTP_RE.containsMatchIn(body)) return null

        val amountMatch = AMOUNT_RE.find(body) ?: return null
        val amount = amountMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0) return null

        val isDebit = DEBIT_RE.containsMatchIn(body)
        val isCredit = CREDIT_RE.containsMatchIn(body)
        if (!isDebit && !isCredit) return null

        val type = if (isCredit && !isDebit) TransactionType.CREDIT else TransactionType.DEBIT

        val merchant = MERCHANT_RE.find(body)?.groupValues?.get(1)
            ?.trim()
            ?.take(40)
            ?.uppercase()

        val balance = BALANCE_RE.find(body)?.groupValues?.get(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()

        val confidence = when {
            merchant != null && balance != null -> 0.95f
            merchant != null -> 0.85f
            balance != null -> 0.80f
            else -> 0.65f
        }

        return ParsedSms(
            amount = amount,
            type = type,
            merchant = merchant,
            balance = balance,
            rawBody = body,
            confidence = confidence,
        )
    }
}
