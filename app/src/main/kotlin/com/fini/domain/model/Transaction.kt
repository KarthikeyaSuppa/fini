package com.fini.domain.model

import java.util.UUID

enum class TransactionType { DEBIT, CREDIT }
enum class TransactionSource { SMS, MANUAL }

data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val merchant: String,
    val description: String = "",
    val date: Long,
    val source: TransactionSource,
    val smsBody: String? = null,
    val isVerified: Boolean = true,
    val balance: Double? = null,
    val rawSmsAddress: String? = null,
    val color: Int? = null,
    // v7: stores JSON array of extra SMS bodies when duplicate messages are merged
    val additionalSmsData: String? = null,
    // v7: platform name when category is "investment" (Groww, Zerodha, etc.)
    val investmentPlatform: String = "",
)
