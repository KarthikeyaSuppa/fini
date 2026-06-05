package com.fini.data.chatbot.tools

import com.fini.domain.repository.PasswordRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordVaultTool @Inject constructor(
    private val passwordRepo: PasswordRepository
) : FiniTool {
    override val name = "password_vault_search"
    override val description = "Searches the password vault for account names or labels (does NOT show passwords)."

    override val parameters = JSONObject("""
        {
          "type": "object",
          "properties": {
            "query": { "type": "string", "description": "Account name or label to search for" }
          }
        }
    """.trimIndent())

    override suspend fun execute(args: JSONObject): JSONObject {
        val query = args.optString("query")
        val results = if (query.isBlank()) {
            passwordRepo.observeAll().first()
        } else {
            passwordRepo.search(query).first()
        }

        val arr = JSONArray()
        results.forEach { entry ->
            arr.put(JSONObject().apply {
                put("title", entry.title)
                put("username", entry.username)
                put("website", entry.url)
            })
        }

        return JSONObject().apply {
            put("match_count", results.size)
            put("results", arr)
        }
    }
}
