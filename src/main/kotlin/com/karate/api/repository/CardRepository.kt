package com.karate.api.repository

import com.karate.api.model.BeltLevel
import com.karate.api.model.Card
import com.karate.api.model.CardType
import org.springframework.stereotype.Repository
import java.util.Optional
import java.util.UUID

@Repository
class CardRepository(
    private val documentStore: JsonbDocumentStore
) {

    fun save(card: Card): Card {
        val id = card.id ?: UUID.randomUUID().toString()
        val saved = if (card.id == null) card.copy(id = id) else card
        return documentStore.save(TABLE, id, saved)
    }

    fun saveAll(cards: Iterable<Card>): List<Card> = cards.map { save(it) }

    fun findById(id: String): Optional<Card> = documentStore.findById(TABLE, id, Card::class.java)

    fun existsById(id: String): Boolean = documentStore.existsById(TABLE, id)

    fun deleteById(id: String) = documentStore.deleteById(TABLE, id)

    fun count(): Long = documentStore.count(TABLE)

    fun findByType(type: CardType): List<Card> =
        findWhere("data->>'type' = :type", mapOf("type" to type.name))

    fun findByBeltLevel(beltLevel: BeltLevel): List<Card> =
        findWhere("data->>'beltLevel' = :beltLevel", mapOf("beltLevel" to beltLevel.name))

    fun findByIsActiveTrue(): List<Card> =
        findWhere("COALESCE((data->>'isActive')::boolean, TRUE) = TRUE", emptyMap())

    fun findByBeltLevelIn(beltLevels: List<BeltLevel>): List<Card> {
        if (beltLevels.isEmpty()) return emptyList()

        val params = mutableMapOf<String, Any?>()
        val placeholders = beltLevels.mapIndexed { index, level ->
            val paramName = "beltLevel$index"
            params[paramName] = level.name
            ":$paramName"
        }.joinToString(", ")

        return findWhere("data->>'beltLevel' IN ($placeholders)", params)
    }

    private fun findWhere(whereClause: String, params: Map<String, Any?>): List<Card> =
        documentStore.findAll(TABLE, whereClause, params, Card::class.java)

    companion object {
        private const val TABLE = "cards"
    }
}
