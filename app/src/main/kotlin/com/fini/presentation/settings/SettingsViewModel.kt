package com.fini.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.fini.data.export.CsvExporter
import com.fini.data.llm.LlamaEngine
import com.fini.data.llm.ModelDownloader
import com.fini.data.preferences.AppPreferences
import com.fini.data.preferences.SecurePreferences
import com.fini.data.preferences.ThemeMode
import com.fini.domain.repository.TransactionRepository
import com.fini.worker.SmsProcessingWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DownloadUiState(
    val isActive: Boolean = false,
    val percent: Int = 0,
    val isIndeterminate: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val modelDownloader: ModelDownloader,
    private val llamaEngine: LlamaEngine,
    private val transactionRepo: TransactionRepository,
    private val appPreferences: AppPreferences,
    private val securePreferences: SecurePreferences,
    private val csvExporter: CsvExporter,
) : ViewModel() {

    private val _downloadUi = MutableStateFlow(DownloadUiState())
    val downloadUi: StateFlow<DownloadUiState> = _downloadUi

    private val _isModelDownloaded = MutableStateFlow(modelDownloader.isDownloaded)
    val isModelDownloaded: StateFlow<Boolean> = _isModelDownloaded

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    val themeMode: StateFlow<ThemeMode> = appPreferences.themeMode
    val modelDownloadUrl: StateFlow<String> = appPreferences.modelDownloadUrl
    val modelFilename: StateFlow<String> = appPreferences.modelFilename
    val scanTime: StateFlow<Pair<Int, Int>> = appPreferences.scanTime

    fun setTheme(mode: ThemeMode) = appPreferences.setThemeMode(mode)
    fun setModelUrl(url: String) = appPreferences.setModelDownloadUrl(url)
    fun resetModelUrl() = appPreferences.resetModelDownloadUrl()
    fun setModelFilename(name: String) = appPreferences.setModelFilename(name)

    /** Manual "Scan now" — looks back 24h and pulls financial SMS immediately. */
    fun scanNow(context: Context) {
        viewModelScope.launch {
            securePreferences.clearLastSmsTimestamp()
            val req = OneTimeWorkRequestBuilder<SmsProcessingWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("immediate_sms_scan", ExistingWorkPolicy.REPLACE, req)
            _isScanning.value = true
            delay(4_000)
            _isScanning.value = false
        }
    }

    fun setScanTime(context: Context, hour: Int, minute: Int) {
        appPreferences.setScanTime(hour, minute)
        com.fini.receiver.AlarmScheduler.scheduleNext(context, hour, minute)
        viewModelScope.launch {
            // Reset the scan window so the next run looks back 24 h from now
            securePreferences.clearLastSmsTimestamp()
            // Kick off an immediate one-time scan
            val req = OneTimeWorkRequestBuilder<SmsProcessingWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("immediate_sms_scan", ExistingWorkPolicy.REPLACE, req)
            _isScanning.value = true
            delay(4_000)
            _isScanning.value = false
        }
    }

    fun downloadModel() {
        _downloadUi.value = DownloadUiState(isActive = true, isIndeterminate = true)
        val url = appPreferences.modelDownloadUrl.value
        viewModelScope.launch {
            modelDownloader.download(url).collect { progress ->
                when {
                    progress.error != null -> {
                        _downloadUi.value = DownloadUiState(error = progress.error)
                    }
                    progress.isDone -> {
                        _isModelDownloaded.value = true
                        _downloadUi.value = DownloadUiState()
                    }
                    else -> {
                        _downloadUi.value = DownloadUiState(
                            isActive = true,
                            percent = progress.percent,
                            isIndeterminate = progress.isIndeterminate,
                        )
                    }
                }
            }
        }
    }

    fun deleteModel() {
        viewModelScope.launch {
            llamaEngine.release()
            llamaEngine.resetInit()
            modelDownloader.deleteModel()
            _isModelDownloaded.value = false
        }
    }

    fun dismissError() { _downloadUi.value = DownloadUiState() }

    fun onChangePinRequest() { /* navigate to PIN setup */ }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            try {
                val all = transactionRepo.observeAll().first()
                val uri = csvExporter.export(context, all)
                csvExporter.share(context, uri)
            } catch (e: Exception) {
                // silently fail — non-critical feature
            }
        }
    }

    val incomePatterns: StateFlow<List<String>> = appPreferences.incomePatterns
    fun addIncomePattern(pattern: String) = appPreferences.addIncomePattern(pattern)
    fun removeIncomePattern(pattern: String) = appPreferences.removeIncomePattern(pattern)
}
