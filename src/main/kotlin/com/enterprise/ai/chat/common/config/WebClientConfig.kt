package com.enterprise.ai.chat.common.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.reactive.function.client.WebClient

@Configuration
class WebClientConfig {

    @Value("\${agent.url}")
    private lateinit var agentUrl: String

    @Bean
    fun agentWebClient(): WebClient {
        return WebClient.builder()
            .baseUrl(agentUrl)
            .build()
    }
}
