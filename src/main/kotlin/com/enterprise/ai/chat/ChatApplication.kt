package com.enterprise.ai.chat

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.core.env.Environment

@SpringBootApplication
class ChatApplication

fun main(args: Array<String>) {
    val context = runApplication<ChatApplication>(*args)
    val env = context.getBean(Environment::class.java)
    val port = env.getProperty("server.port", "8080")
    val swaggerPath = env.getProperty("springdoc.swagger-ui.path", "/swagger-ui.html")
    val log = org.slf4j.LoggerFactory.getLogger(ChatApplication::class.java)
    log.info("Swagger UI: http://localhost:$port$swaggerPath")
}
