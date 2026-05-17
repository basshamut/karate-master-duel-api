package com.karate.api.service

import com.karate.api.model.*
import kotlin.random.Random

data class KataDef(
    val id: String,
    val name: String,
    val level: String,
    val seq: List<WazaType>,
    val dmg: Int
)

data class CardDef(
    val kind: CardKind,
    val waza: WazaType? = null,
    val sub: String? = null,
    val kataId: String? = null,
    val count: Int = 1
)

object GameEngine {

    const val HAND_LIMIT = 5
    const val START_HP = 20

    val LEVEL_ORDER = listOf("heian", "sentei", "superior")

    val WAZA_DMG = mapOf(
        WazaType.TSUKI to 2,
        WazaType.GERI to 3,
        WazaType.UKE to 0
    )

    val KATAS: List<KataDef> = listOf(
        KataDef("heian-shodan", "Heian Shodan", "heian", listOf(WazaType.UKE, WazaType.TSUKI), 4),
        KataDef("heian-nidan", "Heian Nidan", "heian", listOf(WazaType.UKE, WazaType.GERI), 4),
        KataDef("heian-sandan", "Heian Sandan", "heian", listOf(WazaType.UKE, WazaType.UKE), 3),
        KataDef("heian-yondan", "Heian Yondan", "heian", listOf(WazaType.GERI, WazaType.TSUKI), 5),
        KataDef("heian-godan", "Heian Godan", "heian", listOf(WazaType.TSUKI, WazaType.GERI), 5),
        KataDef("tekki-shodan", "Tekki Shodan", "heian", listOf(WazaType.UKE, WazaType.TSUKI), 4),
        KataDef("tekki-nidan", "Tekki Nidan", "heian", listOf(WazaType.TSUKI, WazaType.UKE), 4),
        KataDef("tekki-sandan", "Tekki Sandan", "heian", listOf(WazaType.UKE, WazaType.UKE), 3),
        KataDef("bassai-dai", "Bassai Dai", "sentei", listOf(WazaType.UKE, WazaType.TSUKI, WazaType.TSUKI), 7),
        KataDef("kanku-dai", "Kanku Dai", "sentei", listOf(WazaType.UKE, WazaType.GERI, WazaType.TSUKI), 8),
        KataDef("jion", "Jion", "sentei", listOf(WazaType.UKE, WazaType.UKE, WazaType.TSUKI), 6),
        KataDef("enpi", "Enpi", "sentei", listOf(WazaType.GERI, WazaType.TSUKI, WazaType.GERI), 8),
        KataDef("hangetsu", "Hangetsu", "sentei", listOf(WazaType.UKE, WazaType.TSUKI, WazaType.UKE), 6),
        KataDef("jitte", "Jitte", "sentei", listOf(WazaType.UKE, WazaType.UKE, WazaType.GERI), 7),
        KataDef("gankaku", "Gankaku", "sentei", listOf(WazaType.GERI, WazaType.UKE, WazaType.GERI), 8),
        KataDef("bassai-sho", "Bassai Sho", "superior", listOf(WazaType.UKE, WazaType.TSUKI, WazaType.UKE, WazaType.TSUKI), 10),
        KataDef("kanku-sho", "Kanku Sho", "superior", listOf(WazaType.UKE, WazaType.GERI, WazaType.TSUKI, WazaType.GERI), 12),
        KataDef("chinte", "Chinte", "superior", listOf(WazaType.TSUKI, WazaType.UKE, WazaType.TSUKI, WazaType.UKE), 10),
        KataDef("sochin", "Sochin", "superior", listOf(WazaType.UKE, WazaType.TSUKI, WazaType.TSUKI, WazaType.GERI), 12),
        KataDef("nijushiho", "Nijushiho", "superior", listOf(WazaType.UKE, WazaType.UKE, WazaType.TSUKI, WazaType.TSUKI), 10),
        KataDef("gojushiho-sho", "Gojushiho Sho", "superior", listOf(WazaType.TSUKI, WazaType.TSUKI, WazaType.UKE, WazaType.GERI), 12),
        KataDef("gojushiho-dai", "Gojushiho Dai", "superior", listOf(WazaType.GERI, WazaType.TSUKI, WazaType.TSUKI, WazaType.UKE), 13),
        KataDef("meikyo", "Meikyo", "superior", listOf(WazaType.UKE, WazaType.UKE, WazaType.UKE, WazaType.TSUKI), 9),
        KataDef("wankan", "Wankan", "superior", listOf(WazaType.UKE, WazaType.TSUKI, WazaType.GERI, WazaType.TSUKI), 11),
        KataDef("jiin", "Jiin", "superior", listOf(WazaType.UKE, WazaType.TSUKI, WazaType.UKE, WazaType.GERI), 11),
        KataDef("unsu", "Unsu", "superior", listOf(WazaType.GERI, WazaType.GERI, WazaType.TSUKI, WazaType.UKE), 14)
    )

