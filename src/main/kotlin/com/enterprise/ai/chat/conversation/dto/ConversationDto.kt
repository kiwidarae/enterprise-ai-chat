package com.enterprise.ai.chat.conversation.dto

import com.enterprise.ai.chat.conversation.entity.Conversation
import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole
import java.time.LocalDateTime

// Response DTOs
data class ConversationResponse(
    val id: String,
    val userId: String,
    val title: String,
    val messageCount: Int,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(conversation: Conversation) = ConversationResponse(
            id = conversation.id.toHexString(),
            userId = conversation.userId,
            title = conversation.title,
            messageCount = conversation.messages.size,
            createdAt = conversation.createdAt,
            updatedAt = conversation.updatedAt
        )
    }
}

data class ConversationDetailResponse(
    val id: String,
    val userId: String,
    val title: String,
    val messages: List<MessageResponse>,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    companion object {
        fun from(conversation: Conversation) = ConversationDetailResponse(
            id = conversation.id.toHexString(),
            userId = conversation.userId,
            title = conversation.title,
            messages = conversation.messages.map { MessageResponse.from(it) },
            createdAt = conversation.createdAt,
            updatedAt = conversation.updatedAt
        )
    }
}

data class MessageResponse(
    val id: String,
    val role: MessageRole,
    val content: String,
    val createdAt: LocalDateTime
) {
    companion object {
        fun from(message: Message) = MessageResponse(
            id = message.id,
            role = message.role,
            content = message.content,
            createdAt = message.createdAt
        )
    }
}

// Request DTOs
data class UpdateTitleRequest(
    val title: String
)

// Chat API DTOs (ChatGPT/Claude style)
data class ChatRequest(
    val conversationId: String? = null,  // null이면 새 대화 생성
    val content: String
)

data class ChatResponse(
    val conversationId: String,
    val messageId: String,
    val delta: String? = null,
    val done: Boolean = false
)
