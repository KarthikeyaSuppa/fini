// JNI bridge between com.fini.data.llm.LlamaJNI (Kotlin) and libllama.so.
// Uses the OFFICIAL llama.cpp headers vendored under cpp/include (pinned to the
// b9482 release that built the bundled .so files). This guarantees the struct
// layouts and function signatures match the binary ABI — the previous
// hand-written llama_api.h targeted a much older API (~b5000) and its mismatched
// llama_context_params layout was why context/model creation always failed.

#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <unordered_map>
#include <mutex>
#include <cstring>
#include <algorithm>
#include "llama.h"

#define LOG_TAG "LlamaJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// ── Handle table ──────────────────────────────────────────────────────────────
// The Kotlin side holds a jlong "context pointer". We map it to our C structs.
struct FiniLlamaCtx {
    llama_model   *model;
    llama_context *ctx;
    const llama_vocab *vocab;
};

static std::unordered_map<jlong, FiniLlamaCtx*> g_ctx_map;
static std::mutex g_mutex;
static jlong g_next_handle = 1;
static bool g_backend_init = false;
static bool g_backends_loaded = false;

static void ensure_backend_init() {
    if (!g_backend_init) {
        llama_backend_init();
        g_backend_init = true;
        LOGI("=== llama_backend_init() done ===");
    }
}

