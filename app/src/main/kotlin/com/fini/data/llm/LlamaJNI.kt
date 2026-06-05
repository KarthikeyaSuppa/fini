package com.fini.data.llm

import android.util.Log

object LlamaJNI {
    private const val TAG = "LlamaJNI"

    var isAvailable: Boolean = false
        private set

    // CPU backend variant filenames (best ISA first; each is tried, failures silently ignored).
    // Pre-loading them into Android's linker namespace is REQUIRED so that libggml.so can
    // dlopen() them by filename at runtime — without this, the backend is missing and
    // llama_new_context_with_model() returns null even when the model loads fine.
    private val CPU_BACKENDS = listOf(
        "ggml-cpu-android_armv9.2_2",
        "ggml-cpu-android_armv9.2_1",
        "ggml-cpu-android_armv9.0_1",
        "ggml-cpu-android_armv8.6_1",
        "ggml-cpu-android_armv8.2_2",
        "ggml-cpu-android_armv8.2_1",
        "ggml-cpu-android_armv8.0_1",
    )

    fun load(): Boolean {
        if (isAvailable) return true

        // 1. Base GGML primitives
        System.loadLibrary("ggml-base")
        System.loadLibrary("ggml")

        // 2. Pre-register CPU backends in Android's linker namespace.
        //    Only the best matching variant will actually be used; the rest are ignored.
        var loadedBackend = false
        for (variant in CPU_BACKENDS) {
            try {
                System.loadLibrary(variant)
                Log.d(TAG, "CPU backend loaded: lib$variant.so")
                loadedBackend = true
                break   // load only the best-available; rest are fallbacks if first fails
            } catch (_: UnsatisfiedLinkError) { }
        }
        // If best didn't load, load all as fallbacks (libggml.so will pick the right one)
        if (!loadedBackend) {
            for (variant in CPU_BACKENDS) {
                try { System.loadLibrary(variant) } catch (_: UnsatisfiedLinkError) { }
            }
        }

        // 3. Core llama library — throws on failure (propagates to LlamaEngine).
        //    libllama.so depends only on libggml.so + libggml-base.so (verified via
        //    its DT_NEEDED entries); no libllama-common.so is required at runtime.
        System.loadLibrary("llama")

        // 4. Our JNI bridge compiled via CMake
        System.loadLibrary("fini_llama_jni")

        isAvailable = true
        return true
    }

    // Registers ggml's dynamic CPU backend from the app's native-lib dir.
    // MUST be called once (after load()) before initContext, or model load returns null.
    // Returns the number of registered backend devices (0 = no backend → will fail).
    external fun loadBackends(libDir: String): Int

    external fun initContext(modelPath: String, nCtx: Int, nThreads: Int): Long
    external fun getActualNCtx(contextPtr: Long): Int
    external fun runInference(contextPtr: Long, prompt: String, maxTokens: Int): String
    external fun runInferenceStreaming(contextPtr: Long, prompt: String, maxTokens: Int, callback: LlamaTokenCallback): String
    external fun freeContext(contextPtr: Long)
    external fun getVersion(): String

    interface LlamaTokenCallback {
        fun onToken(token: String)
    }
}
