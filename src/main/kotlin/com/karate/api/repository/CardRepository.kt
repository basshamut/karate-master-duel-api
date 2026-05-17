package com.karate.api.repository

import com.karate.api.model.BeltLevel
import com.karate.api.model.Card
import com.karate.api.model.CardType
import org.springframework.data.mongodb.repository.MongoRepository
import org.springframework.stereotype.Repository

@Repository
interface CardRepository : MongoRepository<Card, String> {
    fun findByType(type: CardType): List<Card>
    fun findByBeltLevel(beltLevel: BeltLevel): List<Card>
    fun findByIsActiveTrue(): List<Card>
    fun findByBeltLevelIn(beltLevels: List<BeltLevel>): List<Card>
}
