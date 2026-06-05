package com.fini.domain.model

data class LendRecord(
    val id: String,
    val friendName: String,
    val description: String,
    val amount: Double,
    val date: Long,
    val reminderDate: Long?,
    val isRepaid: Boolean,
    val repaidAmount: Double,
    val referenceId: String,
    val notes: String,
    // v7: lifecycle fields
    val isOnline: Boolean = false,
    val linkedTransactionId: String = "",  // DEBIT txn when lent online
    val repaidTransactionId: String = "",  // CREDIT txn when repaid online
    val repaidDate: Long? = null,
    val repaidOnline: Boolean = false,
)
