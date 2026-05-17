package com.karate.api.repository

import com.karate.api.model.Game
import com.karate.api.model.GameStatus
import org.springframework.data.mongodb.repository.MongoRepository
import org.springframework.stereotype.Repository

@Repository
interface GameRepository : MongoRepository<Game, String> {
    fun findByPlayer1IdOrPlayer2Id(player1Id: String, player2Id: String): List<Game>
    fun findByStatus(status: GameStatus): List<Game>
    fun findByWinnerId(winnerId: String): List<Game>
}
