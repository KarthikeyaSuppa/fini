package com.fini.data.chatbot.tools

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ToolRegistry @Inject constructor(
    private val searchTransactionsTool: SearchTransactionsTool,
    private val deepAnalyticsTool: DeepAnalyticsTool,
    private val batchEditTool: BatchEditTool,
    private val manageGoalsTool: ManageGoalsTool,
    private val savingsPotsTool: SavingsPotsTool,
    private val passwordVaultTool: PasswordVaultTool,
) {
    private val tools = listOf<FiniTool>(
        searchTransactionsTool,
        deepAnalyticsTool,
        batchEditTool,
        manageGoalsTool,
        savingsPotsTool,
        passwordVaultTool
    )

    fun getAllTools(): List<FiniTool> = tools

    fun getTool(name: String): FiniTool? = tools.find { it.name == name }
    
    fun getToolsDescription(): String {
        return tools.joinToString("\n\n") { tool ->
            "Tool: ${tool.name}\nDescription: ${tool.description}\nParameters: ${tool.parameters}"
        }
    }
}
