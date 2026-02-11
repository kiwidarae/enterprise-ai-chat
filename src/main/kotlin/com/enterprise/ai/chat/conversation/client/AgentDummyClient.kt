package com.enterprise.ai.chat.conversation.client

import com.enterprise.ai.chat.conversation.entity.Message
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Duration

class AgentDummyClient : AgentClient {

    override fun chatStream(messages: List<Message>): Flux<String> {
        val chunks = listOf(
            """{"delta":"더미 "}""",
            """{"delta":"응답 "}""",
            """{"delta":"메시지입니다."}"""
        )
        return Flux.fromIterable(chunks)
            .delayElements(Duration.ofMillis(500))
    }

    override fun generateTitle(messages: List<Message>): Mono<String> {
        return Mono.just("더미 대화")
    }
}
