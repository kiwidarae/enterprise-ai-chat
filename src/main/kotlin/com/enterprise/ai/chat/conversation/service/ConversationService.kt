package com.enterprise.ai.chat.conversation.service

import com.enterprise.ai.chat.conversation.client.AgentClient
import com.enterprise.ai.chat.conversation.dto.*
import com.enterprise.ai.chat.conversation.entity.Conversation
import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole
import com.enterprise.ai.chat.conversation.repository.ConversationRepository
import com.enterprise.ai.chat.conversation.repository.MessageRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.bson.types.ObjectId
import org.springframework.data.domain.PageRequest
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
    private val messageRepository: MessageRepository,
    private val mongoTemplate: ReactiveMongoTemplate,
    private val agentClient: AgentClient,
    private val objectMapper: ObjectMapper
) {
    private val log = org.slf4j.LoggerFactory.getLogger(ConversationService::class.java)

    fun getConversations(userId: String): Flux<ConversationResponse> {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId)
            .flatMapSequential { conversation ->
                messageRepository.countByConversationId(conversation.id)
                    .map { count -> ConversationResponse.from(conversation, count.toInt()) }
            }
    }

    fun getConversation(id: String, userId: String): Mono<ConversationDetailResponse> {
        return findByIdAndUserId(id, userId)
            .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: $id")))
            .flatMap { conversation ->
                messageRepository.findByConversationIdOrderByCreatedAtAsc(conversation.id)
                    .collectList()
                    .map { messages -> ConversationDetailResponse.from(conversation, messages) }
            }
    }

    fun updateTitle(id: String, userId: String, request: UpdateTitleRequest): Mono<ConversationResponse> {
        return findByIdAndUserId(id, userId)
            .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: $id")))
            .flatMap { conversation ->
                conversation.title = request.title
                conversation.updatedAt = LocalDateTime.now()
                conversationRepository.save(conversation)
            }
            .flatMap { conversation ->
                messageRepository.countByConversationId(conversation.id)
                    .map { count -> ConversationResponse.from(conversation, count.toInt()) }
            }
    }

    fun deleteConversation(id: String, userId: String): Mono<Void> {
        return if (ObjectId.isValid(id)) {
            val objectId = ObjectId(id)
            findByIdAndUserId(id, userId)
                .flatMap { conversation ->
                    messageRepository.deleteByConversationId(conversation.id)
                        .then(conversationRepository.delete(conversation))
                }
        } else {
            Mono.empty()
        }
    }

    fun chat(userId: String, request: ChatRequest): Flux<ChatResponse> {
        val isNewConversation = request.conversationId.isNullOrBlank()
        log.info("[Chat] isNewConversation={}, conversationId={}", isNewConversation, request.conversationId)

        val conversationMono: Mono<Conversation> = if (!isNewConversation) {
            findByIdAndUserId(request.conversationId!!, userId)
                .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: ${request.conversationId}")))
        } else {
            conversationRepository.save(Conversation(userId = userId, title = "새 대화"))
        }

        return conversationMono.flatMapMany { conversation ->
            val conversationId = conversation.id

            // 사용자 메시지 저장
            val userMessage = Message(
                conversationId = conversationId,
                role = MessageRole.USER,
                content = request.content
            )

            messageRepository.save(userMessage)
                .flatMapMany { savedUserMessage ->
                    // 기존 메시지들 조회
                    messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId)
                        .collectList()
                        .flatMapMany { allMessages ->
                            val responseBuilder = StringBuilder()
                            val assistantMessageId = ObjectId()

                            agentClient.chatStream(allMessages)
                                .map { chunk ->
                                    try {
                                        val parsed = objectMapper.readTree(chunk)
                                        val delta = parsed.get("delta")?.asText() ?: ""
                                        responseBuilder.append(delta)
                                        ChatResponse(
                                            conversationId = conversationId.toHexString(),
                                            messageId = assistantMessageId.toHexString(),
                                            delta = delta,
                                            done = false
                                        )
                                    } catch (e: Exception) {
                                        ChatResponse(
                                            conversationId = conversationId.toHexString(),
                                            messageId = assistantMessageId.toHexString(),
                                            delta = "",
                                            done = false
                                        )
                                    }
                                }
                                .concatWith(
                                    Mono.defer {
                                        // 어시스턴트 메시지 저장
                                        val assistantMessage = Message(
                                            id = assistantMessageId,
                                            conversationId = conversationId,
                                            role = MessageRole.ASSISTANT,
                                            content = responseBuilder.toString()
                                        )

                                        messageRepository.save(assistantMessage)
                                            .flatMap { savedAssistantMessage ->
                                                // conversation updatedAt 갱신
                                                conversation.updatedAt = LocalDateTime.now()

                                                if (isNewConversation) {
                                                    // 새 대화면 title 생성
                                                    log.info("[Chat] Generating title for new conversation")
                                                    messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId)
                                                        .collectList()
                                                        .doOnNext { msgs -> log.info("[Chat] Messages for title: {}", msgs.size) }
                                                        .flatMap { msgs ->
                                                            agentClient.generateTitle(msgs)
                                                                .flatMap { title ->
                                                                    conversation.title = title
                                                                    conversationRepository.save(conversation)
                                                                        .map {
                                                                            ChatResponse(
                                                                                conversationId = conversationId.toHexString(),
                                                                                messageId = assistantMessageId.toHexString(),
                                                                                delta = "",
                                                                                done = true,
                                                                                title = title
                                                                            )
                                                                        }
                                                                }
                                                        }
                                                } else {
                                                    conversationRepository.save(conversation)
                                                        .map {
                                                            ChatResponse(
                                                                conversationId = conversationId.toHexString(),
                                                                messageId = assistantMessageId.toHexString(),
                                                                delta = "",
                                                                done = true
                                                            )
                                                        }
                                                }
                                            }
                                    }
                                )
                        }
                }
        }
    }

    fun getMessages(
        conversationId: String,
        userId: String,
        before: String? = null,
        around: String? = null,
        limit: Int = 20
    ): Mono<MessagesPageResponse> {
        return findByIdAndUserId(conversationId, userId)
            .switchIfEmpty(Mono.error(NoSuchElementException("Conversation not found: $conversationId")))
            .flatMap { conversation ->
                val effectiveLimit = limit.coerceIn(1, 100)
                val convId = conversation.id

                when {
                    // around: 특정 메시지 기준 앞뒤로 로드
                    around != null && ObjectId.isValid(around) -> {
                        messageRepository.findById(ObjectId(around))
                            .flatMap { targetMessage ->
                                if (targetMessage.conversationId != convId) {
                                    getRecentMessages(convId, effectiveLimit)
                                } else {
                                    getMessagesAround(convId, targetMessage, effectiveLimit)
                                }
                            }
                            .switchIfEmpty(getRecentMessages(convId, effectiveLimit))
                    }
                    // before: 특정 메시지 이전 것들 로드
                    before != null && ObjectId.isValid(before) -> {
                        messageRepository.findById(ObjectId(before))
                            .flatMap { cursorMessage ->
                                if (cursorMessage.conversationId != convId) {
                                    Mono.just(MessagesPageResponse(emptyList(), false, null))
                                } else {
                                    getMessagesBefore(convId, cursorMessage, effectiveLimit)
                                }
                            }
                            .switchIfEmpty(Mono.just(MessagesPageResponse(emptyList(), false, null)))
                    }
                    // 기본: 최근 메시지 로드
                    else -> getRecentMessages(convId, effectiveLimit)
                }
            }
    }

    private fun getRecentMessages(conversationId: ObjectId, limit: Int): Mono<MessagesPageResponse> {
        return messageRepository.findByConversationIdOrderByCreatedAtDesc(conversationId, PageRequest.of(0, limit + 1))
            .collectList()
            .map { messages ->
                val hasMore = messages.size > limit
                val resultMessages = messages.take(limit).reversed()
                MessagesPageResponse(
                    messages = resultMessages.map { MessageResponse.from(it) },
                    hasMore = hasMore,
                    nextCursor = if (hasMore) resultMessages.firstOrNull()?.id?.toHexString() else null
                )
            }
    }

    private fun getMessagesBefore(conversationId: ObjectId, cursor: Message, limit: Int): Mono<MessagesPageResponse> {
        return messageRepository.findByConversationIdAndCreatedAtLessThanOrderByCreatedAtDesc(
            conversationId, cursor.createdAt, PageRequest.of(0, limit + 1)
        ).collectList()
            .map { messages ->
                val hasMore = messages.size > limit
                val resultMessages = messages.take(limit).reversed()
                MessagesPageResponse(
                    messages = resultMessages.map { MessageResponse.from(it) },
                    hasMore = hasMore,
                    nextCursor = if (hasMore) resultMessages.firstOrNull()?.id?.toHexString() else null
                )
            }
    }

    private fun getMessagesAround(conversationId: ObjectId, target: Message, limit: Int): Mono<MessagesPageResponse> {
        val half = limit / 2

        // target 이전 메시지
        val beforeMono = messageRepository.findByConversationIdAndCreatedAtLessThanOrderByCreatedAtDesc(
            conversationId, target.createdAt, PageRequest.of(0, half)
        ).collectList()

        // target 이후 메시지 (target 포함)
        val afterQuery = Query.query(
            Criteria.where("conversationId").`is`(conversationId)
                .and("createdAt").gte(target.createdAt)
        ).limit(limit - half + 1)

        val afterMono = mongoTemplate.find(afterQuery, Message::class.java).collectList()

        return Mono.zip(beforeMono, afterMono)
            .map { tuple ->
                val beforeMessages = tuple.t1.reversed()
                val afterMessages = tuple.t2
                val allMessages = beforeMessages + afterMessages

                val hasMore = beforeMessages.size >= half
                MessagesPageResponse(
                    messages = allMessages.take(limit).map { MessageResponse.from(it) },
                    hasMore = hasMore,
                    nextCursor = if (hasMore) allMessages.firstOrNull()?.id?.toHexString() else null
                )
            }
    }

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
