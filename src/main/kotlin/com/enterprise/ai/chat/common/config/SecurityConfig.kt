package com.enterprise.ai.chat.common.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.config.web.server.invoke
import org.springframework.security.web.server.SecurityWebFilterChain

@Configuration
@EnableWebFluxSecurity
class SecurityConfig {

    @Bean
    fun securityWebFilterChain(http: ServerHttpSecurity): SecurityWebFilterChain {
        return http {
            csrf { disable() }
            authorizeExchange {
                // Swagger UI
                authorize("/swagger-ui.html", permitAll)
                authorize("/swagger-ui/**", permitAll)
                authorize("/api-docs/**", permitAll)
                authorize("/webjars/**", permitAll)

                // Actuator
                authorize("/actuator/**", permitAll)

                // API (개발용 - 추후 JWT 인증 적용)
                authorize("/api/**", permitAll)

                // 나머지
                //authorize(anyExchange, authenticated)
                authorize(anyExchange, permitAll)
            }
            httpBasic { disable() }
            formLogin { disable() }
        }
    }
}
