package com.fini.data.chatbot.tools

import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BatchEditTool @Inject constructor(
    private val transactionRepo: TransactionRepository
) : FiniTool {
    override val name = "batch_edit_proposal"
    override val description = "Proposes a batch update to multiple transactions matching a criteria (e.g. categorize all 'Amazon' as 'shopping')."

    override val parameters = JSONObject("""
        {
          "type": "object",
          "properties": {
            "matchMerchant": { "type": "string", "description": "Merchant name to match" },
            "matchCategory": { "type": "string", "description": "Category to match" },
            "newCategory": { "type": "string", "description": "New category to apply" },
            "newMerchant": { "type": "string", "description": "New merchant name to apply" }
          },
          "required": ["newCategory"]
        }
    """.trimIndent())

    override suspend fun execute(args: JSONObject): JSONObject {
        val matchMerchant = args.optString("matchMerchant").takeIf { it.isNotBlank() }
        val matchCategory = args.optString("matchCategory").takeIf { it.isNotBlank() }
        val newCategory = args.getString("newCategory")
        val newMerchant = args.optString("newMerchant").takeIf { it.isNotBlank() }

        val txns = transactionRepo.observeAll().first()
        val toUpdate = txns.filter { txn ->
            (matchMerchant == null || txn.merchant.contains(matchMerchant, ignoreCase = true)) &&
            (matchCategory == null || txn.category.equals(matchCategory, ignoreCase = true))
        }

        val txnIds = JSONArray()
        toUpdate.forEach { txnIds.put(it.id) }

        return JSONObject().apply {
            put("match_count", toUpdate.size)
            put("target_ids", txnIds)
            put("new_category", newCategory)
            if (newMerchant != null) put("new_merchant", newMerchant)
            put("human_summary", "Update ${toUpdate.size} transactions to category '$newCategory'?")
        }
    }
}
