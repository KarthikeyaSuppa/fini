package com.fini.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.fini.data.sms.SenderWhitelist
import com.fini.domain.usecase.ProcessSmsUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject
    lateinit var processSmsUseCase: ProcessSmsUseCase

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return

        val financial = messages.filter { SenderWhitelist.isFinancialSender(it.originatingAddress ?: "") }
        if (financial.isEmpty()) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                financial.forEach { sms ->
                    processSmsUseCase.processSingle(
                        sender = sms.originatingAddress ?: "",
                        body = sms.messageBody ?: "",
                        timestampMs = sms.timestampMillis,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
