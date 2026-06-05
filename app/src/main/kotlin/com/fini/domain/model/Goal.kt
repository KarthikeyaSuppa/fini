package com.fini.domain.model

data class Goal(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val targetDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val progress: Float
        get() = if (targetAmount > 0) (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f

    val isComplete: Boolean get() = savedAmount >= targetAmount && targetAmount > 0
}
