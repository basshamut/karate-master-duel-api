package com.karate.api.repository

import com.karate.api.config.SeedDataConfig
import com.karate.api.model.BeltLevel
import com.karate.api.model.Card
import com.karate.api.model.CardKind
import com.karate.api.model.CardType
import com.karate.api.model.Game
import com.karate.api.model.GameCard
import com.karate.api.model.GamePhase
import com.karate.api.model.GameStatus
import com.karate.api.model.LogEntry
import com.karate.api.model.Player
import com.karate.api.model.PlayerState
import com.karate.api.model.PlayerStats
import com.karate.api.model.VictoryType
import com.karate.api.model.WazaType
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@Testcontainers
@Transactional
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = [
        "APP_NAME=karate-master-duel-api-test",
        "SECURITY_USER_NAME=admin",
        "SECURITY_USER_PASSWORD=admin123",
        "SERVER_PORT=0",
        "JWT_SECRET=test-secret-key-with-at-least-thirty-two-bytes-1234567890",
        "JWT_EXPIRATION=86400000"
    ]
)
class PostgresDocumentPersistenceIntegrationTest {

    @Autowired
    private lateinit var cardRepository: CardRepository

    @Autowired
    private lateinit var playerRepository: PlayerRepository

    @Autowired
    private lateinit var gameRepository: GameRepository

    @Autowired
    private lateinit var seedDataConfig: SeedDataConfig

    @Test
    fun `card CRUD and queries work against JSONB documents`() {
        val id = UUID.randomUUID().toString()
        val activeCard = Card(
            id = id,
            name = "Test Card Active",
            type = CardType.KATA,
            description = "Test description",
            value = 7,
            beltLevel = BeltLevel.BLUE,
            connections = listOf("uke", "tsuki"),
            isActive = true
        )
        cardRepository.save(activeCard)

        assertEquals(activeCard, cardRepository.findById(id).orElseThrow())
        assertTrue(cardRepository.existsById(id))
        assertTrue(cardRepository.findByIsActiveTrue().any { it.id == id })
        assertTrue(cardRepository.findByType(CardType.KATA).any { it.id == id })
        assertTrue(cardRepository.findByBeltLevel(BeltLevel.BLUE).any { it.id == id })
        assertTrue(
            cardRepository.findByBeltLevelIn(listOf(BeltLevel.BLUE, BeltLevel.BLACK)).any { it.id == id }
        )
        assertFalse(
            cardRepository.findByBeltLevelIn(listOf(BeltLevel.WHITE)).any { it.id == id }
        )

        val inactiveCard = Card(
            id = UUID.randomUUID().toString(),
            name = "Test Card Inactive",
            type = CardType.CONTROL,
            description = "Inactive card",
            value = 0,
            beltLevel = BeltLevel.BROWN,
            isActive = false
        )
        cardRepository.save(inactiveCard)
        assertFalse(cardRepository.findByIsActiveTrue().any { it.id == inactiveCard.id })

        val updated = activeCard.copy(name = "Test Card Updated", value = 9)
        val saved = cardRepository.save(updated)
        assertEquals(id, saved.id)
        assertEquals("Test Card Updated", cardRepository.findById(id).orElseThrow().name)
        assertEquals(9, cardRepository.findById(id).orElseThrow().value)

        cardRepository.deleteById(id)
        assertFalse(cardRepository.existsById(id))
    }

    @Test
    fun `card saved without id receives generated identifier`() {
        val saved = cardRepository.save(
            Card(
                name = "Generated Id Card",
                type = CardType.WAZA,
                description = "No id",
                value = 2,
                beltLevel = BeltLevel.WHITE
            )
        )

        assertNotNull(saved.id)
        assertTrue(saved.id!!.isNotBlank())
        assertTrue(cardRepository.findById(saved.id!!).isPresent)
    }

    @Test
    fun `player round-trip preserves stats and completed katas`() {
        val id = UUID.randomUUID().toString()
        val username = "test-user-$id"
        val email = "$id@example.com"
        val player = Player(
            id = id,
            username = username,
            email = email,
            password = "encoded-password",
            resistance = 25,
            currentBelt = BeltLevel.GREEN,
            completedKatas = listOf("Heian Shodan", "Heian Nidan"),
            stats = PlayerStats(gamesPlayed = 4, gamesWon = 3, ipponsScored = 5, perfectKatas = 2),
            isActive = true
        )

        playerRepository.save(player)

        val restored = playerRepository.findById(id).orElseThrow()
        assertEquals(player, restored)
        assertEquals(id, playerRepository.findByUsername(username)?.id)
        assertEquals(id, playerRepository.findByEmail(email)?.id)
        assertTrue(playerRepository.findByIsActiveTrue().any { it.id == id })

        val inactive = player.copy(
            id = UUID.randomUUID().toString(),
            username = "inactive-$id",
            email = "inactive-$id@example.com",
            isActive = false
        )
        playerRepository.save(inactive)
        assertFalse(playerRepository.findByIsActiveTrue().any { it.id == inactive.id })
    }

