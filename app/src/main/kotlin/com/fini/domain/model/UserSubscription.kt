package com.fini.domain.model

import java.util.UUID

data class UserSubscription(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val amount: Double,
    val category: String = "other",
    val billingCycle: String = "monthly",  // monthly, weekly, yearly
    val nextDueDate: Long,
    val linkedTransactionId: String = "",
    val colorHex: String = "#607D8B",
)
