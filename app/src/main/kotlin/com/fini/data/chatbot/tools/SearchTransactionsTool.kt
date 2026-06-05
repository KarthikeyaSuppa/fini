package com.fini.data.chatbot.tools

import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchTransactionsTool @Inject constructor(
    private val transactionRepo: TransactionRepository
) : FiniTool {
    override val name = "search_transactions"
    override val description = "Searches for transactions based on query, category, amount range, or date range."

    override val parameters = JSONObject("""
        {
          "type": "object",
          "properties": {
            "query": { "type": "string", "description": "Merchant name or keyword to search for" },
            "category": { "type": "string", "description": "Filter by category (e.g., food, shopping)" },
            "minAmount": { "type": "number", "description": "Minimum amount" },
            "maxAmount": { "type": "number", "description": "Maximum amount" },
            "daysAgo": { "type": "integer", "description": "Search in the last N days" }
          }
        }
    """.trimIndent())

    override suspend fun execute(args: JSONObject): JSONObject {
        val query = args.optString("query").takeIf { it.isNotBlank() }
        val category = args.optString("category").takeIf { it.isNotBlank() }
        val minAmount = if (args.has("minAmount")) args.getDouble("minAmount") else null
        val maxAmount = if (args.has("maxAmount")) args.getDouble("maxAmount") else null
        val daysAgo = if (args.has("daysAgo")) args.getInt("daysAgo") else null

        val startMs = daysAgo?.let { System.currentTimeMillis() - it * 86400000L } ?: 0L
        val endMs = System.currentTimeMillis()

        // Fetch all (or from range) and filter in memory for simplicity in this tool, 
        // or use repository search if query is present.
        val transactions = if (query != null) {
            transactionRepo.search(query).first()
        } else {
            transactionRepo.observeByDateRange(startMs, endMs).first()
        }.filter { txn ->
            (category == null || txn.category.contains(category, ignoreCase = true)) &&
            (minAmount == null || txn.amount >= minAmount) &&
            (maxAmount == null || txn.amount <= maxAmount) &&
            (txn.date >= startMs)
        }

        val resultArr = JSONArray()
        val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        transactions.take(10).forEach { txn ->
            resultArr.put(JSONObject().apply {
                put("date", df.format(Date(txn.date)))
                put("merchant", txn.merchant)
                put("amount", txn.amount)
                put("category", txn.category)
                put("type", txn.type.name)
            })
        }

        return JSONObject().apply {
            put("count", transactions.size)
            put("results", resultArr)
            if (transactions.size > 10) put("note", "Showing top 10 results out of ${transactions.size}")
        }
    }
}
