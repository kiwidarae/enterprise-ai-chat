package com.enterprise.ai.chat.user.dto

import com.enterprise.ai.chat.user.entity.User
import java.time.LocalDateTime
import java.util.UUID

data class UserResponse(
    val id: UUID,
    val email: String,
    val name: String,
    val department: String?,
    val profileImage: String?,
    val createdAt: LocalDateTime,
    val lastLoginAt: LocalDateTime
) {
    companion object {
        fun from(user: User) = UserResponse(
            id = user.id,
            email = user.email,
            name = user.name,
            department = user.department,
            profileImage = user.profileImage,
            createdAt = user.createdAt,
            lastLoginAt = user.lastLoginAt
        )
    }
}

data class CreateUserRequest(
    val email: String,
    val name: String,
    val department: String? = null
)