    private val kataById: Map<String, KataDef> = KATAS.associateBy { it.id }

    private var idCounter = 0
    private fun uid(prefix: String): String = "${prefix}-${++idCounter}"

    // ─── Deck functions ───

    fun defaultCardDefs(): List<CardDef> = listOf(
        CardDef(CardKind.WAZA, waza = WazaType.TSUKI, count = 10),
        CardDef(CardKind.WAZA, waza = WazaType.GERI, count = 8),
        CardDef(CardKind.WAZA, waza = WazaType.UKE, count = 10),
        CardDef(CardKind.REI, count = 6),
        CardDef(CardKind.COMODIN, sub = "fluidez", count = 4),
        CardDef(CardKind.COMODIN, sub = "esquiva", count = 2),
        CardDef(CardKind.ESPECIAL, sub = "mokuso", count = 2),
        CardDef(CardKind.ESPECIAL, sub = "kuzushi", count = 2),
    ) + KATAS.map { CardDef(CardKind.KATA, kataId = it.id, count = 1) }

    fun buildDeckFromDefs(cardDefs: List<CardDef>): List<GameCard> {
        val deck = mutableListOf<GameCard>()
        for (def in cardDefs) {
            val prefix = when (def.kind) {
                CardKind.WAZA -> "w"
                CardKind.REI -> "r"
                CardKind.KATA -> "kt"
                CardKind.COMODIN -> "f"
                CardKind.ESPECIAL -> "e"
            }
            for (i in 0 until def.count) {
                deck.add(GameCard(
                    id = uid(prefix),
                    kind = def.kind,
                    waza = def.waza,
                    sub = def.sub,
                    kataId = def.kataId
                ))
            }
        }
        return deck
    }

    // ─── Game initialization ───

    fun initGame(p1Id: String, p2Id: String, cardDefs: List<CardDef> = defaultCardDefs()): Game {
        val deck = buildDeckFromDefs(cardDefs).shuffled(Random).toMutableList()
        val p1Hand = (0 until HAND_LIMIT).map { deck.removeLast() }
        val p2Hand = (0 until HAND_LIMIT).map { deck.removeLast() }

        return Game(
            id = null,
            player1Id = p1Id,
            player2Id = p2Id,
            status = GameStatus.IN_PROGRESS,
            currentPlayerId = p1Id,
            player1Resistance = START_HP,
            player2Resistance = START_HP,
            winnerId = null,
            victoryType = null,
            deck = deck,
            player1State = PlayerState(
                playerId = p1Id, name = "Jugador 1", hp = START_HP,
                hand = p1Hand
            ),
            player2State = PlayerState(
                playerId = p2Id, name = "Jugador 2", hp = START_HP,
                hand = p2Hand
            ),
            phase = GamePhase.ACTION,
            log = listOf(LogEntry("Comienza el combate. Rei.", "info")),
            turnNumber = 1
        )
    }

    // ─── Core engine functions ───

