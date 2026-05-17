package com.karate.api.model

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document

@Document(collection = "players")
data class Player(
    @Id
    val id: String? = null,
    val username: String,
    val email: String,
    val password: String?,
    val resistance: Int = 20,
    val currentBelt: BeltLevel = BeltLevel.WHITE,
    val completedKatas: List<String> = emptyList(),
    val stats: PlayerStats = PlayerStats(),
    val isActive: Boolean = true
)

data class PlayerStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val ipponsScored: Int = 0,
    val perfectKatas: Int = 0
)
