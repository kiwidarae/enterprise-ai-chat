package com.enterprise.ai.chat.conversation.entity

import org.bson.types.ObjectId
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import org.springframework.data.mongodb.core.index.Indexed
import java.time.LocalDateTime
import java.util.UUID

@Document(collection = "conversations")
data class Conversation(
    @Id
    val id: ObjectId = ObjectId(),

    @Indexed
    val userId: String,

    var title: String = "새 대화",

    val messages: MutableList<Message> = mutableListOf(),

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

enum class MessageRole {
    USER, ASSISTANT, SYSTEM
}
