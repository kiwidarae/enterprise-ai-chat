package com.enterprise.ai.chat.conversation.client

import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.codec.ServerSentEvent
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.core.ParameterizedTypeReference
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

class AgentStableClient(
    private val agentWebClient: WebClient
) : AgentClient {
    private val log = LoggerFactory.getLogger(AgentStableClient::class.java)

    data class AgentMessage(
        val role: String,
        val content: String
    )

    data class AgentChatRequest(
        val messages: List<AgentMessage>,
        val stream: Boolean = true
    )

    data class TitleRequest(
        val messages: List<AgentMessage>
    )

    data class TitleResponse(
        val title: String
    )

    override fun chatStream(messages: List<Message>): Flux<String> {
        val agentMessages = messages.map { msg ->
            AgentMessage(
                role = when (msg.role) {
                    MessageRole.USER -> "user"
                    MessageRole.ASSISTANT -> "assistant"
                    MessageRole.SYSTEM -> "system"
                },
                content = msg.content
            )
        }

        val request = AgentChatRequest(messages = agentMessages, stream = true)
        log.info("[Stream] Request to agent: messages={}", agentMessages.size)

        return agentWebClient
            .post()
            .uri("/api/v1/chat/stream")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .bodyValue(request)
            .retrieve()
            .bodyToFlux(object : ParameterizedTypeReference<ServerSentEvent<String>>() {})
            .doOnSubscribe { log.info("[Stream] Subscribed to agent stream") }
            .doOnNext { event -> log.debug("[Stream] SSE event: id={}, event={}, data={}", event.id(), event.event(), event.data()) }
            .flatMap { event ->
                val data = event.data()
                if (!data.isNullOrEmpty()) {
                    log.info("[Stream] Received chunk: {}", data)
                    Flux.just(data)
                } else {
                    log.debug("[Stream] Empty data, skipping")
                    Flux.empty()
                }
            }
            .doOnComplete { log.info("[Stream] Stream completed") }
            .doOnError { e -> log.error("[Stream] Stream error: {}", e.message, e) }
    }

    override fun generateTitle(messages: List<Message>): Mono<String> {
        val agentMessages = messages.map { msg ->
            AgentMessage(
                role = when (msg.role) {
                    MessageRole.USER -> "user"
                    MessageRole.ASSISTANT -> "assistant"
                    MessageRole.SYSTEM -> "system"
                },
                content = msg.content
            )
        }

        val request = TitleRequest(messages = agentMessages)
        log.info("[Title] Request to agent: messages={}", agentMessages.size)

        return agentWebClient.post()
            .uri("/api/v1/chat/title")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .retrieve()
            .bodyToMono(TitleResponse::class.java)
            .doOnNext { response -> log.info("[Title] Response: {}", response) }
            .map { it.title }
            .doOnSuccess { title -> log.info("[Title] Generated title: {}", title) }
            .doOnError { e -> log.error("[Title] Error: {}", e.message, e) }
            .onErrorReturn("새 대화")
    }
}
