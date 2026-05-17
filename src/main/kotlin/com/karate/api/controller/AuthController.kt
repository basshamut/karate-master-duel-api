package com.karate.api.controller

import com.karate.api.dto.AuthRequest
import com.karate.api.dto.AuthResponse
import com.karate.api.dto.RegisterRequest
import com.karate.api.service.PlayerService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Authentication endpoints")
class AuthController(private val playerService: PlayerService) {

    @PostMapping("/register")
    @Operation(summary = "Register a new player")
    fun register(@RequestBody request: RegisterRequest): ResponseEntity<AuthResponse> {
        val response = playerService.register(request)
        return ResponseEntity.ok(response)
    }

    @PostMapping("/login")
    @Operation(summary = "Login with credentials")
    fun login(@RequestBody request: AuthRequest): ResponseEntity<AuthResponse> {
        val response = playerService.login(request)
        return ResponseEntity.ok(response)
    }
}
