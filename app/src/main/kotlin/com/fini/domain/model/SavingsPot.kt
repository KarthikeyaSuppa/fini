package com.fini.domain.model

import java.util.UUID

enum class SavingsPotStatus { ACTIVE, RELEASED, SPENT }

data class SavingsPot(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val amount: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val status: SavingsPotStatus = SavingsPotStatus.ACTIVE,
    val resolvedAt: Long? = null,
)