    fun drawCard(game: Game): Game {
        if (game.phase != GamePhase.DRAW || game.winnerId != null) return game

        val pState = currentPlayerState(game) ?: return game
        val log = game.log.toMutableList()

        if (pState.hand.size >= HAND_LIMIT) {
            log.add(0, LogEntry("${pState.name} tiene la mano llena, salta el robo.", "info"))
            return game.copy(
                phase = GamePhase.ACTION,
                log = log.take(40)
            )
        }

        var deck = game.deck.toMutableList()
        var p1Discard = game.player1State?.discard ?: emptyList()
        var p2Discard = game.player2State?.discard ?: emptyList()
        var newHand = pState.hand
        val needed = HAND_LIMIT - pState.hand.size
        var drawn = 0

        for (i in 0 until needed) {
            if (deck.isEmpty()) {
                val all = p1Discard + p2Discard
                if (all.isEmpty()) break
                deck = all.shuffled(Random).toMutableList()
                p1Discard = emptyList()
                p2Discard = emptyList()
            }
            val card = deck.removeLastOrNull() ?: break
            newHand = newHand + card
            drawn++
        }

        if (drawn > 1) {
            log.add(0, LogEntry("${pState.name} roba $drawn cartas.", "info"))
        } else if (drawn == 1) {
            log.add(0, LogEntry("${pState.name} roba una carta.", "info"))
        }

        val updatedState = pState.copy(hand = newHand)
        return game.copy(
            deck = deck,
            player1State = if (game.currentPlayerId == game.player1Id) updatedState else game.player1State?.copy(discard = p1Discard),
            player2State = if (game.currentPlayerId == game.player2Id) updatedState else game.player2State?.copy(discard = p2Discard),
            phase = GamePhase.ACTION,
            log = log.take(40)
        )
    }

    fun playBasicAttack(game: Game, cardId: String): Game {
        if (game.phase != GamePhase.ACTION || game.winnerId != null) return game

        val pState = currentPlayerState(game) ?: return game
        val oState = opponentPlayerState(game) ?: return game
        val log = game.log.toMutableList()

        val cardIdx = pState.hand.indexOfFirst { it.id == cardId }
        if (cardIdx < 0) return game
        val card = pState.hand[cardIdx]
        if (card.kind != CardKind.WAZA) return game

        val dmg = WAZA_DMG[card.waza] ?: 0
        val newHand = pState.hand.toMutableList().also { it.removeAt(cardIdx) }
        val newDiscard = pState.discard + card

        val (finalDmg, blockCard, blockMsg) = resolveDefense(game, dmg)
        var defHand = oState.hand
        var defDiscard = oState.discard
        if (blockCard != null) {
            defHand = defHand.filter { it.id != blockCard.id }
            defDiscard = defDiscard + blockCard
        }

        if (dmg == 0) {
            log.add(0, LogEntry("${pState.name} adopta postura de bloqueo (Uke).", "info"))
        } else {
            log.add(0, LogEntry("${pState.name} ataca con ${card.waza!!.name} (-$dmg resistencia).", "hit"))
        }
        if (blockMsg != null) {
            log.add(0, LogEntry(blockMsg, "block"))
        }

        val newOpponentHp = maxOf(0, oState.hp - finalDmg)
        val newOpponent = oState.copy(hp = newOpponentHp, hand = defHand, discard = defDiscard)
        val updatedPlayer = pState.copy(hand = newHand, discard = newDiscard)

        var winnerId: String? = null
        var victoryType: VictoryType? = null
        if (newOpponentHp <= 0) {
            winnerId = pState.playerId
            victoryType = VictoryType.DESGASTE
        }

        return endTurn(game.copy(
            player1State = if (game.currentPlayerId == game.player1Id) updatedPlayer else newOpponent,
            player2State = if (game.currentPlayerId == game.player2Id) updatedPlayer else newOpponent,
            player1Resistance = if (game.currentPlayerId == game.player1Id) game.player1Resistance else newOpponentHp,
            player2Resistance = if (game.currentPlayerId == game.player2Id) game.player2Resistance else newOpponentHp,
            winnerId = winnerId,
            victoryType = victoryType,
            log = log.take(40)
        ))
    }

