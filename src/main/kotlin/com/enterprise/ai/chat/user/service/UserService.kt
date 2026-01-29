package com.enterprise.ai.chat.user.service

import com.enterprise.ai.chat.user.dto.CreateUserRequest
import com.enterprise.ai.chat.user.dto.UserResponse
import com.enterprise.ai.chat.user.entity.User
import com.enterprise.ai.chat.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Service
@Transactional(readOnly = true)
class UserService(
    private val userRepository: UserRepository
) {

    fun getUser(id: UUID): UserResponse {
        val user = userRepository.findById(id)
            .orElseThrow { NoSuchElementException("User not found: $id") }
        return UserResponse.from(user)
    }

    fun getUserByEmail(email: String): UserResponse? {
        return userRepository.findByEmail(email)?.let { UserResponse.from(it) }
    }

    @Transactional
    fun createUser(request: CreateUserRequest): UserResponse {
        if (userRepository.existsByEmail(request.email)) {
            throw IllegalArgumentException("Email already exists: ${request.email}")
        }

        val user = User(
            email = request.email,
            name = request.name,
            department = request.department
        )

        return UserResponse.from(userRepository.save(user))
    }

    @Transactional
    fun getOrCreateUser(email: String, name: String, department: String? = null): UserResponse {
        val existingUser = userRepository.findByEmail(email)

        if (existingUser != null) {
            existingUser.lastLoginAt = LocalDateTime.now()
            return UserResponse.from(userRepository.save(existingUser))
        }

        val newUser = User(
            email = email,
            name = name,
            department = department
        )

        return UserResponse.from(userRepository.save(newUser))
    }
}
