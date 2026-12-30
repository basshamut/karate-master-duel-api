package com.karate.api.repository

import com.karate.api.model.Game
import com.karate.api.model.GameStatus
import org.springframework.stereotype.Repository
import java.util.Optional
import java.util.UUID

@Repository
class GameRepository(
    private val documentStore: JsonbDocumentStore
) {

    fun save(game: Game): Game {
        val id = game.id ?: UUID.randomUUID().toString()
        val saved = if (game.id == null) game.copy(id = id) else game
        return documentStore.save(TABLE, id, saved)
    }

    fun saveAll(games: Iterable<Game>): List<Game> = games.map { save(it) }

    fun findById(id: String): Optional<Game> = documentStore.findById(TABLE, id, Game::class.java)

    fun existsById(id: String): Boolean = documentStore.existsById(TABLE, id)

    fun deleteById(id: String) = documentStore.deleteById(TABLE, id)

    fun count(): Long = documentStore.count(TABLE)

    fun findByPlayer1IdOrPlayer2Id(player1Id: String, player2Id: String): List<Game> =
        documentStore.findAll(
            TABLE,
            "data->>'player1Id' = :player1Id OR data->>'player2Id' = :player2Id",
            mapOf("player1Id" to player1Id, "player2Id" to player2Id),
            Game::class.java
        )

    fun findByStatus(status: GameStatus): List<Game> =
        documentStore.findAll(
            TABLE,
            "data->>'status' = :status",
            mapOf("status" to status.name),
            Game::class.java
        )

    fun findByWinnerId(winnerId: String): List<Game> =
        documentStore.findAll(
            TABLE,
            "data->>'winnerId' = :winnerId",
            mapOf("winnerId" to winnerId),
            Game::class.java
        )

    companion object {
        private const val TABLE = "games"
    }
}
