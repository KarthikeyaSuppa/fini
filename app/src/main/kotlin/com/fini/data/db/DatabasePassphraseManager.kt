package com.fini.data.db

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import android.util.Base64

class DatabasePassphraseManager(private val context: Context) {

    private val masterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs by lazy {
        EncryptedSharedPreferences.create(
            context,
            "fini_db_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    suspend fun getOrCreatePassphrase(): ByteArray = withContext(Dispatchers.IO) {
        val stored = prefs.getString(KEY_PASSPHRASE, null)
        if (stored != null) {
            Base64.decode(stored, Base64.NO_WRAP)
        } else {
            val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
            prefs.edit()
                .putString(KEY_PASSPHRASE, Base64.encodeToString(passphrase, Base64.NO_WRAP))
                .apply()
            passphrase
        }
    }

    companion object {
        private const val KEY_PASSPHRASE = "db_passphrase"
    }
}