    @Test
    fun `game round-trip preserves nested state and supports queries`() {
        val id = UUID.randomUUID().toString()
        val player1 = "player-1-$id"
        val player2 = "player-2-$id"
        val winner = player1
        val createdAt = LocalDateTime.of(2026, 1, 2, 3, 4, 5, 123_000_000)
        val game = Game(
            id = id,
            player1Id = player1,
            player2Id = player2,
            status = GameStatus.IN_PROGRESS,
            currentPlayerId = player2,
            player1Resistance = 17,
            player2Resistance = 14,
            winnerId = winner,
            victoryType = VictoryType.IPPON,
            createdAt = createdAt,
            updatedAt = createdAt.plusMinutes(3),
            completedAt = createdAt.plusMinutes(5),
            deck = listOf(
                GameCard(id = "card-1", kind = CardKind.WAZA, waza = WazaType.TSUKI),
                GameCard(id = "card-2", kind = CardKind.KATA, kataId = "heian-shodan")
            ),
            player1State = PlayerState(
                playerId = player1,
                name = "Player One",
                hp = 17,
                hand = listOf(GameCard(id = "hand-1", kind = CardKind.REI)),
                discard = listOf(GameCard(id = "discard-1", kind = CardKind.COMODIN, sub = "fluidez")),
                completedLevels = setOf("level-1"),
                completedKatas = listOf("Heian Shodan"),
                revealedToOpponent = true
            ),
            player2State = PlayerState(playerId = player2, name = "Player Two", hp = 14),
            phase = GamePhase.ACTION,
            log = listOf(
                LogEntry(message = "Game started", kind = "system"),
                LogEntry(message = "Player One played Tsuki", kind = "action")
            ),
            turnNumber = 3
        )

        val saved = gameRepository.save(game)
        assertEquals(id, saved.id)
        assertEquals(game, gameRepository.findById(id).orElseThrow())

        val updated = saved.copy(
            status = GameStatus.COMPLETED,
            log = saved.log + LogEntry(message = "Player One won", kind = "result"),
            turnNumber = 4,
            updatedAt = createdAt.plusMinutes(10)
        )
        gameRepository.save(updated)

        val restored = gameRepository.findById(id).orElseThrow()
        assertEquals(id, restored.id)
        assertEquals(GameStatus.COMPLETED, restored.status)
        assertEquals(4, restored.turnNumber)
        assertEquals(3, restored.log.size)
        assertEquals(2, restored.deck.size)
        assertTrue(gameRepository.findByStatus(GameStatus.COMPLETED).any { it.id == id })
        assertTrue(gameRepository.findByPlayer1IdOrPlayer2Id(player1, player1).any { it.id == id })
        assertTrue(gameRepository.findByPlayer1IdOrPlayer2Id(player2, player2).any { it.id == id })
        assertTrue(gameRepository.findByWinnerId(winner).any { it.id == id })

        val generated = gameRepository.save(
            Game(player1Id = player1, status = GameStatus.WAITING)
        )
        assertNotNull(generated.id)
        assertTrue(gameRepository.findById(generated.id!!).isPresent)
    }

    @Test
    fun `seed is present and does not duplicate cards on repeated execution`() {
        assertTrue(cardRepository.findByIsActiveTrue().any { it.name == "Tsuki" })
        val before = cardRepository.count()

        seedDataConfig.seed()
        seedDataConfig.seed()

        assertEquals(before, cardRepository.count())
    }

    companion object {
        @Container
        @JvmStatic
        val postgres: PostgreSQLContainer<Nothing> = PostgreSQLContainer("postgres:16-alpine")

        @JvmStatic
        @DynamicPropertySource
        fun registerDatasourceProperties(registry: DynamicPropertyRegistry) {
            registry.add("DB_URL") { postgres.jdbcUrl }
            registry.add("DB_USER") { postgres.username }
            registry.add("DB_PASSWORD") { postgres.password }
        }
    }
}
