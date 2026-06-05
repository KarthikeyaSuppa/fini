package com.fini.data.chatbot.tools

import com.fini.data.preferences.AppPreferences
import com.fini.domain.model.Goal
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ManageGoalsTool @Inject constructor(
    private val appPreferences: AppPreferences
) : FiniTool {
    override val name = "manage_goals"
    override val description = "Views, adds, or updates savings goals."

    override val parameters = JSONObject("""
        {
          "type": "object",
          "properties": {
            "action": { "type": "string", "enum": ["view", "add", "contribute"] },
            "goalName": { "type": "string", "description": "Name of the goal" },
            "amount": { "type": "number", "description": "Target amount (for add) or contribution amount (for contribute)" }
          },
          "required": ["action"]
        }
    """.trimIndent())

    override suspend fun execute(args: JSONObject): JSONObject {
        val action = args.getString("action")
        val currentGoals = appPreferences.goals.value.toMutableList()

        return when (action) {
            "view" -> {
                val arr = JSONArray()
                currentGoals.forEach { g ->
                    arr.put(JSONObject().apply {
                        put("name", g.name)
                        put("target", g.targetAmount)
                        put("saved", g.savedAmount)
                        put("progress", g.progress)
                    })
                }
                JSONObject().apply { put("goals", arr) }
            }
            "add" -> {
                val name = args.getString("goalName")
                val target = args.getDouble("amount")
                val newGoal = Goal(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    targetAmount = target,
                    savedAmount = 0.0,
                    createdAt = System.currentTimeMillis()
                )
                currentGoals.add(newGoal)
                appPreferences.setGoals(currentGoals)
                JSONObject().apply { put("status", "Goal '$name' added with target ₹$target") }
            }
            "contribute" -> {
                val name = args.getString("goalName")
                val amount = args.getDouble("amount")
                val goal = currentGoals.find { it.name.contains(name, ignoreCase = true) }
                if (goal == null) {
                    JSONObject().apply { put("error", "Goal '$name' not found") }
                } else {
                    val updated = goal.copy(savedAmount = goal.savedAmount + amount)
                    val index = currentGoals.indexOf(goal)
                    currentGoals[index] = updated
                    appPreferences.setGoals(currentGoals)
                    JSONObject().apply { put("status", "Added ₹$amount to goal '${goal.name}'. New total: ₹${updated.savedAmount}") }
                }
            }
            else -> JSONObject().apply { put("error", "Unknown action") }
        }
    }
}
