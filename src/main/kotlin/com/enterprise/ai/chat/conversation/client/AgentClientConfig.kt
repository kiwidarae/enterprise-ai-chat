package com.enterprise.ai.chat.conversation.client

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.reactive.function.client.WebClient

@Configuration
class AgentClientConfig {
    private val log = LoggerFactory.getLogger(AgentClientConfig::class.java)

    @Bean
    fun agentClient(
        @Value("\${agent.use-dummy:false}") useDummy: Boolean,
        agentWebClient: WebClient
    ): AgentClient {
        val client = if (useDummy) AgentDummyClient() else AgentStableClient(agentWebClient)
        log.info("AgentClient initialized: {} (use-dummy={})", client::class.simpleName, useDummy)
        return client
    }
}
