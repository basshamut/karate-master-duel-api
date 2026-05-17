package com.karate.api.model

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.LocalDateTime

@Document(collection = "games")
data class Game(
    @Id
    val id: String? = null,
    val player1Id: String,
    val player2Id: String?,
    val status: GameStatus = GameStatus.WAITING,
    val currentPlayerId: String?,
    val player1Resistance: Int = 20,
    val player2Resistance: Int = 20,
    val winnerId: String?,
    val victoryType: VictoryType?,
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
