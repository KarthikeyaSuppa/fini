package com.fini.data.chatbot.tools

import org.json.JSONObject

/**
 * Interface for on-device tools that the LLM can call.
 */
interface FiniTool {
    val name: String
    val description: String
    
    /**
     * JSON Schema for the tool's parameters.
     */
    val parameters: JSONObject

    /**
     * Executes the tool with the given JSON arguments.
     * Returns a JSON object containing the results.
     */
    suspend fun execute(args: JSONObject): JSONObject
}
