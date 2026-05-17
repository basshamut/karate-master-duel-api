package com.karate.api.repository

import com.karate.api.model.Player
import org.springframework.data.mongodb.repository.MongoRepository
import org.springframework.stereotype.Repository

@Repository
interface PlayerRepository : MongoRepository<Player, String> {
    fun findByUsername(username: String): Player?
    fun findByEmail(email: String): Player?
    fun findByIsActiveTrue(): List<Player>
}
