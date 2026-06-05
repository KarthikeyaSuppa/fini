package com.fini.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fini.domain.model.ChatMessage
import com.fini.domain.model.ChatRole

@Entity(
    tableName = "chat_messages",
    foreignKeys = [ForeignKey(
        entity = ChatSessionEntity::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("sessionId")],
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val text: String,
    val timestamp: Long,
) {
    fun toDomain() = ChatMessage(
        id = id,
        role = ChatRole.valueOf(role),
        text = text,
        timestamp = timestamp,
    )

    companion object {
        fun fromDomain(msg: ChatMessage, sessionId: String) = ChatMessageEntity(
            id = msg.id,
            sessionId = sessionId,
            role = msg.role.name,
            text = msg.text,
            timestamp = msg.timestamp,
        )
    }
}
