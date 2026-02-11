package com.enterprise.ai.chat.conversation.dto

import com.enterprise.ai.chat.conversation.entity.Conversation
import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole
import io.swagger.v3.oas.annotations.media.Schema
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
        fun from(conversation: Conversation, messageCount: Int = 0) = ConversationResponse(
            id = conversation.id.toHexString(),
            userId = conversation.userId,
            title = conversation.title,
            messageCount = messageCount,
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
        fun from(conversation: Conversation, messages: List<Message>) = ConversationDetailResponse(
            id = conversation.id.toHexString(),
            userId = conversation.userId,
            title = conversation.title,
            messages = messages.map { MessageResponse.from(it) },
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
            id = message.id.toHexString(),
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
    @Schema(description = "대화 ID (null이면 새 대화 생성)", nullable = true)
    val conversationId: String? = null,
    @Schema(description = "메시지 내용", example = "안녕하세요")
    val content: String
)

data class ChatResponse(
    val conversationId: String,
    val messageId: String,
    val delta: String? = null,
    val done: Boolean = false,
    val title: String? = null  // 첫 대화 완료 시에만 포함
)

// Message Pagination DTOs
data class MessagesPageResponse(
    val messages: List<MessageResponse>,
    val hasMore: Boolean,
    val nextCursor: String? = null
)
