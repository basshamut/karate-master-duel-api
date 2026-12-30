package com.karate.api.config

import com.karate.api.model.*
import com.karate.api.repository.CardRepository
import jakarta.annotation.PostConstruct
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class SeedDataConfig(
    private val cardRepository: CardRepository,
    @Value("\${SEED_DATA_ENABLED:true}") private val seedEnabled: Boolean
) {

    @PostConstruct
    fun seed() {
        if (!seedEnabled) {
            println("📦 Card seeding disabled (SEED_DATA_ENABLED=false). Skipping.")
            return
        }

        if (cardRepository.count() > 0) {
            println("📦 Cards collection already seeded (${cardRepository.count()} documents). Skipping.")
            return
        }

        println("📦 Seeding cards collection...")
        val cards = buildSeedCards()
        cardRepository.saveAll(cards)
        println("✅ Seeded ${cards.size} cards.")
    }

    private fun buildSeedCards(): List<Card> {
        val cards = mutableListOf<Card>()

        // ─── Waza ───
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Tsuki", type = CardType.WAZA,
            description = "Golpe directo. Ataque básico de puño.", value = 2, beltLevel = BeltLevel.WHITE))
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Geri", type = CardType.WAZA,
            description = "Patada frontal. Mayor daño pero menos frecuente.", value = 3, beltLevel = BeltLevel.YELLOW))
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Uke", type = CardType.WAZA,
            description = "Bloqueo. No hace daño pero prepara la defensa.", value = 0, beltLevel = BeltLevel.WHITE))

        // ─── Rei ───
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Rei", type = CardType.REI,
            description = "Saludo ceremonial. Obligatorio para iniciar cualquier Kata.", value = 0, beltLevel = BeltLevel.WHITE))

        // ─── Comodines ───
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Fluidez", type = CardType.FLUIDEZ,
            description = "Comodín. Sustituye cualquier movimiento Waza en una secuencia de Kata.", value = 0, beltLevel = BeltLevel.GREEN))
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Esquiva", type = CardType.FLUIDEZ,
            description = "Comodín de esquiva. Permite evitar un ataque.", value = 0, beltLevel = BeltLevel.GREEN))

        // ─── Especiales (Control) ───
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Mokuso", type = CardType.CONTROL,
            description = "Meditación. Ambos jugadores descartan su mano excepto cartas de Kata.", value = 0, beltLevel = BeltLevel.BLUE))
        cards.add(Card(id = UUID.randomUUID().toString(), name = "Kuzushi", type = CardType.CONTROL,
            description = "Desequilibrio. Revela la mano del rival y descarta una carta de Kata.", value = 0, beltLevel = BeltLevel.BROWN))

        // ─── Katas ───
        cards.addAll(buildKataCards())

        return cards
    }

    private fun buildKataCards(): List<Card> {
        return listOf(
            // Heian (8) — Yellow belt
            kataCard("Heian Shodan", "heian-shodan", 4, BeltLevel.YELLOW, listOf("uke", "tsuki")),
            kataCard("Heian Nidan", "heian-nidan", 4, BeltLevel.YELLOW, listOf("uke", "geri")),
            kataCard("Heian Sandan", "heian-sandan", 3, BeltLevel.YELLOW, listOf("uke", "uke")),
            kataCard("Heian Yondan", "heian-yondan", 5, BeltLevel.YELLOW, listOf("geri", "tsuki")),
            kataCard("Heian Godan", "heian-godan", 5, BeltLevel.YELLOW, listOf("tsuki", "geri")),
            kataCard("Tekki Shodan", "tekki-shodan", 4, BeltLevel.ORANGE, listOf("uke", "tsuki")),
            kataCard("Tekki Nidan", "tekki-nidan", 4, BeltLevel.ORANGE, listOf("tsuki", "uke")),
            kataCard("Tekki Sandan", "tekki-sandan", 3, BeltLevel.ORANGE, listOf("uke", "uke")),
            // Sentei (7) — Blue belt
            kataCard("Bassai Dai", "bassai-dai", 7, BeltLevel.BLUE, listOf("uke", "tsuki", "tsuki")),
            kataCard("Kanku Dai", "kanku-dai", 8, BeltLevel.BLUE, listOf("uke", "geri", "tsuki")),
            kataCard("Jion", "jion", 6, BeltLevel.BLUE, listOf("uke", "uke", "tsuki")),
            kataCard("Enpi", "enpi", 8, BeltLevel.BLUE, listOf("geri", "tsuki", "geri")),
            kataCard("Hangetsu", "hangetsu", 6, BeltLevel.BLUE, listOf("uke", "tsuki", "uke")),
            kataCard("Jitte", "jitte", 7, BeltLevel.BLUE, listOf("uke", "uke", "geri")),
            kataCard("Gankaku", "gankaku", 8, BeltLevel.BLUE, listOf("geri", "uke", "geri")),
            // Superior (11) — Black belt
            kataCard("Bassai Sho", "bassai-sho", 10, BeltLevel.BLACK, listOf("uke", "tsuki", "uke", "tsuki")),
            kataCard("Kanku Sho", "kanku-sho", 12, BeltLevel.BLACK, listOf("uke", "geri", "tsuki", "geri")),
            kataCard("Chinte", "chinte", 10, BeltLevel.BLACK, listOf("tsuki", "uke", "tsuki", "uke")),
            kataCard("Sochin", "sochin", 12, BeltLevel.BLACK, listOf("uke", "tsuki", "tsuki", "geri")),
            kataCard("Nijushiho", "nijushiho", 10, BeltLevel.BLACK, listOf("uke", "uke", "tsuki", "tsuki")),
            kataCard("Gojushiho Sho", "gojushiho-sho", 12, BeltLevel.BLACK, listOf("tsuki", "tsuki", "uke", "geri")),
            kataCard("Gojushiho Dai", "gojushiho-dai", 13, BeltLevel.BLACK, listOf("geri", "tsuki", "tsuki", "uke")),
            kataCard("Meikyo", "meikyo", 9, BeltLevel.BLACK, listOf("uke", "uke", "uke", "tsuki")),
            kataCard("Wankan", "wankan", 11, BeltLevel.BLACK, listOf("uke", "tsuki", "geri", "tsuki")),
            kataCard("Jiin", "jiin", 11, BeltLevel.BLACK, listOf("uke", "tsuki", "uke", "geri")),
            kataCard("Unsu", "unsu", 14, BeltLevel.BLACK, listOf("geri", "geri", "tsuki", "uke")),
        )
    }

    private fun kataCard(name: String, kataId: String, dmg: Int, belt: BeltLevel, seq: List<String>): Card {
        return Card(
            id = UUID.randomUUID().toString(),
            name = name,
            type = CardType.KATA,
            description = "Kata $name ($dmg de daño). Requiere: Rei → ${seq.joinToString(" → ")}",
            value = dmg,
            beltLevel = belt,
            connections = seq
        )
    }
}
