package com.enterprise.ai.chat.conversation.repository

import com.enterprise.ai.chat.conversation.entity.Message
import org.bson.types.ObjectId
import org.springframework.data.domain.Pageable
import org.springframework.data.mongodb.repository.ReactiveMongoRepository
import org.springframework.stereotype.Repository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@Repository
interface MessageRepository : ReactiveMongoRepository<Message, ObjectId> {
    fun findByConversationIdOrderByCreatedAtAsc(conversationId: ObjectId): Flux<Message>

    fun findByConversationIdOrderByCreatedAtDesc(conversationId: ObjectId, pageable: Pageable): Flux<Message>

    fun countByConversationId(conversationId: ObjectId): Mono<Long>

    fun deleteByConversationId(conversationId: ObjectId): Mono<Void>

    // 커서 기반 페이지네이션용
    fun findByConversationIdAndCreatedAtLessThanOrderByCreatedAtDesc(
        conversationId: ObjectId,
        createdAt: java.time.LocalDateTime,
        pageable: Pageable
    ): Flux<Message>
}
