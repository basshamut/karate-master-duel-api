package com.karate.api.model

data class PlayerState(
    val playerId: String,
    val name: String,
    val hp: Int = 20,
    val hand: List<GameCard> = emptyList(),
    val discard: List<GameCard> = emptyList(),
    val completedLevels: Set<String> = emptySet(),
    val completedKatas: List<String> = emptyList(),
    val revealedToOpponent: Boolean = false
)
