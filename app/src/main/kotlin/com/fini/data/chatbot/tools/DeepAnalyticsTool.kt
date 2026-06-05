package com.fini.data.chatbot.tools

import com.fini.domain.repository.TransactionRepository
import com.fini.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeepAnalyticsTool @Inject constructor(
    private val transactionRepo: TransactionRepository
) : FiniTool {
    override val name = "deep_analytics"
    override val description = "Analyzes spending trends over several months for a specific category or overall."

    override val parameters = JSONObject("""
        {
          "type": "object",
          "properties": {
            "category": { "type": "string", "description": "Category to analyze" },
            "months": { "type": "integer", "description": "Number of months to look back (default 3, max 6)" }
          }
        }
    """.trimIndent())

    override suspend fun execute(args: JSONObject): JSONObject {
        val category = args.optString("category").takeIf { it.isNotBlank() }
        val months = args.optInt("months", 3).coerceIn(1, 6)

        val cal = Calendar.getInstance()
        val results = mutableListOf<JSONObject>()

        for (i in 0 until months) {
            val endMs = cal.timeInMillis
            cal.add(Calendar.MONTH, -1)
            val startMs = cal.timeInMillis

            val txns = transactionRepo.observeByDateRange(startMs, endMs).first()
            val total = txns.filter { it.type == TransactionType.DEBIT }
                .filter { category == null || it.category.contains(category, ignoreCase = true) }
                .sumOf { it.amount }

            results.add(JSONObject().apply {
                put("month", cal.get(Calendar.MONTH) + 1)
                put("year", cal.get(Calendar.YEAR))
                put("total_spent", total)
            })
        }

        return JSONObject().apply {
            put("category", category ?: "all")
            put("period_months", months)
            put("monthly_totals", results)
        }
    }
}
