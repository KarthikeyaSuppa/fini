package com.fini.data.llm

data class LlmStatus(
    val modelName: String = ModelDownloader.MODEL_FILENAME,
    val modelSizeBytes: Long = -1L,
    val isDownloaded: Boolean = false,
    val jniLoaded: Boolean = false,
    val isInitializing: Boolean = false,
    val isReady: Boolean = false,
    val initFailed: Boolean = false,
    val initError: String? = null,
    val initDurationMs: Long? = null,
    val isWarmingUp: Boolean = false,
    val warmupPassed: Boolean = false,
    val warmupSample: String? = null,
    val warmupDurationMs: Long? = null,
    val warmupTokensPerSec: Float? = null,
    val lastInferenceDurationMs: Long? = null,
    val totalInferences: Int = 0,
    val nCtx: Int = 1024,
    val nThreads: Int = 4,
) {
    val statusLabel: String get() = when {
        isInitializing  -> "Initializing…"
        isWarmingUp     -> "Running warmup test…"
        isReady         -> "Ready"
        initFailed      -> "Failed"
        isDownloaded    -> "Not loaded"
        else            -> "Model not downloaded"
    }
}
