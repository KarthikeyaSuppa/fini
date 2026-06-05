package com.fini.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.fini.data.preferences.AppPreferences
import com.fini.worker.SmsProcessingWorker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var appPreferences: AppPreferences

    override fun onReceive(context: Context, intent: Intent) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<SmsProcessingWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            SmsProcessingWorker.WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
        // Reschedule for the same time tomorrow
        val (h, m) = appPreferences.scanTime.value
        AlarmScheduler.scheduleNext(context, h, m)
    }
}