    fun playKata(game: Game, kataCardId: String, sequenceIds: List<String>): Game {
        if (game.phase != GamePhase.ACTION || game.winnerId != null) return game

        val pState = currentPlayerState(game) ?: return game
        val oState = opponentPlayerState(game) ?: return game
        val log = game.log.toMutableList()

        val kataCard = pState.hand.find { it.id == kataCardId && it.kind == CardKind.KATA } ?: return game
        val kata = kataById[kataCard.kataId] ?: return game

        if (!canPlayLevel(pState, kata.level)) {
            log.add(0, LogEntry("Aún no puedes ejecutar ${kata.name}. Necesitas completar un kata previo.", "warn"))
            return game.copy(log = log.take(40))
        }

        val seqCards = sequenceIds.mapNotNull { id -> pState.hand.find { it.id == id } }
        if (!matchesKata(seqCards, kata)) {
            log.add(0, LogEntry("La secuencia para ${kata.name} no es válida.", "warn"))
            return game.copy(log = log.take(40))
        }

        val (finalDmg, blockCard, blockMsg) = resolveDefense(game, kata.dmg, kata.level == "superior")
        var defHand = oState.hand
        var defDiscard = oState.discard
        if (blockCard != null) {
            defHand = defHand.filter { it.id != blockCard.id }
            defDiscard = defDiscard + blockCard
        }

        val newOpponentHp = maxOf(0, oState.hp - finalDmg)
        val newCompletedLevels = pState.completedLevels + kata.level
        val newCompletedKatas = pState.completedKatas + kata.id

        val usedIds = (sequenceIds + kataCardId).toSet()
        val discarded = pState.hand.filter { it.id in usedIds }
        val newHand = pState.hand.filter { it.id !in usedIds }
        val newDiscard = pState.discard + discarded

        log.add(0, LogEntry("${pState.name} ejecuta ${kata.name} (-${kata.dmg} resistencia).", "kata"))
        if (blockMsg != null) {
            log.add(0, LogEntry(blockMsg, "block"))
        }

        var winnerId: String? = null
        var victoryType: VictoryType? = null
        if (newOpponentHp <= 0) {
            winnerId = pState.playerId
            victoryType = VictoryType.DESGASTE
        } else if (kata.level == "superior" && newOpponentHp <= 8) {
            winnerId = pState.playerId
            victoryType = VictoryType.IPPON
            log.add(0, LogEntry("¡IPPON! ${pState.name} sella la victoria con ${kata.name}.", "ippon"))
        }

        val updatedPlayer = pState.copy(
            hand = newHand, discard = newDiscard,
            completedLevels = newCompletedLevels, completedKatas = newCompletedKatas
        )
        val updatedOpponent = oState.copy(hp = newOpponentHp, hand = defHand, discard = defDiscard)

        return endTurn(game.copy(
            player1State = if (game.currentPlayerId == game.player1Id) updatedPlayer else updatedOpponent,
            player2State = if (game.currentPlayerId == game.player2Id) updatedPlayer else updatedOpponent,
            player1Resistance = if (game.currentPlayerId == game.player1Id) game.player1Resistance else newOpponentHp,
            player2Resistance = if (game.currentPlayerId == game.player2Id) game.player2Resistance else newOpponentHp,
            winnerId = winnerId,
            victoryType = victoryType,
            log = log.take(40)
        ))
    }

