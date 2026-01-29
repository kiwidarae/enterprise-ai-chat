package com.enterprise.ai.chat.conversation.service

import com.enterprise.ai.chat.agent.client.AgentClient
import com.enterprise.ai.chat.conversation.dto.*
import com.enterprise.ai.chat.conversation.entity.Conversation
import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole
import com.enterprise.ai.chat.conversation.repository.ConversationRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.bson.types.ObjectId
import org.springframework.data.mongodb.core.ReactiveMongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@Service
class ConversationService(
    private val conversationRepository: ConversationRepository,
    private val mongoTemplate: ReactiveMongoTemplate,
    private val agentClient: AgentClient,
    private val objectMapper: ObjectMapper
) {

    fun getConversations(userId: String): Flux<ConversationResponse> {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId)
            .map { ConversationResponse.from(it) }
    }

    fun getConversation(id: String, userId: String): Mono<ConversationDetailResponse> {
        return findByIdAndUserId(id, userId)
            .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: $id")))
            .map { ConversationDetailResponse.from(it) }
    }

    fun updateTitle(id: String, userId: String, request: UpdateTitleRequest): Mono<ConversationResponse> {
        return findByIdAndUserId(id, userId)
            .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: $id")))
            .flatMap { conversation ->
                conversation.title = request.title
                conversation.updatedAt = LocalDateTime.now()
                conversationRepository.save(conversation)
            }
            .map { ConversationResponse.from(it) }
    }

    fun deleteConversation(id: String, userId: String): Mono<Void> {
        return if (ObjectId.isValid(id)) {
            val query = Query.query(
                Criteria.where("_id").`is`(ObjectId(id))
                    .and("userId").`is`(userId)
            )
            mongoTemplate.remove(query, Conversation::class.java).then()
        } else {
            Mono.empty()
        }
    }

    fun chat(userId: String, request: ChatRequest): Flux<ChatResponse> {
        // conversationId가 있으면 기존 대화, 없으면 새 대화 생성
        val conversationMono: Mono<Conversation> = if (request.conversationId != null) {
            findByIdAndUserId(request.conversationId, userId)
                .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: ${request.conversationId}")))
        } else {
            Mono.just(Conversation(userId = userId, title = "새 대화"))
        }

        return conversationMono.flatMapMany { conversation ->
            // 사용자 메시지 추가
            val userMessage = Message(
                role = MessageRole.USER,
                content = request.content
            )
            conversation.messages.add(userMessage)
            conversation.updatedAt = LocalDateTime.now()

            // 첫 메시지면 제목 자동 생성
            if (conversation.messages.size == 1) {
                conversation.title = request.content.take(30) + if (request.content.length > 30) "..." else ""
            }

            val responseBuilder = StringBuilder()
            val assistantMessageId = ObjectId().toHexString()

            // 대화 저장 후 Agent에 스트리밍 요청
            conversationRepository.save(conversation)
                .flatMapMany { savedConversation ->
                    val conversationId = savedConversation.id.toHexString()

                    agentClient.chatStream(savedConversation.messages)
                        .map { chunk ->
                            try {
                                val parsed = objectMapper.readTree(chunk)
                                val delta = parsed.get("delta")?.asText() ?: ""
                                responseBuilder.append(delta)
                                ChatResponse(
                                    conversationId = conversationId,
                                    messageId = assistantMessageId,
                                    delta = delta,
                                    done = false
                                )
                            } catch (e: Exception) {
                                ChatResponse(
                                    conversationId = conversationId,
                                    messageId = assistantMessageId,
                                    delta = "",
                                    done = false
                                )
                            }
                        }
                        .concatWith(
                            Mono.defer {
                                // 완료 시 어시스턴트 메시지 저장
                                if (responseBuilder.isNotEmpty()) {
                                    val assistantMessage = Message(
                                        id = assistantMessageId,
                                        role = MessageRole.ASSISTANT,
                                        content = responseBuilder.toString()
                                    )
                                    savedConversation.messages.add(assistantMessage)
                                    savedConversation.updatedAt = LocalDateTime.now()
                                    conversationRepository.save(savedConversation)
                                        .map {
                                            ChatResponse(
                                                conversationId = conversationId,
                                                messageId = assistantMessageId,
                                                delta = "",
                                                done = true
                                            )
                                        }
                                } else {
                                    Mono.just(
                                        ChatResponse(
                                            conversationId = conversationId,
                                            messageId = assistantMessageId,
                                            delta = "",
                                            done = true
                                        )
                                    )
                                }
                            }
                        )
                }
        }
    }

    // MongoTemplate을 사용한 조회
    private fun findByIdAndUserId(id: String, userId: String): Mono<Conversation> {
        return if (ObjectId.isValid(id)) {
            val query = Query.query(
                Criteria.where("_id").`is`(ObjectId(id))
                    .and("userId").`is`(userId)
            )
            mongoTemplate.findOne(query, Conversation::class.java)
        } else {
            Mono.empty()
        }
    }
}
