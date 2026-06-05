package com.fini.presentation.main

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.fini.data.llm.LlamaEngine
import com.fini.data.preferences.AppPreferences
import com.fini.data.preferences.ThemeMode
import com.fini.receiver.AlarmScheduler
import com.fini.worker.SmsProcessingWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val llamaEngine: LlamaEngine,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = appPreferences.themeMode

    init {
        // Pre-warm the LLM as soon as the app loads so it's ready by the time
        // the user navigates to Chat. The engine's mutex prevents double-init.
        viewModelScope.launch {
            llamaEngine.initialize()
            if (llamaEngine.isReady) llamaEngine.runWarmupTest()
        }
    }

    /** Schedule the daily SMS scan alarm on every app launch (not only at PIN setup). */
    fun ensureSmsAlarmScheduled(context: Context) {
        val (hour, minute) = appPreferences.scanTime.value
        AlarmScheduler.scheduleNext(context.applicationContext, hour, minute)
    }

    /** Enqueue a one-off SMS scan (e.g. right after READ_SMS is granted, or on entry). */
    fun runSmsScan(context: Context) {
        val req = OneTimeWorkRequestBuilder<SmsProcessingWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork("sms_scan_on_entry", ExistingWorkPolicy.KEEP, req)
    }
}