    fun playSpecial(game: Game, cardId: String): Game {
        if (game.phase != GamePhase.ACTION || game.winnerId != null) return game

        val pState = currentPlayerState(game) ?: return game
        val oState = opponentPlayerState(game) ?: return game
        val log = game.log.toMutableList()

        val cardIdx = pState.hand.indexOfFirst { it.id == cardId && it.kind == CardKind.ESPECIAL }
        if (cardIdx < 0) return game
        val card = pState.hand[cardIdx]

        var newPState = pState
        var newOState = oState

        when (card.sub) {
            "mokuso" -> {
                val pKeep = pState.hand.filter { it.kind == CardKind.KATA }
                val pDiscard = pState.hand.filter { it.kind != CardKind.KATA }
                val oKeep = oState.hand.filter { it.kind == CardKind.KATA }
                val oDiscard = oState.hand.filter { it.kind != CardKind.KATA }
                newPState = pState.copy(hand = pKeep, discard = pState.discard + pDiscard)
                newOState = oState.copy(hand = oKeep, discard = oState.discard + oDiscard)
                log.add(0, LogEntry("${pState.name} invoca Mokuso. Ambas manos se purifican (se mantienen los Katas).", "special"))
            }
            "kuzushi" -> {
                newPState = pState.copy(
                    hand = pState.hand.toMutableList().also { it.removeAt(cardIdx) },
                    discard = pState.discard + card
                )
                newOState = oState.copy(revealedToOpponent = true)
                val kataIdx = oState.hand.indexOfFirst { it.kind == CardKind.KATA }
                if (kataIdx >= 0) {
                    val kataCard = oState.hand[kataIdx]
                    newOState = newOState.copy(
                        hand = newOState.hand.toMutableList().also { it.removeAt(kataIdx) },
                        discard = newOState.discard + kataCard
                    )
                    log.add(0, LogEntry("${pState.name} ejecuta Kuzushi. Una carta de Kata rival se descarta.", "special"))
                } else {
                    log.add(0, LogEntry("${pState.name} ejecuta Kuzushi. El rival no tenía Katas en mano.", "special"))
                }
            }
            else -> return game
        }

        return endTurn(game.copy(
            player1State = if (game.currentPlayerId == game.player1Id) newPState else newOState,
            player2State = if (game.currentPlayerId == game.player2Id) newPState else newOState,
            log = log.take(40)
        ))
    }

    fun skipAction(game: Game): Game {
        if (game.phase != GamePhase.ACTION || game.winnerId != null) return game
        val pState = currentPlayerState(game) ?: return game
        val log = game.log.toMutableList()
        if (pState.hand.size >= HAND_LIMIT) {
            log.add(0, LogEntry("${pState.name} debe descartar una carta antes de terminar el turno.", "warn"))
            return game.copy(phase = GamePhase.DISCARD, log = log.take(40))
        }
        log.add(0, LogEntry("${pState.name} mantiene la guardia.", "info"))
        return endTurn(game.copy(log = log.take(40)))
    }

    fun actionDiscard(game: Game, cardId: String): Game {
        if (game.phase != GamePhase.ACTION || game.winnerId != null) return game
        val pState = currentPlayerState(game) ?: return game
        val log = game.log.toMutableList()
        val idx = pState.hand.indexOfFirst { it.id == cardId }
        if (idx < 0) return game
        val card = pState.hand[idx]
        val newHand = pState.hand.toMutableList().also { it.removeAt(idx) }
        val newDiscard = pState.discard + card
        val updatedPlayer = pState.copy(hand = newHand, discard = newDiscard)
        log.add(0, LogEntry("${pState.name} descarta ${cardLabel(card)}.", "info"))
        return endTurn(game.copy(
            player1State = if (game.currentPlayerId == game.player1Id) updatedPlayer else game.player1State,
            player2State = if (game.currentPlayerId == game.player2Id) updatedPlayer else game.player2State,
            log = log.take(40)
        ))
    }

    fun discardCard(game: Game, cardId: String): Game {
        if (game.phase != GamePhase.DISCARD || game.winnerId != null) return game
        val pState = currentPlayerState(game) ?: return game
        val log = game.log.toMutableList()

        val idx = pState.hand.indexOfFirst { it.id == cardId }
        if (idx < 0) return game

        val newHand = pState.hand.toMutableList().also { it.removeAt(idx) }
        val card = pState.hand[idx]
        val newDiscard = pState.discard + card
        val updatedPlayer = pState.copy(hand = newHand, discard = newDiscard)

        log.add(0, LogEntry("${pState.name} descarta una carta.", "info"))

        return endTurn(game.copy(
            player1State = if (game.currentPlayerId == game.player1Id) updatedPlayer else game.player1State,
            player2State = if (game.currentPlayerId == game.player2Id) updatedPlayer else game.player2State,
            log = log.take(40)
        ))
    }

    fun skipDiscard(game: Game): Game {
        if (game.phase != GamePhase.DISCARD || game.winnerId != null) return game
        val pState = currentPlayerState(game) ?: return game
        if (pState.hand.isNotEmpty()) return game
        return endTurn(game.copy(log = game.log.take(40)))
    }

