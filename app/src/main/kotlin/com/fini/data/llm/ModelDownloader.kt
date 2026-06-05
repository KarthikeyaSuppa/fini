package com.fini.data.llm

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val isDone: Boolean = false,
    val error: String? = null,
) {
    val percent: Int get() = if (totalBytes > 0) ((bytesDownloaded * 100) / totalBytes).toInt() else 0
    val isIndeterminate: Boolean get() = totalBytes <= 0 && !isDone && error == null
}

@Singleton
class ModelDownloader @Inject constructor(
    private val context: Context,
    private val appPreferences: com.fini.data.preferences.AppPreferences,
) {
    private val activeFilename get() = appPreferences.modelFilename.value
    private val modelsDir get() = File(context.filesDir, "models").also { it.mkdirs() }
    private val modelFile get() = File(modelsDir, activeFilename)
    private val tempFile get() = File(modelsDir, "$activeFilename.tmp")

    val isDownloaded: Boolean
        get() = modelFile.exists() && modelFile.length() > 100L * 1024 * 1024

    fun download(modelUrl: String): Flow<DownloadProgress> = flow {
        val existingBytes = if (tempFile.exists()) tempFile.length() else 0L

        try {
            val connection = openConnectionFollowingRedirects(modelUrl, existingBytes)

            val code = connection.responseCode
            // 200 OK (fresh start) or 206 Partial Content (resuming)
            if (code !in 200..299) {
                connection.disconnect()
                val reason = when (code) {
                    401, 403 -> "Access denied (HTTP $code)"
                    404      -> "Model not found on server"
                    416      -> {
                        // Requested range not satisfiable — likely temp file is bigger than server file
                        tempFile.delete()
                        "Download state corrupted — retrying from scratch"
                    }
                    else     -> "Server error (HTTP $code)"
                }
                throw java.io.IOException(reason)
            }

            val serverTotalBytes = connection.contentLengthLong.coerceAtLeast(0L)
            val totalBytes = if (code == 206) serverTotalBytes + existingBytes else serverTotalBytes

            connection.inputStream.use { input ->
                // Use FileOutputStream constructor to support appending
                java.io.FileOutputStream(tempFile, code == 206).use { output ->
                    val buffer = ByteArray(32_768)
                    var downloaded = if (code == 206) existingBytes else 0L
                    var bytes: Int
                    while (input.read(buffer).also { bytes = it } != -1) {
                        output.write(buffer, 0, bytes)
                        downloaded += bytes
                        emit(DownloadProgress(downloaded, totalBytes))
                    }
                }
            }
            connection.disconnect()

            // Verification: Ensure we actually got the whole file
            if (totalBytes > 0 && tempFile.length() < totalBytes) {
                throw java.io.IOException("Download incomplete (connection closed)")
            }

            tempFile.renameTo(modelFile)
            emit(DownloadProgress(modelFile.length(), modelFile.length(), isDone = true))
        } catch (e: java.net.UnknownHostException) {
            emit(DownloadProgress(existingBytes, 0L, error = "No internet connection"))
        } catch (e: java.net.SocketTimeoutException) {
            emit(DownloadProgress(existingBytes, 0L, error = "Connection timed out"))
        } catch (e: java.io.IOException) {
            // Keep tempFile for resume, unless it was specifically deleted (like 416 error)
            emit(DownloadProgress(existingBytes, 0L, error = e.message ?: "Network error"))
        } catch (e: Exception) {
            emit(DownloadProgress(existingBytes, 0L, error = e.message ?: "Download failed"))
        }
    }.flowOn(Dispatchers.IO)

    fun deleteModel() {
        modelFile.delete()
        tempFile.delete()
    }

    // Manually follow HTTP 301/302/307/308 redirects
    private fun openConnectionFollowingRedirects(urlStr: String, startByte: Long = 0L): HttpURLConnection {
        var currentUrl = urlStr
        repeat(8) {
            val conn = URL(currentUrl).openConnection() as HttpURLConnection
            conn.connectTimeout = 20_000
            conn.readTimeout = 120_000
            conn.setRequestProperty("User-Agent", "Fini-Android/1.0")
            if (startByte > 0) {
                conn.setRequestProperty("Range", "bytes=$startByte-")
            }
            conn.instanceFollowRedirects = false
            conn.connect()

            val code = conn.responseCode
            if (code in 301..308) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return conn
                currentUrl = if (location.startsWith("http")) location
                             else URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        val conn = URL(currentUrl).openConnection() as HttpURLConnection
        conn.connectTimeout = 20_000
        conn.readTimeout = 120_000
        conn.setRequestProperty("User-Agent", "Fini-Android/1.0")
        if (startByte > 0) {
            conn.setRequestProperty("Range", "bytes=$startByte-")
        }
        conn.instanceFollowRedirects = false
        return conn
    }

    companion object {
        // Qwen2.5-0.5B-Instruct Q4_K_M — GGUF V3, ~398 MB, official Qwen repo
        // Fully compatible with llama.cpp b9482 on Android
        const val MODEL_FILENAME = "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"
        const val DEFAULT_MODEL_URL =
            "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"

        // Ultra-lite alternative (~220 MB) — great for low-end devices
        const val SMOLLM2_URL =
            "https://huggingface.co/bartowski/SmolLM2-360M-Instruct-GGUF/resolve/main/SmolLM2-360M-Instruct-Q4_K_M.gguf"

        // Larger, smarter alternative (~800 MB) — Llama 3.2 1B
        const val LLAMA32_URL =
            "https://huggingface.co/hugging-quants/Llama-3.2-1B-Instruct-Q4_K_M-GGUF/resolve/main/llama-3.2-1b-instruct-q4_k_m.gguf"

        // High-quality alternative (~2.5 GB) — for power users
        const val PHI4_MINI_URL =
            "https://huggingface.co/bartowski/microsoft_Phi-4-mini-instruct-GGUF/resolve/main/microsoft_Phi-4-mini-instruct-Q4_K_M.gguf"
    }
}
