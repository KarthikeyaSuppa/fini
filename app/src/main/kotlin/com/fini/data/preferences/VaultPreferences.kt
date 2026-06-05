package com.fini.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores the vault password hash separately from the app PIN,
 * using the same EncryptedSharedPreferences pattern.
 */
@Singleton
class VaultPreferences @Inject constructor(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            "fini_vault_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    suspend fun isVaultPasswordSet(): Boolean = withContext(Dispatchers.IO) {
        prefs.getString(KEY_VAULT_HASH, null) != null
    }

    suspend fun setVaultPassword(password: String) = withContext(Dispatchers.IO) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = hashPassword(password, salt)
        prefs.edit().putString(KEY_VAULT_HASH, "$saltB64:$hash").apply()
    }

    suspend fun verifyVaultPassword(password: String): Boolean = withContext(Dispatchers.IO) {
        val stored = prefs.getString(KEY_VAULT_HASH, null) ?: return@withContext false
        val parts = stored.split(":")
        if (parts.size != 2) return@withContext false
        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        hashPassword(password, salt) == parts[1]
    }

    suspend fun clearVaultPassword() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_VAULT_HASH).apply()
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hash = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    companion object {
        private const val KEY_VAULT_HASH = "vault_password_hash"
    }
}
