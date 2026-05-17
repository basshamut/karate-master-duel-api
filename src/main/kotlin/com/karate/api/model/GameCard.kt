package com.karate.api.model

enum class CardKind {
    WAZA, REI, KATA, COMODIN, ESPECIAL
}

enum class WazaType {
    TSUKI, GERI, UKE
}

data class GameCard(
    val id: String,
    val kind: CardKind,
    val waza: WazaType? = null,
    val sub: String? = null,
    val kataId: String? = null
)
