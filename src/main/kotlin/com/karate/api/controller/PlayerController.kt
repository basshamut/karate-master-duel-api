package com.karate.api.controller

import com.karate.api.dto.PlayerResponse
import com.karate.api.service.PlayerService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/players")
@Tag(name = "Players", description = "Player management endpoints")
@SecurityRequirement(name = "bearerAuth")
class PlayerController(private val playerService: PlayerService) {

    @GetMapping
    @Operation(summary = "Get all players")
    fun getAllPlayers(): ResponseEntity<List<PlayerResponse>> {
        return ResponseEntity.ok(playerService.getAllPlayers())
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get player by ID")
    fun getPlayerById(@PathVariable id: String): ResponseEntity<PlayerResponse> {
        val player = playerService.getPlayerById(id)
        return if (player != null) {
            ResponseEntity.ok(player)
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping("/username/{username}")
    @Operation(summary = "Get player by username")
    fun getPlayerByUsername(@PathVariable username: String): ResponseEntity<PlayerResponse> {
        val player = playerService.getPlayerByUsername(username)
        return if (player != null) {
            ResponseEntity.ok(player)
        } else {
            ResponseEntity.notFound().build()
        }
    }
}
