package com.fini.presentation.vault

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.preferences.VaultPreferences
import com.fini.domain.model.PasswordEntry
import com.fini.domain.repository.PasswordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

enum class VaultLockState { SETUP, LOCKED, UNLOCKED }

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val passwordRepository: PasswordRepository,
    private val vaultPreferences: VaultPreferences,
) : ViewModel() {

    private val _lockState = MutableStateFlow(VaultLockState.LOCKED)
    val lockState: StateFlow<VaultLockState> = _lockState

    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus

    val entries: StateFlow<List<PasswordEntry>> = passwordRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _searchResults = MutableStateFlow<List<PasswordEntry>>(emptyList())
    val searchResults: StateFlow<List<PasswordEntry>> = _searchResults

    init {
        viewModelScope.launch {
            val isSet = vaultPreferences.isVaultPasswordSet()
            _lockState.value = if (!isSet) VaultLockState.SETUP else VaultLockState.LOCKED
        }
        viewModelScope.launch {
            _searchQuery.collect { query ->
                if (query.isBlank()) {
                    _searchResults.value = emptyList()
                } else {
                    passwordRepository.search(query).collect { results ->
                        _searchResults.value = results
                    }
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setupVaultPassword(password: String, confirm: String) {
        if (password.length < 4) {
            _passwordError.value = "Password must be at least 4 characters"
            return
        }
        if (password != confirm) {
            _passwordError.value = "Passwords do not match"
            return
        }
        viewModelScope.launch {
            vaultPreferences.setVaultPassword(password)
            _lockState.value = VaultLockState.UNLOCKED
            _passwordError.value = null
        }
    }

    fun unlock(password: String) {
        viewModelScope.launch {
            val ok = vaultPreferences.verifyVaultPassword(password)
            if (ok) {
                _lockState.value = VaultLockState.UNLOCKED
                _passwordError.value = null
            } else {
                _passwordError.value = "Incorrect password"
            }
        }
    }

    fun lock() {
        _lockState.value = VaultLockState.LOCKED
    }

    fun addEntry(entry: PasswordEntry) {
        viewModelScope.launch { passwordRepository.insert(entry) }
    }

    fun updateEntry(entry: PasswordEntry) {
        viewModelScope.launch { passwordRepository.update(entry.copy(updatedAt = System.currentTimeMillis())) }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch { passwordRepository.deleteById(id) }
    }

    /**
     * Copies selected image URI to app-private storage and returns the saved path.
     */
    fun saveImage(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "vault_images").also { it.mkdirs() }
            val destFile = File(dir, "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    fun exportToCsv(context: Context) {
        viewModelScope.launch {
            try {
                val allEntries = passwordRepository.observeAll().stateIn(viewModelScope).value
                val csv = buildString {
                    appendLine("Title,Username,Email,Password,URL,Notes")
                    allEntries.forEach { e ->
                        appendLine(
                            "\"${e.title}\",\"${e.username}\",\"${e.email}\"," +
                            "\"${e.password}\",\"${e.url}\",\"${e.notes}\""
                        )
                    }
                }
                val file = File(context.cacheDir, "fini_passwords_export.csv")
                file.writeText(csv)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    file,
                )
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Export Passwords"))
                _exportStatus.value = "Exported ${allEntries.size} entries"
            } catch (e: Exception) {
                _exportStatus.value = "Export failed: ${e.message}"
            }
        }
    }

    fun importFromCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val lines = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readLines()
                    ?: return@launch
                var imported = 0
                lines.drop(1).forEach { line ->
                    val parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)".toRegex())
                        .map { it.trim().removePrefix("\"").removeSuffix("\"") }
                    if (parts.size >= 5) {
                        passwordRepository.insert(
                            PasswordEntry(
                                id = UUID.randomUUID().toString(),
                                title = parts.getOrElse(0) { "" },
                                username = parts.getOrElse(1) { "" },
                                email = parts.getOrElse(2) { "" },
                                password = parts.getOrElse(3) { "" },
                                url = parts.getOrElse(4) { "" },
                                notes = parts.getOrElse(5) { "" },
                                imagePaths = "",
                                createdAt = System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis(),
                            )
                        )
                        imported++
                    }
                }
                _exportStatus.value = "Imported $imported entries"
            } catch (e: Exception) {
                _exportStatus.value = "Import failed: ${e.message}"
            }
        }
    }

    fun clearStatus() { _exportStatus.value = null }
    fun clearError() { _passwordError.value = null }
}
