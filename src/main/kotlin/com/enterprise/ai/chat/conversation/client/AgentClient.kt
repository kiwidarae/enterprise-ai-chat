package com.enterprise.ai.chat.conversation.client

import com.enterprise.ai.chat.conversation.entity.Message
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

interface AgentClient {
    fun chatStream(messages: List<Message>): Flux<String>
    fun generateTitle(messages: List<Message>): Mono<String>
}
