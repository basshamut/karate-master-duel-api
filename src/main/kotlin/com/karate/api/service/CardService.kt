package com.karate.api.service

import com.karate.api.dto.CardCreateRequest
import com.karate.api.dto.CardResponse
import com.karate.api.model.BeltLevel
import com.karate.api.model.Card
import com.karate.api.repository.CardRepository
import org.springframework.stereotype.Service
import java.util.*

@Service
class CardService(private val cardRepository: CardRepository) {

    fun getAllCards(): List<CardResponse> {
        return cardRepository.findByIsActiveTrue().map { it.toResponse() }
    }

    fun getCardById(id: String): CardResponse? {
        return cardRepository.findById(id).orElse(null)?.toResponse()
    }

    fun getCardsByType(type: String): List<CardResponse> {
        return cardRepository.findByType(com.karate.api.model.CardType.valueOf(type)).map { it.toResponse() }
    }

    fun getCardsByBeltLevel(beltLevel: BeltLevel): List<CardResponse> {
        return cardRepository.findByBeltLevel(beltLevel).map { it.toResponse() }
    }

    fun createCard(request: CardCreateRequest): CardResponse {
        val card = Card(
            id = UUID.randomUUID().toString(),
            name = request.name,
            type = request.type,
            description = request.description,
            value = request.value,
            beltLevel = request.beltLevel,
            connections = request.connections
        )
        return cardRepository.save(card).toResponse()
    }

    fun deleteCard(id: String): Boolean {
        return if (cardRepository.existsById(id)) {
            cardRepository.deleteById(id)
            true
        } else {
            false
        }
    }

    private fun Card.toResponse(): CardResponse {
        return CardResponse(
            id = id ?: "",
            name = name,
            type = type,
            description = description,
            value = value,
            beltLevel = beltLevel,
            connections = connections
        )
    }
}
