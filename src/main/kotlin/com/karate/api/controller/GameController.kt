package com.karate.api.controller

import com.karate.api.dto.*
import com.karate.api.service.GameService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/games")
@Tag(name = "Games", description = "Game management endpoints")
@SecurityRequirement(name = "bearerAuth")
class GameController(private val gameService: GameService) {

    @PostMapping
    @Operation(summary = "Create a new game")
    fun createGame(@RequestBody request: CreateGameRequest): ResponseEntity<GameResponse> {
        return ResponseEntity.ok(gameService.createGame(request))
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get game state (use ?playerId= for personalized view)")
    fun getGameById(
        @PathVariable id: String,
        @RequestParam("playerId") playerId: String? = null
    ): ResponseEntity<Any> {
        if (playerId != null) {
            return ResponseEntity.ok(gameService.getGameState(id, playerId))
        }
        val game = gameService.getGameById(id)
        return if (game != null) {
            ResponseEntity.ok(game as Any)
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping("/available")
    @Operation(summary = "Get available games waiting for players")
    fun getAvailableGames(): ResponseEntity<List<GameResponse>> {
        return ResponseEntity.ok(gameService.getAvailableGames())
    }

    @GetMapping("/player/{playerId}")
    @Operation(summary = "Get games by player ID")
    fun getPlayerGames(@PathVariable playerId: String): ResponseEntity<List<GameResponse>> {
        return ResponseEntity.ok(gameService.getPlayerGames(playerId))
    }

    @PostMapping("/{gameId}/join")
    @Operation(summary = "Join a game")
    fun joinGame(@PathVariable gameId: String, @RequestBody request: JoinGameRequest): ResponseEntity<GameResponse> {
        return ResponseEntity.ok(gameService.joinGame(gameId, request))
    }

    @PostMapping("/{gameId}/action")
    @Operation(summary = "Execute an action in the game")
    fun performAction(
        @PathVariable gameId: String,
        @RequestBody request: GameActionRequest
    ): ResponseEntity<GameStateResponse> {
        return ResponseEntity.ok(gameService.performAction(gameId, request))
    }
}
