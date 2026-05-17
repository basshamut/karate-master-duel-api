package com.karate.api.controller

import com.karate.api.dto.CardCreateRequest
import com.karate.api.dto.CardResponse
import com.karate.api.model.BeltLevel
import com.karate.api.service.CardService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/cards")
@Tag(name = "Cards", description = "Card management endpoints")
@SecurityRequirement(name = "bearerAuth")
class CardController(private val cardService: CardService) {

    @GetMapping
    @Operation(summary = "Get all cards")
    fun getAllCards(): ResponseEntity<List<CardResponse>> {
        return ResponseEntity.ok(cardService.getAllCards())
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get card by ID")
    fun getCardById(@PathVariable id: String): ResponseEntity<CardResponse> {
        val card = cardService.getCardById(id)
        return if (card != null) {
            ResponseEntity.ok(card)
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "Get cards by type")
    fun getCardsByType(@PathVariable type: String): ResponseEntity<List<CardResponse>> {
        return ResponseEntity.ok(cardService.getCardsByType(type))
    }

    @GetMapping("/belt/{beltLevel}")
    @Operation(summary = "Get cards by belt level")
    fun getCardsByBeltLevel(@PathVariable beltLevel: BeltLevel): ResponseEntity<List<CardResponse>> {
        return ResponseEntity.ok(cardService.getCardsByBeltLevel(beltLevel))
    }

    @PostMapping
    @Operation(summary = "Create a new card")
    fun createCard(@RequestBody request: CardCreateRequest): ResponseEntity<CardResponse> {
        return ResponseEntity.ok(cardService.createCard(request))
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a card")
    fun deleteCard(@PathVariable id: String): ResponseEntity<Void> {
        return if (cardService.deleteCard(id)) {
            ResponseEntity.noContent().build()
        } else {
            ResponseEntity.notFound().build()
        }
    }
}