extern "C" {

// ─────────────────────────────────────────────────────────────────────────────
// loadBackends(libDir: String): Int
// In b9482 the CPU backend ships as a DYNAMIC backend (libggml-cpu-android_*.so).
// dlopen-ing it (System.loadLibrary) is NOT enough — ggml only registers a backend
// when it loads the .so through its registry (dlsym of ggml_backend_score/init).
// ggml_backend_load_all_from_path() scans the given dir and registers every
// compatible backend. Without this, ggml has 0 devices and model load returns null.
// Returns the number of registered backend devices (0 = failure).
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT jint JNICALL
Java_com_fini_data_llm_LlamaJNI_loadBackends(
        JNIEnv *env, jobject /*thiz*/, jstring jLibDir) {
    ensure_backend_init();
    if (!g_backends_loaded) {
        const char *libDir = env->GetStringUTFChars(jLibDir, nullptr);
        LOGI("ggml_backend_load_all_from_path(%s)", libDir);
        ggml_backend_load_all_from_path(libDir);
        env->ReleaseStringUTFChars(jLibDir, libDir);
        g_backends_loaded = true;
    }
    size_t devs = ggml_backend_dev_count();
    LOGI("Registered backend devices: %zu", devs);
    LOGI("System: %s", llama_print_system_info());
    return (jint)devs;
}

// ─────────────────────────────────────────────────────────────────────────────
// initContext(modelPath: String, nCtx: Int, nThreads: Int): Long
// Returns: positive handle = success
//          -1 = model load failed
//          -2 = context creation failed (all retry attempts exhausted)
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT jlong JNICALL
Java_com_fini_data_llm_LlamaJNI_initContext(
        JNIEnv *env, jobject /*thiz*/,
        jstring jModelPath, jint nCtx, jint nThreads) {

    ensure_backend_init();

    LOGI("=== initContext start ===");
    LOGI("Backend devices: %zu", ggml_backend_dev_count());
    LOGI("System info: %s", llama_print_system_info());

    const char *modelPath = env->GetStringUTFChars(jModelPath, nullptr);
    LOGI("Model path: %s", modelPath);

    // ── Load model ────────────────────────────────────────────────────────────
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;      // CPU-only (mobile)
    mp.use_mmap     = true;
    mp.use_mlock    = false;

    LOGI("Calling llama_model_load_from_file...");
    llama_model *model = llama_model_load_from_file(modelPath, mp);
    env->ReleaseStringUTFChars(jModelPath, modelPath);

    if (!model) {
        LOGE("MODEL LOAD FAILED — llama_model_load_from_file returned null");
        return -1L;
    }
    const llama_vocab *vocab = llama_model_get_vocab(model);
    LOGI("Model loaded OK. Vocab tokens=%d", vocab ? llama_vocab_n_tokens(vocab) : -1);

    // ── Create context — try the requested n_ctx, then descend on failure ─────
    const int32_t threads = (nThreads > 0 && nThreads <= 8) ? nThreads : 4;
    const uint32_t requested = (nCtx > 0) ? (uint32_t)nCtx : 1024u;
    std::vector<uint32_t> attempts;
    for (uint32_t c : {requested, 1024u, 512u, 256u, 128u}) {
        if (std::find(attempts.begin(), attempts.end(), c) == attempts.end() && c > 0) {
            attempts.push_back(c);
        }
    }

    llama_context *ctx = nullptr;
    for (uint32_t attempt_ctx : attempts) {
        llama_context_params cp = llama_context_default_params();
        cp.n_ctx           = attempt_ctx;
        cp.n_batch         = 512u;
        cp.n_ubatch        = 512u;
        cp.n_threads       = threads;
        cp.n_threads_batch = threads;
        cp.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_DISABLED;  // CPU-only stability
        LOGI("Context attempt n_ctx=%u n_batch=512 n_threads=%d", attempt_ctx, threads);
        ctx = llama_init_from_model(model, cp);
        if (ctx) {
            LOGI("Context created OK. Actual n_ctx=%u", llama_n_ctx(ctx));
            break;
        }
        LOGW("Context creation failed with n_ctx=%u, trying smaller...", attempt_ctx);
    }

    if (!ctx) {
        LOGE("CONTEXT CREATION FAILED — all n_ctx attempts exhausted.");
        LOGE("System info at failure: %s", llama_print_system_info());
        llama_model_free(model);
        return -2L;
    }

    // ── Register and return handle ────────────────────────────────────────────
    auto *fctx = new FiniLlamaCtx{model, ctx, vocab};
    std::lock_guard<std::mutex> lock(g_mutex);
    jlong handle = g_next_handle++;
    g_ctx_map[handle] = fctx;
    LOGI("Context handle=%lld registered", (long long)handle);
    return handle;
}

// ─────────────────────────────────────────────────────────────────────────────
// runInference(contextPtr: Long, prompt: String, maxTokens: Int): String
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_fini_data_llm_LlamaJNI_runInference(
        JNIEnv *env, jobject /*thiz*/,
        jlong ctxHandle, jstring jPrompt, jint maxTokens) {

    std::lock_guard<std::mutex> lock(g_mutex);
    auto it = g_ctx_map.find(ctxHandle);
    if (it == g_ctx_map.end()) {
        LOGE("runInference: invalid handle %lld", (long long)ctxHandle);
        return env->NewStringUTF("");
    }
    FiniLlamaCtx *fctx = it->second;
    const llama_vocab *vocab = fctx->vocab;

    // ── Clear KV cache for a fresh inference ──────────────────────────────────
    llama_memory_t mem = llama_get_memory(fctx->ctx);
    if (mem) llama_memory_clear(mem, /*data=*/true);

    // ── Tokenize prompt ───────────────────────────────────────────────────────
    const char *prompt = env->GetStringUTFChars(jPrompt, nullptr);
    int promptLen = (int)strlen(prompt);

    std::vector<llama_token> tokens(promptLen + 64);
    int nTokens = llama_tokenize(vocab, prompt, promptLen,
                                 tokens.data(), (int32_t)tokens.size(),
                                 /*add_special=*/true, /*parse_special=*/true);
    if (nTokens < 0) {
        tokens.resize((size_t)(-nTokens) + 4);
        nTokens = llama_tokenize(vocab, prompt, promptLen,
                                 tokens.data(), (int32_t)tokens.size(),
                                 true, true);
    }
    env->ReleaseStringUTFChars(jPrompt, prompt);

    if (nTokens <= 0) {
        LOGE("Tokenization returned %d tokens", nTokens);
        return env->NewStringUTF("");
    }
    tokens.resize((size_t)nTokens);
    LOGI("Prompt tokenized: %d tokens", nTokens);

    // ── Prefill (decode prompt in batches of 512) ─────────────────────────────
    const int BATCH_SIZE = 512;
    for (int i = 0; i < nTokens; i += BATCH_SIZE) {
        int batchEnd = std::min(i + BATCH_SIZE, nTokens);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, batchEnd - i);
        int ret = llama_decode(fctx->ctx, batch);
        if (ret != 0) {
            LOGE("llama_decode failed during prefill at pos %d (ret=%d)", i, ret);
            return env->NewStringUTF("");
        }
    }
    LOGI("Prefill done. Generating up to %d tokens…", maxTokens);

    // ── Build sampler chain (greedy) ──────────────────────────────────────────
    llama_sampler_chain_params scParams = llama_sampler_chain_default_params();
    llama_sampler *chain = llama_sampler_chain_init(scParams);
    llama_sampler_chain_add(chain, llama_sampler_init_greedy());

    // ── Generate tokens ────────────────────────────────────────────────────────
    std::string result;
    result.reserve(256);
    char piece[128];

    for (int i = 0; i < maxTokens; ++i) {
        llama_token tok = llama_sampler_sample(chain, fctx->ctx, -1);
        llama_sampler_accept(chain, tok);

        if (llama_vocab_is_eog(vocab, tok)) {
            LOGI("EoG token at step %d", i);
            break;
        }

        int pieceLen = llama_token_to_piece(vocab, tok, piece, (int32_t)(sizeof(piece) - 1),
                                            /*lstrip=*/0, /*special=*/false);
        if (pieceLen > 0) {
            piece[pieceLen] = '\0';
            result += piece;
        }

        llama_batch nextBatch = llama_batch_get_one(&tok, 1);
        int ret = llama_decode(fctx->ctx, nextBatch);
        if (ret != 0) {
            LOGE("llama_decode failed at generation step %d (ret=%d)", i, ret);
            break;
        }
    }

    llama_sampler_free(chain);
    llama_synchronize(fctx->ctx);

    LOGI("Generated %zu chars", result.size());
    return env->NewStringUTF(result.c_str());
}

