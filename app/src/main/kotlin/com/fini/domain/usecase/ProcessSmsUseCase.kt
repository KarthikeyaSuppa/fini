package com.fini.domain.usecase

import android.util.Log
import com.fini.data.db.dao.SmsLogDao
import com.fini.data.db.entity.SmsLogEntity
import com.fini.data.llm.LlamaEngine
import com.fini.data.preferences.SecurePreferences
import com.fini.data.sms.SmsParser
import com.fini.data.sms.SmsReader
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType
import com.fini.domain.repository.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class ProcessSmsUseCase @Inject constructor(
    private val smsReader: SmsReader,
    private val smsLogDao: SmsLogDao,
    private val transactionRepo: TransactionRepository,
    private val securePrefs: SecurePreferences,
    private val llamaEngine: LlamaEngine,
) {
    suspend fun execute(): ProcessResult = withContext(Dispatchers.IO) {
        val lastTs = securePrefs.getLastSmsTimestamp()
        val startMs = if (lastTs > 0) lastTs else System.currentTimeMillis() - MS_24H

        val rawMessages = smsReader.readSince(startMs)
        Log.d(TAG, "Found ${rawMessages.size} financial SMS since $startMs")

        var processed = 0
        var ambiguous = 0
        val savedTransactions = mutableListOf<Transaction>()

        // Batch throttling: process in groups of 10 with a 2s cooldown for large imports.
        val batches = rawMessages.chunked(BATCH_SIZE)
        batches.forEachIndexed { batchIndex, batch ->
            for (sms in batch) {
                val txn = processSingleSms(
                    logId = sms.id,
                    sender = sms.address,
                    body = sms.body,
                    timestampMs = sms.dateMs,
                )
                if (txn != null) {
                    savedTransactions.add(txn)
                    processed++
                    if (!txn.isVerified) ambiguous++
                }
            }
            if (batchIndex < batches.lastIndex && rawMessages.size > BATCH_SIZE) {
                delay(2_000)
            }
        }

        securePrefs.setLastSmsTimestamp(System.currentTimeMillis())
        Log.d(TAG, "Processed $processed transactions, $ambiguous need review")
        ProcessResult(processed, ambiguous, savedTransactions, rawMessages.size)
    }

    // Called by SmsReceiver for real-time SMS as they arrive.
    suspend fun processSingle(sender: String, body: String, timestampMs: Long) = withContext(Dispatchers.IO) {
        // Use a hash-based Long ID so the same broadcast isn't processed twice.
        val logId = (sender + body.take(64) + timestampMs.toString()).hashCode().toLong()
            .let { if (it < 0) it + Int.MAX_VALUE.toLong() + 1 else it } + 9_000_000_000L
        processSingleSms(logId = logId, sender = sender, body = body, timestampMs = timestampMs)
    }

    // Core per-message parse + dedup + insert logic shared by execute() and processSingle().
    private suspend fun processSingleSms(
        logId: Long,
        sender: String,
        body: String,
        timestampMs: Long,
    ): Transaction? {
        if (smsLogDao.isProcessed(logId)) return null

        val parsed = SmsParser.parse(body)
        if (parsed == null) {
            smsLogDao.markProcessed(SmsLogEntity(logId, System.currentTimeMillis()))
            return null
        }

        var category = "other"
        var isVerified = false

        if ((parsed.confidence >= 0.85f) && (parsed.merchant != null)) {
            category = inferCategoryFromMerchant(parsed.merchant, parsed.type)
            isVerified = category != "other"
        }

        if (!isVerified && llamaEngine.isModelDownloaded) {
            llamaEngine.initialize()
            val result = llamaEngine.categorize(body)
            if (result != null && result.confidence >= 0.75) {
                category = result.category.lowercase()
                isVerified = true
            }
        }

        // Deduplication: check for an existing transaction within ±1% amount and ±5 minutes.
        val similarTxns = transactionRepo.findSimilar(
            amountMin = parsed.amount * 0.99,
            amountMax = parsed.amount * 1.01,
            dateFrom  = timestampMs - 5 * 60_000L,
            dateTo    = timestampMs + 5 * 60_000L,
        )
        if (similarTxns.isNotEmpty()) {
            val existing = similarTxns.first()
            val betterMerchant = parsed.merchant?.takeIf { it.length > 2 && existing.merchant == sender }
                ?: existing.merchant
            val mergedSmsData = buildString {
                existing.additionalSmsData?.let { append(it) }
                if (isNotEmpty()) append(",")
                append("\"${body.replace("\"", "'")}\"")
            }
            transactionRepo.update(existing.copy(
                merchant = betterMerchant,
                balance = parsed.balance ?: existing.balance,
                additionalSmsData = "[${mergedSmsData}]",
            ))
            smsLogDao.markProcessed(SmsLogEntity(logId, System.currentTimeMillis()))
            return null
        }

        val transaction = Transaction(
            id = UUID.randomUUID().toString(),
            amount = parsed.amount,
            type = parsed.type,
            category = category,
            merchant = parsed.merchant ?: sender,
            description = "",
            date = timestampMs,
            source = TransactionSource.SMS,
            smsBody = body,
            isVerified = isVerified,
            balance = parsed.balance,
            rawSmsAddress = sender,
        )

        transactionRepo.add(transaction)
        smsLogDao.markProcessed(SmsLogEntity(logId, System.currentTimeMillis()))
        return transaction
    }

    private fun inferCategoryFromMerchant(merchant: String, type: TransactionType): String {
        val m = merchant.uppercase()
        return when {
            type == TransactionType.CREDIT && (m.contains("SALARY") || m.contains("PAYROLL")) -> "salary"
            m.contains("ZOMATO") || m.contains("SWIGGY") -> "food"
            m.contains("UBER") || m.contains("OLA") || m.contains("RAPIDO") -> "transport"
            m.contains("METRO") || m.contains("IRCTC") -> "transport"
            m.contains("NETFLIX") || m.contains("SPOTIFY") || m.contains("PRIME") || m.contains("HOTSTAR") -> "entertainment"
            m.contains("AMAZON") || m.contains("FLIPKART") || m.contains("MYNTRA") -> "shopping"
            m.contains("ZERODHA") || m.contains("GROWW") || m.contains("UPSTOX") || m.contains("SIP") -> "investment"
            m.contains("ELECTRICITY") || m.contains("BESCOM") || m.contains("TATAPOWER") -> "utilities"
            m.contains("AIRTEL") || m.contains("JIO") || m.contains("BSNL") -> "utilities"
            m.contains("HOSPITAL") || m.contains("CLINIC") || m.contains("PHARMA") || m.contains("MEDICAL") -> "healthcare"
            else -> "other"
        }
    }

    companion object {
        private const val TAG = "ProcessSmsUseCase"
        private const val MS_24H = 86400000L
        private const val BATCH_SIZE = 10
    }
}

data class ProcessResult(
    val totalProcessed: Int,
    val ambiguousCount: Int,
    val transactions: List<Transaction>,
    val smsScanned: Int = 0,
)