    fun canPlayLevel(player: PlayerState, level: String): Boolean {
        return when (level) {
            "heian" -> true
            "sentei" -> player.completedLevels.contains("heian")
            "superior" -> player.completedLevels.contains("sentei")
            else -> false
        }
    }

    // ─── Private helpers ───

    private fun cardLabel(card: GameCard): String = when (card.kind) {
        CardKind.WAZA -> card.waza?.name?.lowercase() ?: "waza"
        CardKind.KATA -> "kata"
        CardKind.REI -> "rei"
        CardKind.COMODIN -> card.sub ?: "comodín"
        CardKind.ESPECIAL -> card.sub ?: "especial"
    }

    private fun resolveDefense(game: Game, baseDmg: Int, unblockable: Boolean = false): Triple<Int, GameCard?, String?> {
        if (baseDmg <= 0 || unblockable) return Triple(baseDmg, null, null)
        val defender = opponentPlayerState(game) ?: return Triple(baseDmg, null, null)

        val blockCard = defender.hand.find { it.kind == CardKind.COMODIN && it.sub == "esquiva" }
            ?: defender.hand.find { it.kind == CardKind.WAZA && it.waza == WazaType.UKE }

        if (blockCard == null) return Triple(baseDmg, null, null)

        val baseReduction = if (blockCard.sub == "esquiva") 2 else 1
        val kataBonus = defender.completedKatas.size / 3
        val reduction = baseReduction + kataBonus
        val finalDmg = maxOf(0, baseDmg - reduction)
        val msg = "${defender.name} se defiende con ${cardLabel(blockCard)} (daño -$reduction)."

        return Triple(finalDmg, blockCard, msg)
    }

    private fun matchesKata(cards: List<GameCard>, kata: KataDef): Boolean {
        if (cards.size != kata.seq.size + 1) return false
        if (cards.first().kind != CardKind.REI) return false
        for (i in kata.seq.indices) {
            val c = cards[i + 1]
            if (c.kind == CardKind.COMODIN && c.sub == "fluidez") continue
            if (c.kind != CardKind.WAZA) return false
            if (c.waza != kata.seq[i]) return false
        }
        return true
    }

    private fun refillIfEmpty(game: Game): Triple<List<GameCard>, List<GameCard>, List<GameCard>> {
        var deck = game.deck
        var p1Discard = game.player1State?.discard ?: emptyList()
        var p2Discard = game.player2State?.discard ?: emptyList()

        if (deck.isEmpty()) {
            val all = p1Discard + p2Discard
            deck = all.shuffled(Random)
            p1Discard = emptyList()
            p2Discard = emptyList()
        }
        return Triple(deck, p1Discard, p2Discard)
    }

    private fun currentPlayerState(game: Game): PlayerState? {
        return when (game.currentPlayerId) {
            game.player1Id -> game.player1State
            game.player2Id -> game.player2State
            else -> null
        }
    }

    private fun opponentPlayerState(game: Game): PlayerState? {
        return when (game.currentPlayerId) {
            game.player1Id -> game.player2State
            game.player2Id -> game.player1State
            else -> null
        }
    }

    fun endTurn(game: Game): Game {
        val oldP = currentPlayerState(game) ?: return game
        val updatedP = oldP.copy(revealedToOpponent = false)
        val nextPlayerId = if (game.currentPlayerId == game.player1Id) game.player2Id else game.player1Id
        val nextPlayerState = if (game.currentPlayerId == game.player1Id) game.player2State else game.player1State
        val nextPhase = if ((nextPlayerState?.hand?.size ?: 0) >= HAND_LIMIT) GamePhase.ACTION else GamePhase.DRAW

        return game.copy(
            player1State = if (game.currentPlayerId == game.player1Id) updatedP else game.player1State,
            player2State = if (game.currentPlayerId == game.player2Id) updatedP else game.player2State,
            currentPlayerId = nextPlayerId,
            phase = nextPhase,
            turnNumber = game.turnNumber + 1
        )
    }
}
