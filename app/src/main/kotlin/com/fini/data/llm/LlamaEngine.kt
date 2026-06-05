package com.fini.data.llm

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** A single prior turn passed to [LlamaEngine.chat] for multi-turn context. */
data class ChatTurn(val isUser: Boolean, val text: String)

@Singleton
class LlamaEngine @Inject constructor(
    private val context: Context,
    private val appPreferences: com.fini.data.preferences.AppPreferences,
) {
    private val mutex = Mutex()
    private var contextPtr: Long = 0L
    private var isLoaded = false

    private val _status = MutableStateFlow(LlmStatus())
    val statusFlow: StateFlow<LlmStatus> = _status

    val isReady: Boolean get() = isLoaded
    val initFailed: Boolean get() = _status.value.initFailed
    val initError: String? get() = _status.value.initError

    private val modelFile: File
        get() = File(context.filesDir, "models/${appPreferences.modelFilename.value}")

    val isModelDownloaded: Boolean
        get() = modelFile.exists() && modelFile.length() > MIN_MODEL_SIZE

    init {
        refreshDownloadStatus()
    }

    fun refreshDownloadStatus() {
        val size = if (modelFile.exists()) modelFile.length() else -1L
        _status.value = _status.value.copy(
            isDownloaded = isModelDownloaded,
            modelSizeBytes = size,
        )
    }

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (isLoaded) return@withContext
        refreshDownloadStatus()
        if (!isModelDownloaded) return@withContext
        if (_status.value.initFailed) return@withContext  // don't retry on same error without resetInit()

        _status.value = _status.value.copy(isInitializing = true)
        val t0 = System.currentTimeMillis()

        try {
            LlamaJNI.load()   // throws UnsatisfiedLinkError with real dlopen message if any .so is missing
            _status.value = _status.value.copy(jniLoaded = true)

            // Register ggml's dynamic CPU backend from the APK's native-lib dir.
            // Without this, ggml has 0 compute devices and model load returns null.
            val libDir = context.applicationInfo.nativeLibraryDir
            val devices = LlamaJNI.loadBackends(libDir)
            Log.d(TAG, "ggml backend devices registered: $devices (libDir=$libDir)")

            mutex.withLock {
                if (isLoaded) { _status.value = _status.value.copy(isInitializing = false); return@withLock }
                val result = LlamaJNI.initContext(
                    modelPath = modelFile.absolutePath,
                    nCtx = 1024, // Increased context for better memory stability
                    nThreads = 4,
                )
                // result: positive = handle, -1 = model load failed, -2 = context creation failed
                isLoaded = result > 0L
                if (isLoaded) contextPtr = result
                val elapsed = System.currentTimeMillis() - t0
                Log.d(TAG, "LlamaEngine init: result=$result loaded=$isLoaded (${elapsed}ms)")
                val errorMsg = when {
                    isLoaded -> null
                    result == -1L -> "Model load failed — file may be corrupt or incompatible GGUF version.\nTry: Settings → AI Model → Delete → re-download."
                    result == -2L -> "Context creation failed — CPU backend may be missing.\nCheck logcat tag=LlamaJNI for system_info details.\nThis usually means libggml-cpu-android_armvX.so wasn't found at runtime."
                    else -> "Unknown init failure (code=$result)"
                }
                _status.value = _status.value.copy(
                    isInitializing = false,
                    isReady = isLoaded,
                    initDurationMs = elapsed,
                    initFailed = !isLoaded,
                    initError = errorMsg,
                    nCtx = if (isLoaded) LlamaJNI.getActualNCtx(contextPtr) else 512,
                )
            }
        } catch (e: Throwable) {
            val elapsed = System.currentTimeMillis() - t0
            val msg = e.message ?: e.javaClass.simpleName
            Log.e(TAG, "LlamaEngine init failed after ${elapsed}ms", e)
            _status.value = _status.value.copy(
                isInitializing = false,
                initFailed = true,
                initError = msg,
                initDurationMs = elapsed,
            )
        }
    }

    suspend fun runWarmupTest() = withContext(Dispatchers.IO) {
        if (!isLoaded || _status.value.warmupPassed || _status.value.isWarmingUp) return@withContext
        _status.value = _status.value.copy(isWarmingUp = true)
        val t0 = System.currentTimeMillis()
        try {
            val reply = chat(
                userMessage = "Hi! Just say hello back in one short sentence.",
                systemPrompt = "You are a helpful assistant. Reply in one sentence only.",
                maxTokens = 30,
            )
            val elapsed = System.currentTimeMillis() - t0
            val wordCount = reply.split(Regex("\\s+")).count { it.isNotBlank() }
            val tokPerSec = if (elapsed > 0) wordCount * 1000f / elapsed else 0f
            Log.d(TAG, "Warmup: \"$reply\" in ${elapsed}ms (~${tokPerSec.toInt()} tok/s)")
            _status.value = _status.value.copy(
                isWarmingUp = false,
                warmupPassed = reply.isNotBlank(),
                warmupSample = reply.take(80),
                warmupDurationMs = elapsed,
                warmupTokensPerSec = tokPerSec,
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Warmup failed", e)
            _status.value = _status.value.copy(
                isWarmingUp = false,
                warmupPassed = false,
                warmupSample = "Warmup error: ${e.message}",
            )
        }
    }

    fun resetInit() {
        isLoaded = false
        contextPtr = 0L
        val size = if (modelFile.exists()) modelFile.length() else -1L
        _status.value = LlmStatus(
            modelSizeBytes = size,
            isDownloaded = isModelDownloaded,
        )
    }

    suspend fun categorize(smsBody: String): CategorizationResult? = withContext(Dispatchers.IO) {
        if (!isLoaded) return@withContext null
        mutex.withLock {
            val prompt = CategorizationPrompt.build(smsBody)
            val output = LlamaJNI.runInference(contextPtr, prompt, 128)
            CategorizationPrompt.parse(output)
        }
    }

    private fun buildPrompt(systemPrompt: String, history: List<ChatTurn>, userMessage: String): String = buildString {
        append("<|im_start|>system\n")
        append(systemPrompt)
        append("\n<|im_end|>\n")
        history.takeLast(6).forEach { turn ->
            val role = if (turn.isUser) "user" else "assistant"
            append("<|im_start|>$role\n")
            append(turn.text)
            append("\n<|im_end|>\n")
        }
        append("<|im_start|>user\n")
        append(userMessage)
        append("\n<|im_end|>\n")
        append("<|im_start|>assistant\n")
    }

    private fun String.cleanLlmOutput(): String =
        trim().removeSuffix("<|im_end|>").trimEnd { it == '<' || it == '|' }.trim()

    suspend fun chat(
        userMessage: String,
        systemPrompt: String,
        history: List<ChatTurn> = emptyList(),
        maxTokens: Int = 300,
    ): String = withContext(Dispatchers.IO) {
        if (!isLoaded) return@withContext ""
        val t0 = System.currentTimeMillis()
        val result = mutex.withLock {
            LlamaJNI.runInference(contextPtr, buildPrompt(systemPrompt, history, userMessage), maxTokens)
                .cleanLlmOutput()
        }
        val elapsed = System.currentTimeMillis() - t0
        val prev = _status.value
        _status.value = prev.copy(
            lastInferenceDurationMs = elapsed,
            totalInferences = prev.totalInferences + 1,
        )
        result
    }

    suspend fun chatStreaming(
        userMessage: String,
        systemPrompt: String,
        history: List<ChatTurn> = emptyList(),
        maxTokens: Int = 300,
        onToken: (String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        if (!isLoaded) return@withContext ""
        val t0 = System.currentTimeMillis()
        val result = mutex.withLock {
            LlamaJNI.runInferenceStreaming(
                contextPtr,
                buildPrompt(systemPrompt, history, userMessage),
                maxTokens,
                object : LlamaJNI.LlamaTokenCallback {
                    override fun onToken(token: String) { onToken(token) }
                },
            ).cleanLlmOutput()
        }
        val elapsed = System.currentTimeMillis() - t0
        val prev = _status.value
        _status.value = prev.copy(
            lastInferenceDurationMs = elapsed,
            totalInferences = prev.totalInferences + 1,
        )
        result
    }

    suspend fun release() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (isLoaded && contextPtr != 0L) LlamaJNI.freeContext(contextPtr)
            contextPtr = 0L
            isLoaded = false
            Log.d(TAG, "LlamaEngine released")
        }
    }

    companion object {
        private const val TAG = "LlamaEngine"
        private const val MIN_MODEL_SIZE = 100L * 1024 * 1024
    }
}
