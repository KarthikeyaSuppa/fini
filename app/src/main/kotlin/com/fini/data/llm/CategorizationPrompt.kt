package com.fini.data.llm

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CategorizationResult(
    val category: String,
    val merchant: String,
    val type: String,
    val amount: Double,
    val confidence: Double,
)

object CategorizationPrompt {

    private val CATEGORIES = listOf(
        "Food", "Transport", "Rent", "Utilities", "Healthcare", "EMI",
        "Shopping", "Entertainment", "Dining", "Investment", "Transfer", "Salary", "Other"
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun build(smsText: String): String = """
<|im_start|>system
You are a financial SMS parser for Indian bank and UPI messages.
Classify the SMS into exactly one category from: ${CATEGORIES.joinToString(", ")}
Output valid JSON only. No explanation. No markdown.
Schema: {"category":"...","merchant":"...","type":"DEBIT|CREDIT","amount":0.0,"confidence":0.0}
<|im_end|>
<|im_start|>user
SMS: $smsText
<|im_end|>
<|im_start|>assistant
""".trimIndent()

    fun parse(rawOutput: String): CategorizationResult? {
        val cleaned = rawOutput.trim()
            .removePrefix("```json").removePrefix("```")
            .removeSuffix("```")
            .trim()
        return runCatching { json.decodeFromString<CategorizationResult>(cleaned) }.getOrNull()
    }
}
