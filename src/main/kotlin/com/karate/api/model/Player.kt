package com.karate.api.model

data class Player(
    val id: String? = null,
    val username: String,
    val email: String,
    val password: String? = null,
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