// ─────────────────────────────────────────────────────────────────────────────
// getActualNCtx(contextPtr: Long): Int
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT jint JNICALL
Java_com_fini_data_llm_LlamaJNI_getActualNCtx(
        JNIEnv *env, jobject /*thiz*/, jlong ctxHandle) {
    std::lock_guard<std::mutex> lock(g_mutex);
    auto it = g_ctx_map.find(ctxHandle);
    if (it == g_ctx_map.end()) return 0;
    return (jint)llama_n_ctx(it->second->ctx);
}

// ─────────────────────────────────────────────────────────────────────────────
// freeContext(contextPtr: Long)
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT void JNICALL
Java_com_fini_data_llm_LlamaJNI_freeContext(
        JNIEnv *env, jobject /*thiz*/, jlong ctxHandle) {
    std::lock_guard<std::mutex> lock(g_mutex);
    auto it = g_ctx_map.find(ctxHandle);
    if (it == g_ctx_map.end()) return;

    FiniLlamaCtx *fctx = it->second;
    llama_free(fctx->ctx);
    llama_model_free(fctx->model);
    delete fctx;
    g_ctx_map.erase(it);
    LOGI("Context handle=%lld freed", (long long)ctxHandle);
}

// ─────────────────────────────────────────────────────────────────────────────
// runInferenceStreaming(contextPtr, prompt, maxTokens, callback): String
// Same pipeline as runInference but calls callback.onToken(piece) for every
// generated token piece, enabling progressive UI updates. Returns the full
// generated string (same as runInference). If the callback throws, generation
// stops early and the partial result is returned.
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_fini_data_llm_LlamaJNI_runInferenceStreaming(
        JNIEnv *env, jobject /*thiz*/,
        jlong ctxHandle, jstring jPrompt, jint maxTokens, jobject jCallback) {

    // Resolve callback method ID before taking the lock (cheap read-only JNI op).
    jclass cbClass = env->GetObjectClass(jCallback);
    jmethodID onTokenMethod = env->GetMethodID(cbClass, "onToken", "(Ljava/lang/String;)V");
    env->DeleteLocalRef(cbClass);
    if (!onTokenMethod) {
        LOGE("runInferenceStreaming: onToken method not found on callback object");
        return env->NewStringUTF("");
    }

    std::lock_guard<std::mutex> lock(g_mutex);
    auto it = g_ctx_map.find(ctxHandle);
    if (it == g_ctx_map.end()) {
        LOGE("runInferenceStreaming: invalid handle %lld", (long long)ctxHandle);
        return env->NewStringUTF("");
    }
    FiniLlamaCtx *fctx = it->second;
    const llama_vocab *vocab = fctx->vocab;

    // Clear KV cache for a fresh inference
    llama_memory_t mem = llama_get_memory(fctx->ctx);
    if (mem) llama_memory_clear(mem, /*data=*/true);

    // Tokenize prompt
    const char *prompt = env->GetStringUTFChars(jPrompt, nullptr);
    int promptLen = (int)strlen(prompt);

    std::vector<llama_token> tokens(promptLen + 64);
    int nTokens = llama_tokenize(vocab, prompt, promptLen,
                                 tokens.data(), (int32_t)tokens.size(),
                                 true, true);
    if (nTokens < 0) {
        tokens.resize((size_t)(-nTokens) + 4);
        nTokens = llama_tokenize(vocab, prompt, promptLen,
                                 tokens.data(), (int32_t)tokens.size(),
                                 true, true);
    }
    env->ReleaseStringUTFChars(jPrompt, prompt);

    if (nTokens <= 0) {
        LOGE("runInferenceStreaming: tokenization returned %d tokens", nTokens);
        return env->NewStringUTF("");
    }
    tokens.resize((size_t)nTokens);
    LOGI("runInferenceStreaming: %d prompt tokens, up to %d output tokens", nTokens, maxTokens);

    // Prefill in batches of 512
    const int BATCH_SIZE = 512;
    for (int i = 0; i < nTokens; i += BATCH_SIZE) {
        int batchEnd = std::min(i + BATCH_SIZE, nTokens);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, batchEnd - i);
        int ret = llama_decode(fctx->ctx, batch);
        if (ret != 0) {
            LOGE("runInferenceStreaming: prefill failed at pos %d (ret=%d)", i, ret);
            return env->NewStringUTF("");
        }
    }

    // Build greedy sampler chain
    llama_sampler_chain_params scParams = llama_sampler_chain_default_params();
    llama_sampler *chain = llama_sampler_chain_init(scParams);
    llama_sampler_chain_add(chain, llama_sampler_init_greedy());

    // Generate tokens, firing callback per piece
    std::string result;
    result.reserve(256);
    char piece[128];
    bool cbOk = true;

    for (int i = 0; i < maxTokens && cbOk; ++i) {
        llama_token tok = llama_sampler_sample(chain, fctx->ctx, -1);
        llama_sampler_accept(chain, tok);

        if (llama_vocab_is_eog(vocab, tok)) {
            LOGI("runInferenceStreaming: EoG at step %d", i);
            break;
        }

        int pieceLen = llama_token_to_piece(vocab, tok, piece, (int32_t)(sizeof(piece) - 1),
                                            0, false);
        if (pieceLen > 0) {
            piece[pieceLen] = '\0';
            result += piece;
            jstring jPiece = env->NewStringUTF(piece);
            env->CallVoidMethod(jCallback, onTokenMethod, jPiece);
            env->DeleteLocalRef(jPiece);
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
                cbOk = false;
                LOGW("runInferenceStreaming: callback threw, stopping early at step %d", i);
            }
        }

        llama_batch nextBatch = llama_batch_get_one(&tok, 1);
        int ret = llama_decode(fctx->ctx, nextBatch);
        if (ret != 0) {
            LOGE("runInferenceStreaming: llama_decode failed at step %d (ret=%d)", i, ret);
            break;
        }
    }

    llama_sampler_free(chain);
    llama_synchronize(fctx->ctx);

    LOGI("runInferenceStreaming: generated %zu chars", result.size());
    return env->NewStringUTF(result.c_str());
}

// ─────────────────────────────────────────────────────────────────────────────
// getVersion(): String
// ─────────────────────────────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_fini_data_llm_LlamaJNI_getVersion(JNIEnv *env, jobject /*thiz*/) {
    ensure_backend_init();
    return env->NewStringUTF(llama_print_system_info());
}

} // extern "C"
