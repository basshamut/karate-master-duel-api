package com.karate.api.dto

import com.karate.api.model.*

// Auth DTOs
data class AuthRequest(
    val username: String,
    val password: String
)

data class AuthResponse(
    val token: String,
    val username: String,
    val email: String,
    val beltLevel: BeltLevel
)

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String
)

// Card DTOs
data class CardResponse(
    val id: String,
    val name: String,
    val type: CardType,
    val description: String,
    val value: Int,
    val beltLevel: BeltLevel,
    val connections: List<String>
)

data class CardCreateRequest(
    val name: String,
    val type: CardType,
    val description: String,
    val value: Int,
    val beltLevel: BeltLevel,
    val connections: List<String> = emptyList()
)

// Game DTOs
data class GameResponse(
    val id: String,
    val player1Id: String,
    val player2Id: String?,
    val status: GameStatus,
    val currentPlayerId: String?,
    val player1Resistance: Int,
    val player2Resistance: Int,
    val winnerId: String?,
    val victoryType: VictoryType?
)

data class CreateGameRequest(
    val player1Id: String
)

data class JoinGameRequest(
    val playerId: String
)

data class GameActionRequest(
    val playerId: String,
    val action: ActionType,
    val cardId: String? = null,
    val kataCardId: String? = null,
    val sequenceIds: List<String>? = null
)

enum class ActionType {
    DRAW,
    BASIC_ATTACK,
    PLAY_KATA,
    PLAY_SPECIAL,
    SKIP_ACTION,
    ACTION_DISCARD,
    DISCARD_CARD,
    SKIP_DISCARD
}

data class GameStateResponse(
    val gameId: String,
    val status: GameStatus,
    val phase: GamePhase,
    val turnPlayerId: String?,
    val myHp: Int,
    val opponentHp: Int,
    val myHand: List<GameCardDto>,
    val opponentHandCount: Int,
    val myCompletedLevels: Set<String>,
    val myCompletedKatas: List<String>,
    val log: List<LogEntry>,
    val winner: WinnerDto?,
    val turnNumber: Int,
    val player1State: PlayerState? = null,
    val player2State: PlayerState? = null,
    val deck: List<GameCard> = emptyList()
)

data class GameCardDto(
    val id: String,
    val kind: String,
    val waza: String? = null,
    val sub: String? = null,
    val kataId: String? = null
)

data class WinnerDto(
    val playerId: String,
    val by: String
)

// Player DTOs
data class PlayerResponse(
    val id: String,
    val username: String,
    val email: String,
    val resistance: Int,
    val currentBelt: BeltLevel,
    val completedKatas: List<String>,
    val stats: PlayerStatsResponse
)

data class PlayerStatsResponse(
    val gamesPlayed: Int,
    val gamesWon: Int,
    val ipponsScored: Int,
    val perfectKatas: Int
)

// Error DTO
data class ErrorResponse(
    val timestamp: String,
    val status: Int,
    val error: String,
    val message: String,
    val path: String
)
