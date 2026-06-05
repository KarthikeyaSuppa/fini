package com.fini.data.preferences

import android.content.Context
import com.fini.data.llm.ModelDownloader
import com.fini.domain.model.ChatMessage
import com.fini.domain.model.ChatRole
import com.fini.domain.model.Goal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Singleton
class AppPreferences @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("fini_app_prefs", Context.MODE_PRIVATE)

    // ── Theme ──────────────────────────────────────────────────────────────────
    private val _themeMode = MutableStateFlow(
        ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    // ── Model download URL ─────────────────────────────────────────────────────
    private val _modelDownloadUrl = MutableStateFlow(
        prefs.getString(KEY_MODEL_URL, null)?.takeIf { it.isNotBlank() }
            ?: ModelDownloader.DEFAULT_MODEL_URL
    )
    val modelDownloadUrl: StateFlow<String> = _modelDownloadUrl

    fun setModelDownloadUrl(url: String) {
        val cleaned = url.trim().ifBlank { ModelDownloader.DEFAULT_MODEL_URL }
        prefs.edit().putString(KEY_MODEL_URL, cleaned).apply()
        _modelDownloadUrl.value = cleaned
    }

    fun resetModelDownloadUrl() = setModelDownloadUrl(ModelDownloader.DEFAULT_MODEL_URL)

    // ── Chat history (persists last 50 messages; actionResult not stored) ──────
    fun saveChatHistory(messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.takeLast(50).forEach { msg ->
            arr.put(JSONObject().apply {
                put("id", msg.id)
                put("role", msg.role.name)
                put("text", msg.text)
                put("ts", msg.timestamp)
            })
        }
        prefs.edit().putString(KEY_CHAT_HISTORY, arr.toString()).apply()
    }

    fun loadChatHistory(): List<ChatMessage> {
        val raw = prefs.getString(KEY_CHAT_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ChatMessage(
                    id = o.getString("id"),
                    role = ChatRole.valueOf(o.getString("role")),
                    text = o.getString("text"),
                    timestamp = o.getLong("ts"),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clearChatHistory() = prefs.edit().remove(KEY_CHAT_HISTORY).apply()

    // ── Scan Time ──────────────────────────────────────────────────────────────
    private val _scanTime = MutableStateFlow(
        prefs.getInt(KEY_SCAN_HOUR, 21) to prefs.getInt(KEY_SCAN_MINUTE, 0)
    )
    val scanTime: StateFlow<Pair<Int, Int>> = _scanTime

    fun setScanTime(hour: Int, minute: Int) {
        prefs.edit()
            .putInt(KEY_SCAN_HOUR, hour)
            .putInt(KEY_SCAN_MINUTE, minute)
            .apply()
        _scanTime.value = hour to minute
    }

    // ── Model filename (changes when user picks a different preset) ────────────
    private val _modelFilename = MutableStateFlow(
        prefs.getString(KEY_MODEL_FILENAME, null)?.takeIf { it.isNotBlank() }
            ?: ModelDownloader.MODEL_FILENAME
    )
    val modelFilename: StateFlow<String> = _modelFilename

    fun setModelFilename(name: String) {
        val cleaned = name.trim().ifBlank { ModelDownloader.MODEL_FILENAME }
        prefs.edit().putString(KEY_MODEL_FILENAME, cleaned).apply()
        _modelFilename.value = cleaned
    }

    // ── Savings goals (JSON in prefs — low-volume, no DB migration needed) ──────
    private val _goals = MutableStateFlow(loadGoals())
    val goals: StateFlow<List<Goal>> = _goals

    fun setGoals(list: List<Goal>) {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("target", g.targetAmount)
                put("saved", g.savedAmount)
                put("targetDate", g.targetDate ?: JSONObject.NULL)
                put("createdAt", g.createdAt)
            })
        }
        prefs.edit().putString(KEY_GOALS, arr.toString()).apply()
        _goals.value = list
    }

    private fun loadGoals(): List<Goal> {
        val raw = prefs.getString(KEY_GOALS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Goal(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    targetAmount = o.getDouble("target"),
                    savedAmount = o.optDouble("saved", 0.0),
                    targetDate = if (o.isNull("targetDate")) null else o.getLong("targetDate"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ── Capital (user's declared bank balance → shown as NET) ─────────────────
    private val _capital = MutableStateFlow(
        prefs.getFloat(KEY_CAPITAL, 0f).toDouble()
    )
    val capital: StateFlow<Double> = _capital

    fun setCapital(amount: Double) {
        prefs.edit().putFloat(KEY_CAPITAL, amount.toFloat()).apply()
        _capital.value = amount
    }

    val hasSetCapital: Boolean get() = prefs.contains(KEY_CAPITAL)

    // ── Income patterns (keywords that identify salary/income CREDIT messages) ─
    private val _incomePatterns = MutableStateFlow(loadIncomePatterns())
    val incomePatterns: StateFlow<List<String>> = _incomePatterns

    fun setIncomePatterns(list: List<String>) {
        val arr = JSONArray().also { a -> list.forEach { a.put(it) } }
        prefs.edit().putString(KEY_INCOME_PATTERNS, arr.toString()).apply()
        _incomePatterns.value = list
    }

    fun addIncomePattern(pattern: String) {
        if (pattern.isBlank()) return
        val updated = _incomePatterns.value.toMutableList().apply {
            if (!contains(pattern.lowercase().trim())) add(pattern.lowercase().trim())
        }
        setIncomePatterns(updated)
    }

    fun removeIncomePattern(pattern: String) {
        setIncomePatterns(_incomePatterns.value.filter { it != pattern })
    }

    private fun loadIncomePatterns(): List<String> {
        val raw = prefs.getString(KEY_INCOME_PATTERNS, null)
        if (raw != null) {
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { arr.getString(it) }
            } catch (e: Exception) { DEFAULT_INCOME_PATTERNS }
        }
        return DEFAULT_INCOME_PATTERNS
    }

    companion object {
        private const val KEY_THEME          = "theme_mode"
        private const val KEY_MODEL_URL      = "model_download_url"
        private const val KEY_MODEL_FILENAME = "model_filename"
        private const val KEY_CHAT_HISTORY   = "chat_history"
        private const val KEY_SCAN_HOUR      = "scan_hour"
        private const val KEY_SCAN_MINUTE    = "scan_minute"
        private const val KEY_GOALS          = "goals_json"
        private const val KEY_CAPITAL        = "account_capital"
        private const val KEY_INCOME_PATTERNS = "income_patterns_json"

        val DEFAULT_INCOME_PATTERNS = listOf(
            "employer", "salary", "payroll", "stipend", "credited by",
            "neft cr", "imps cr", "salary cr",
        )
    }
}
