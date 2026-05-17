package com.karate.api.model

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document

@Document(collection = "cards")
data class Card(
    @Id
    val id: String? = null,
    val name: String,
    val type: CardType,
    val description: String,
    val value: Int,
    val beltLevel: BeltLevel,
    val connections: List<String> = emptyList(),
    val isActive: Boolean = true
)

enum class CardType {
    WAZA,      // Movimientos Básicos
    REI,       // Saludo
    KATA,      // Kata
    FLUIDEZ,   // Comodín de Fluidez
    CONTROL    // Cartas de Control (Mokuso, Kuzushi)
}

enum class BeltLevel {
    WHITE,     // Principiante
    YELLOW,    // Heian
    ORANGE,    // Heian
    GREEN,     // Heian
    BLUE,      // Sentei
    BROWN,     // Sentei
    BLACK      // Superior
}
