package com.karate.api.repository

import com.karate.api.model.Player
import org.springframework.stereotype.Repository
import java.util.Optional
import java.util.UUID

@Repository
class PlayerRepository(
    private val documentStore: JsonbDocumentStore
) {

    fun save(player: Player): Player {
        val id = player.id ?: UUID.randomUUID().toString()
        val saved = if (player.id == null) player.copy(id = id) else player
        return documentStore.save(TABLE, id, saved)
    }

    fun saveAll(players: Iterable<Player>): List<Player> = players.map { save(it) }

    fun findById(id: String): Optional<Player> = documentStore.findById(TABLE, id, Player::class.java)

    fun existsById(id: String): Boolean = documentStore.existsById(TABLE, id)

    fun deleteById(id: String) = documentStore.deleteById(TABLE, id)

    fun count(): Long = documentStore.count(TABLE)

    fun findByUsername(username: String): Player? =
        documentStore.findAll(
            TABLE,
            "data->>'username' = :username",
            mapOf("username" to username),
            Player::class.java
        ).firstOrNull()

    fun findByEmail(email: String): Player? =
        documentStore.findAll(
            TABLE,
            "data->>'email' = :email",
            mapOf("email" to email),
            Player::class.java
        ).firstOrNull()

    fun findByIsActiveTrue(): List<Player> =
        documentStore.findAll(
            TABLE,
            "COALESCE((data->>'isActive')::boolean, TRUE) = TRUE",
            emptyMap(),
            Player::class.java
        )

    companion object {
        private const val TABLE = "players"
    }
}
