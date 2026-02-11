package com.enterprise.ai.chat.conversation.entity

import org.bson.types.ObjectId
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import org.springframework.data.mongodb.core.index.Indexed
import java.time.LocalDateTime

@Document(collection = "conversations")
data class Conversation(
    @Id
    val id: ObjectId = ObjectId(),

    @Indexed
    val userId: String,

    var title: String = "새 대화",

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)

@Document(collection = "messages")
data class Message(
    @Id
    val id: ObjectId = ObjectId(),

    @Indexed
    val conversationId: ObjectId,

    val role: MessageRole,

    val content: String,

    val createdAt: LocalDateTime = LocalDateTime.now()
)

enum class MessageRole {
    USER, ASSISTANT, SYSTEM
}
