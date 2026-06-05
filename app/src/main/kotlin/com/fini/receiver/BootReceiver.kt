package com.fini.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fini.data.preferences.AppPreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var appPreferences: AppPreferences

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val (h, m) = appPreferences.scanTime.value
            AlarmScheduler.scheduleNext(context, h, m)
        }
    }
}
