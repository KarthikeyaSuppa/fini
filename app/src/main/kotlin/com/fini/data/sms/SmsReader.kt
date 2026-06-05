package com.fini.data.sms

import android.content.Context
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RawSms(
    val id: Long,
    val address: String,
    val body: String,
    val dateMs: Long,
)

class SmsReader(private val context: Context) {

    suspend fun readSince(startMs: Long): List<RawSms> = withContext(Dispatchers.IO) {
        val results = mutableListOf<RawSms>()
        val uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(startMs.toString())
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
            ?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

                while (cursor.moveToNext()) {
                    val address = cursor.getString(addrIdx) ?: continue
                    if (!SenderWhitelist.isFinancialSender(address)) continue
                    results.add(
                        RawSms(
                            id = cursor.getLong(idIdx),
                            address = address,
                            body = cursor.getString(bodyIdx) ?: continue,
                            dateMs = cursor.getLong(dateIdx),
                        )
                    )
                }
            }
        results
    }
}
