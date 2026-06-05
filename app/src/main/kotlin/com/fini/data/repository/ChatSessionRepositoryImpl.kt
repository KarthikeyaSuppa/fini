package com.fini.data.repository

import com.fini.data.db.dao.ChatMessageDao
import com.fini.data.db.dao.ChatSessionDao
import com.fini.data.db.entity.ChatMessageEntity
import com.fini.data.db.entity.ChatSessionEntity
import com.fini.domain.model.ChatMessage
import com.fini.domain.model.ChatSession
import com.fini.domain.repository.ChatSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatSessionRepositoryImpl @Inject constructor(
    private val sessionDao: ChatSessionDao,
    private val messageDao: ChatMessageDao,
) : ChatSessionRepository {

    override fun observePastSessions(): Flow<List<ChatSession>> =
        sessionDao.observePastSessions().map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun createSession(session: ChatSession) {
        sessionDao.insert(session.toEntity())
    }

    override suspend fun endSession(sessionId: String, messageCount: Int, title: String) {
        val existing = sessionDao.getById(sessionId) ?: return
        sessionDao.update(existing.copy(
            endedAt = System.currentTimeMillis(),
            messageCount = messageCount,
            title = title,
        ))
    }

    override suspend fun getMessages(sessionId: String): List<ChatMessage> =
        messageDao.getBySession(sessionId).map { it.toDomain() }

    override suspend fun saveMessage(message: ChatMessage, sessionId: String) {
        messageDao.insert(ChatMessageEntity.fromDomain(message, sessionId))
    }

    override suspend fun deleteSession(sessionId: String) {
        sessionDao.deleteById(sessionId)
    }

    override suspend fun deleteAllPast() {
        sessionDao.deleteAllPast()
    }
}

private fun ChatSessionEntity.toDomain() = ChatSession(
    id = id, startedAt = startedAt, endedAt = endedAt,
    messageCount = messageCount, title = title,
)

private fun ChatSession.toEntity() = ChatSessionEntity(
    id = id, startedAt = startedAt, endedAt = endedAt,
    messageCount = messageCount, title = title,
)
