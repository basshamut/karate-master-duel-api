package com.karate.api.service

import com.karate.api.dto.*
import com.karate.api.model.*
import com.karate.api.repository.CardRepository
import com.karate.api.repository.GameRepository
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.util.UUID

@Service
class GameService(
    private val gameRepository: GameRepository,
    private val cardRepository: CardRepository
) {

    fun createGame(request: CreateGameRequest): GameResponse {
        val game = Game(
            id = UUID.randomUUID().toString(),
            player1Id = request.player1Id,
            player2Id = null,
            currentPlayerId = null,
            winnerId = null,
            victoryType = null,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
        return gameRepository.save(game).toResponse()
    }

    fun joinGame(gameId: String, request: JoinGameRequest): GameResponse {
        val game = gameRepository.findById(gameId)
            .orElseThrow { IllegalArgumentException("Game not found") }

        if (game.status != GameStatus.WAITING) {
            throw IllegalArgumentException("Game is not available to join")
        }

        // Initialize game state with GameEngine
        val cardDefs = loadCardDefs()
        val initialized = GameEngine.initGame(game.player1Id, request.playerId, cardDefs)

        val updatedGame = game.copy(
            player2Id = request.playerId,
            status = GameStatus.IN_PROGRESS,
            currentPlayerId = initialized.currentPlayerId,
            player1Resistance = initialized.player1Resistance,
            player2Resistance = initialized.player2Resistance,
            deck = initialized.deck,
            player1State = initialized.player1State,
            player2State = initialized.player2State,
            phase = initialized.phase,
            log = initialized.log,
            turnNumber = initialized.turnNumber,
            updatedAt = LocalDateTime.now()
        )

        return gameRepository.save(updatedGame).toResponse()
    }

    fun getGameById(id: String): GameResponse? {
        return gameRepository.findById(id).orElse(null)?.toResponse()
    }

    fun getAvailableGames(): List<GameResponse> {
        return gameRepository.findByStatus(GameStatus.WAITING).map { it.toResponse() }
    }

    fun getPlayerGames(playerId: String): List<GameResponse> {
        return gameRepository.findByPlayer1IdOrPlayer2Id(playerId, playerId).map { it.toResponse() }
    }

    fun getGameState(id: String, playerId: String): GameStateResponse {
        val game = gameRepository.findById(id)
            .orElseThrow { IllegalArgumentException("Game not found") }

        return game.toStateResponse(playerId)
    }

    fun performAction(gameId: String, request: GameActionRequest): GameStateResponse {
        val game = gameRepository.findById(gameId)
            .orElseThrow { IllegalArgumentException("Game not found") }

        if (game.status != GameStatus.IN_PROGRESS) {
            throw IllegalArgumentException("Game is not in progress")
        }

        if (game.currentPlayerId != request.playerId) {
            throw IllegalArgumentException("Not your turn")
        }

        val updatedGame = when (request.action) {
            ActionType.DRAW -> GameEngine.drawCard(game)
            ActionType.BASIC_ATTACK -> {
                val cardId = request.cardId ?: throw IllegalArgumentException("cardId required for BASIC_ATTACK")
                GameEngine.playBasicAttack(game, cardId)
            }
            ActionType.PLAY_KATA -> {
                val kataCardId = request.kataCardId ?: throw IllegalArgumentException("kataCardId required for PLAY_KATA")
                val sequenceIds = request.sequenceIds ?: throw IllegalArgumentException("sequenceIds required for PLAY_KATA")
                GameEngine.playKata(game, kataCardId, sequenceIds)
            }
            ActionType.PLAY_SPECIAL -> {
                val cardId = request.cardId ?: throw IllegalArgumentException("cardId required for PLAY_SPECIAL")
                GameEngine.playSpecial(game, cardId)
            }
            ActionType.SKIP_ACTION -> GameEngine.skipAction(game)
            ActionType.ACTION_DISCARD -> {
                val cardId = request.cardId ?: throw IllegalArgumentException("cardId required for ACTION_DISCARD")
                GameEngine.actionDiscard(game, cardId)
            }
            ActionType.DISCARD_CARD -> {
                val cardId = request.cardId ?: throw IllegalArgumentException("cardId required for DISCARD_CARD")
                GameEngine.discardCard(game, cardId)
            }
            ActionType.SKIP_DISCARD -> GameEngine.skipDiscard(game)
        }

        val saved = gameRepository.save(updatedGame.copy(
            updatedAt = LocalDateTime.now(),
            completedAt = if (updatedGame.winnerId != null) LocalDateTime.now() else null
        ))

        return saved.toStateResponse(request.playerId)
    }

    private fun loadCardDefs(): List<CardDef> {
        val cards = cardRepository.findByIsActiveTrue()

        val wazaByName = mapOf("tsuki" to WazaType.TSUKI, "geri" to WazaType.GERI, "uke" to WazaType.UKE)
        val countByName = mapOf(
            "tsuki" to 14, "geri" to 11, "uke" to 14,
            "rei" to 8,
            "fluidez" to 5, "esquiva" to 3,
            "mokuso" to 3, "kuzushi" to 3
        )

        val defs = mutableListOf<CardDef>()

        for (card in cards) {
            val name = card.name.lowercase()
            val count = countByName[name] ?: 1

            val def = when (card.type) {
                CardType.WAZA -> CardDef(CardKind.WAZA, waza = wazaByName[name], count = count)
                CardType.REI -> CardDef(CardKind.REI, count = count)
                CardType.KATA -> {
                    val kataId = name.replace(" ", "-")
                    CardDef(CardKind.KATA, kataId = kataId, count = 1)
                }
                CardType.FLUIDEZ -> CardDef(CardKind.COMODIN, sub = name, count = count)
                CardType.CONTROL -> CardDef(CardKind.ESPECIAL, sub = name, count = count)
            }
            defs.add(def)
        }
        return defs
    }

    private fun Game.toResponse(): GameResponse {
        return GameResponse(
            id = id ?: "",
            player1Id = player1Id,
            player2Id = player2Id,
            status = status,
            currentPlayerId = currentPlayerId,
            player1Resistance = player1Resistance,
            player2Resistance = player2Resistance,
            winnerId = winnerId,
            victoryType = victoryType
        )
    }

    private fun Game.toStateResponse(viewerPlayerId: String): GameStateResponse {
        val isViewerPlayer1 = viewerPlayerId == player1Id
        val myState = if (isViewerPlayer1) player1State else player2State
        val opponentState = if (isViewerPlayer1) player2State else player1State

        val winner = winnerId?.let { wid ->
            WinnerDto(playerId = wid, by = victoryType?.name?.lowercase() ?: "desgaste")
        }

        return GameStateResponse(
            gameId = id ?: "",
            status = status,
            phase = phase,
            turnPlayerId = currentPlayerId,
            myHp = myState?.hp ?: player1Resistance.takeIf { isViewerPlayer1 } ?: player2Resistance,
            opponentHp = opponentState?.hp ?: player2Resistance.takeIf { isViewerPlayer1 } ?: player1Resistance,
            myHand = (myState?.hand ?: emptyList()).map { it.toDto() },
            opponentHandCount = opponentState?.hand?.size ?: 0,
            myCompletedLevels = myState?.completedLevels ?: emptySet(),
            myCompletedKatas = myState?.completedKatas ?: emptyList(),
            log = log,
            winner = winner,
            turnNumber = turnNumber
        )
    }

    private fun GameCard.toDto(): GameCardDto {
        return GameCardDto(
            id = id,
            kind = kind.name.lowercase(),
            waza = waza?.name?.lowercase(),
            sub = sub,
            kataId = kataId
        )
    }
}
