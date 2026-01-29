package com.enterprise.ai.chat.conversation.repository

import com.enterprise.ai.chat.conversation.entity.Conversation
import org.bson.types.ObjectId
import org.springframework.data.mongodb.repository.ReactiveMongoRepository
import org.springframework.stereotype.Repository
import reactor.core.publisher.Flux

@Repository
interface ConversationRepository : ReactiveMongoRepository<Conversation, ObjectId> {
    fun findByUserIdOrderByUpdatedAtDesc(userId: String): Flux<Conversation>
}
