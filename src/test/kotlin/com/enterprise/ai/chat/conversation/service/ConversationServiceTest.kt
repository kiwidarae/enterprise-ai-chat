package com.enterprise.ai.chat.conversation.service

import com.enterprise.ai.chat.conversation.client.AgentClient
import com.enterprise.ai.chat.conversation.dto.ConversationResponse
import com.enterprise.ai.chat.conversation.entity.Conversation
import com.enterprise.ai.chat.conversation.repository.ConversationRepository
import com.enterprise.ai.chat.conversation.repository.MessageRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.bson.types.ObjectId
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.any
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.data.mongodb.core.ReactiveMongoTemplate
import org.springframework.data.mongodb.core.query.Query
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import reactor.test.StepVerifier
import java.time.LocalDateTime
import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole

@ExtendWith(MockitoExtension::class)
class ConversationServiceTest {

    @Mock
    private lateinit var conversationRepository: ConversationRepository

    @Mock
    private lateinit var messageRepository: MessageRepository

    @Mock
    private lateinit var mongoTemplate: ReactiveMongoTemplate

    @Mock
    private lateinit var agentClient: AgentClient

    private lateinit var objectMapper: ObjectMapper

    private lateinit var conversationService: ConversationService

    @BeforeEach
    fun setUp() {
        objectMapper = ObjectMapper()
        conversationService = ConversationService(
            conversationRepository,
            messageRepository,
            mongoTemplate,
            agentClient,
            objectMapper
        )
    }

    @Test
    fun `getConversations should return user conversations`() {
        // Given
        val userId = "user123"
        val conversationId = ObjectId()
        val conversation = Conversation(
            id = conversationId,
            userId = userId,
            title = "Test Conversation",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId))
            .thenReturn(Flux.just(conversation))
        `when`(messageRepository.countByConversationId(conversationId))
            .thenReturn(Mono.just(5L))

        // When
        val result = conversationService.getConversations(userId)

        // Then
        StepVerifier.create(result)
            .expectNextMatches { response ->
                response.id == conversationId.toHexString() &&
                response.title == "Test Conversation" &&
                response.messageCount == 5
            }
            .verifyComplete()
    }

    @Test
    fun `getConversations should return empty list when no conversations exist`() {
        // Given
        val userId = "user123"

        `when`(conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId))
            .thenReturn(Flux.empty())

        // When
        val result = conversationService.getConversations(userId)

        // Then
        StepVerifier.create(result)
            .verifyComplete()
    }

    @Test
    fun `getConversations should return conversations ordered by updatedAt desc`() {
        // Given
        val userId = "user123"
        val now = LocalDateTime.now()

        val oldConversation = Conversation(
            id = ObjectId(),
            userId = userId,
            title = "Old Conversation",
            createdAt = now.minusDays(2),
            updatedAt = now.minusDays(1)
        )
        val newConversation = Conversation(
            id = ObjectId(),
            userId = userId,
            title = "New Conversation",
            createdAt = now.minusDays(1),
            updatedAt = now
        )

        // Repository returns in descending order (newest first)
        `when`(conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId))
            .thenReturn(Flux.just(newConversation, oldConversation))
        `when`(messageRepository.countByConversationId(newConversation.id))
            .thenReturn(Mono.just(3L))
        `when`(messageRepository.countByConversationId(oldConversation.id))
            .thenReturn(Mono.just(5L))

        // When
        val result = conversationService.getConversations(userId)

        // Then
        StepVerifier.create(result)
            .expectNextMatches { it.title == "New Conversation" }
            .expectNextMatches { it.title == "Old Conversation" }
            .verifyComplete()
    }

    @Test
    fun `getConversations should include message count for each conversation`() {
        // Given
        val userId = "user123"
        val conversationId = ObjectId()
        val conversation = Conversation(
            id = conversationId,
            userId = userId,
            title = "Test Conversation",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId))
            .thenReturn(Flux.just(conversation))
        `when`(messageRepository.countByConversationId(conversationId))
            .thenReturn(Mono.just(10L))

        // When
        val result = conversationService.getConversations(userId)

        // Then
        StepVerifier.create(result)
            .expectNextMatches { response ->
                response.messageCount == 10
            }
            .verifyComplete()
    }

    // ========== getConversation Tests ==========

    @Test
    fun `getConversation should return conversation detail by id`() {
        // Given
        val userId = "user123"
        val conversationId = ObjectId()
        val conversation = Conversation(
            id = conversationId,
            userId = userId,
            title = "Test Conversation",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(mongoTemplate.findOne(any(Query::class.java), any<Class<Conversation>>()))
            .thenReturn(Mono.just(conversation))
        `when`(messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId))
            .thenReturn(Flux.empty())

        // When
        val result = conversationService.getConversation(conversationId.toHexString(), userId)

        // Then
        StepVerifier.create(result)
            .expectNextMatches { response ->
                response.id == conversationId.toHexString() &&
                response.title == "Test Conversation" &&
                response.userId == userId
            }
            .verifyComplete()
    }

    @Test
    fun `getConversation should return messages list`() {
        // Given
        val userId = "user123"
        val conversationId = ObjectId()
        val conversation = Conversation(
            id = conversationId,
            userId = userId,
            title = "Test Conversation",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        val message1 = Message(
            id = ObjectId(),
            conversationId = conversationId,
            role = MessageRole.USER,
            content = "Hello",
            createdAt = LocalDateTime.now()
        )
        val message2 = Message(
            id = ObjectId(),
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "Hi there!",
            createdAt = LocalDateTime.now()
        )

        `when`(mongoTemplate.findOne(any(Query::class.java), any<Class<Conversation>>()))
            .thenReturn(Mono.just(conversation))
        `when`(messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId))
            .thenReturn(Flux.just(message1, message2))

        // When
        val result = conversationService.getConversation(conversationId.toHexString(), userId)

        // Then
        StepVerifier.create(result)
            .expectNextMatches { response ->
                response.messages.size == 2 &&
                response.messages[0].content == "Hello" &&
                response.messages[1].content == "Hi there!"
            }
            .verifyComplete()
    }
}
