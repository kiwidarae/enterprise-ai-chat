package com.enterprise.ai.chat.common.controller

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthController {

    @GetMapping("/health")
    fun health(): Map<String, String> {
        return mapOf("status" to "healthy")
    }

    @GetMapping("/")
    fun root(): Map<String, Any> {
        return mapOf(
            "service" to "Enterprise AI Chat Service",
            "version" to "0.1.0"
        )
    }
}
