package com.enterprise.ai.chat.agent.client

import com.enterprise.ai.chat.conversation.entity.Message
import com.enterprise.ai.chat.conversation.entity.MessageRole
import org.springframework.http.MediaType
import org.springframework.http.codec.ServerSentEvent
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.core.ParameterizedTypeReference
import reactor.core.publisher.Flux

@Component
class AgentClient(
    private val agentWebClient: WebClient
) {

    data class AgentMessage(
        val role: String,
        val content: String
    )

    data class AgentChatRequest(
        val messages: List<AgentMessage>,
        val stream: Boolean = true
    )

    fun chatStream(messages: List<Message>): Flux<String> {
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

        return agentWebClient.post()
            .uri("/api/v1/chat/stream")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .bodyValue(request)
            .retrieve()
            .bodyToFlux(object : ParameterizedTypeReference<ServerSentEvent<String>>() {})
            .flatMap { event ->
                val data = event.data()
                if (!data.isNullOrEmpty()) Flux.just(data) else Flux.empty()
            }
    }
}
