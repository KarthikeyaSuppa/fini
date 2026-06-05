package com.fini.domain.model

data class ChatSession(
    val id: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val messageCount: Int = 0,
    val title: String = "",
)
