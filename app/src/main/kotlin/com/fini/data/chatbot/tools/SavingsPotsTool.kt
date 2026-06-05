package com.fini.data.chatbot.tools

import com.fini.domain.repository.SavingsRepository
import com.fini.domain.model.SavingsPot
import com.fini.domain.model.SavingsPotStatus
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavingsPotsTool @Inject constructor(
    private val savingsRepo: SavingsRepository
) : FiniTool {
    override val name = "savings_pots"
    override val description = "Views or adds savings pots (locked away money)."

    override val parameters = JSONObject("""
        {
          "type": "object",
          "properties": {
            "action": { "type": "string", "enum": ["view", "add"] },
            "name": { "type": "string", "description": "Name of the pot" },
            "amount": { "type": "number", "description": "Amount to lock away" },
            "note": { "type": "string", "description": "Optional note" }
          },
          "required": ["action"]
        }
    """.trimIndent())

    override suspend fun execute(args: JSONObject): JSONObject {
        val action = args.getString("action")

        return when (action) {
            "view" -> {
                val active = savingsRepo.observeActive().first()
                val arr = JSONArray()
                active.forEach { pot ->
                    arr.put(JSONObject().apply {
                        put("name", pot.name)
                        put("amount", pot.amount)
                        put("note", pot.note)
                    })
                }
                JSONObject().apply { put("active_pots", arr) }
            }
            "add" -> {
                val name = args.getString("name")
                val amount = args.getDouble("amount")
                val note = args.optString("note", "")
                val pot = SavingsPot(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    amount = amount,
                    note = note,
                    status = SavingsPotStatus.ACTIVE,
                    createdAt = System.currentTimeMillis()
                )
                savingsRepo.add(pot)
                JSONObject().apply { put("status", "Savings pot '$name' created for ₹$amount") }
            }
            else -> JSONObject().apply { put("error", "Unknown action") }
        }
    }
}
