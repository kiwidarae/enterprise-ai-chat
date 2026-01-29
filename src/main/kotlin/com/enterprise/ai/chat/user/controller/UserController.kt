package com.enterprise.ai.chat.user.controller

import com.enterprise.ai.chat.user.dto.CreateUserRequest
import com.enterprise.ai.chat.user.dto.UserResponse
import com.enterprise.ai.chat.user.service.UserService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/{id}")
    fun getUser(@PathVariable id: UUID): UserResponse {
        return userService.getUser(id)
    }

    @GetMapping("/email/{email}")
    fun getUserByEmail(@PathVariable email: String): UserResponse? {
        return userService.getUserByEmail(email)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createUser(@RequestBody request: CreateUserRequest): UserResponse {
        return userService.createUser(request)
    }
}
