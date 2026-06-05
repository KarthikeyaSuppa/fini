package com.fini.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

class SecurePreferences(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            "fini_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    suspend fun isPinSet(): Boolean = withContext(Dispatchers.IO) {
        prefs.getString(KEY_PIN_HASH, null) != null
    }

    suspend fun setPin(pin: String) = withContext(Dispatchers.IO) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = hashPin(pin, salt)
        prefs.edit().putString(KEY_PIN_HASH, "$saltB64:$hash").apply()
    }

    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return@withContext false
        val parts = stored.split(":")
        if (parts.size != 2) return@withContext false
        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val expectedHash = parts[1]
        hashPin(pin, salt) == expectedHash
    }

    suspend fun getLastSmsTimestamp(): Long = withContext(Dispatchers.IO) {
        prefs.getLong(KEY_LAST_SMS_TIMESTAMP, 0L)
    }

    suspend fun setLastSmsTimestamp(timestamp: Long) = withContext(Dispatchers.IO) {
        prefs.edit().putLong(KEY_LAST_SMS_TIMESTAMP, timestamp).apply()
    }

    suspend fun isBiometricEnabled(): Boolean = withContext(Dispatchers.IO) {
        prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
    }

    suspend fun setBiometricEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    suspend fun isFirstLaunch(): Boolean = withContext(Dispatchers.IO) {
        prefs.getBoolean(KEY_FIRST_LAUNCH, true)
    }

    suspend fun markFirstLaunchDone() = withContext(Dispatchers.IO) {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply()
    }

    suspend fun isSmsProcessingEnabled(): Boolean = withContext(Dispatchers.IO) {
        prefs.getBoolean(KEY_SMS_PROCESSING, true)
    }

    suspend fun clearLastSmsTimestamp() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_LAST_SMS_TIMESTAMP).apply()
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hash = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    companion object {
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_LAST_SMS_TIMESTAMP = "last_sms_ts"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_FIRST_LAUNCH = "first_launch"
        private const val KEY_SMS_PROCESSING = "sms_processing"
    }
}
