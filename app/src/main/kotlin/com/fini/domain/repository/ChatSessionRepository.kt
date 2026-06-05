package com.fini.domain.repository

import com.fini.domain.model.ChatMessage
import com.fini.domain.model.ChatSession
import kotlinx.coroutines.flow.Flow

interface ChatSessionRepository {
    fun observePastSessions(): Flow<List<ChatSession>>
    suspend fun createSession(session: ChatSession)
    suspend fun endSession(sessionId: String, messageCount: Int, title: String)
    suspend fun getMessages(sessionId: String): List<ChatMessage>
    suspend fun saveMessage(message: ChatMessage, sessionId: String)
    suspend fun deleteSession(sessionId: String)
    suspend fun deleteAllPast()
}
