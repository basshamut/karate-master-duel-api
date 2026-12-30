package com.karate.api.model

import java.time.LocalDateTime

data class Game(
    val id: String? = null,
    val player1Id: String,
    val player2Id: String? = null,
    val status: GameStatus = GameStatus.WAITING,
    val currentPlayerId: String? = null,
    val player1Resistance: Int = 20,
    val player2Resistance: Int = 20,
    val winnerId: String? = null,
    val victoryType: VictoryType? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val completedAt: LocalDateTime? = null,

    // Campos para el motor de juego
    val deck: List<GameCard> = emptyList(),
    val player1State: PlayerState? = null,
    val player2State: PlayerState? = null,
    val phase: GamePhase = GamePhase.DRAW,
    val log: List<LogEntry> = emptyList(),
    val turnNumber: Int = 0
)

enum class GameStatus {
    WAITING,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

enum class VictoryType {
    DESGASTE,
    IPPON
}
