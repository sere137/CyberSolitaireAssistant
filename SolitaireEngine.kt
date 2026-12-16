package com.example.cybersolitaire

enum class Suit { HEARTS, DIAMONDS, CLUBS, SPADES }

data class Card(
    val rank: Int, // Ace=1, King=13
    val suit: Suit,
    val faceUp: Boolean = true
) {
    init { require(rank in 1..13) }
    val isRed: Boolean get() = suit == Suit.HEARTS || suit == Suit.DIAMONDS
}

data class GameState(
    val stock: List<Card>,
    val waste: List<Card>,
    val tableau: List<List<Card>>,
    val foundations: Map<Suit, Int> = Suit.values().associateWith { 0 }
)

enum class MoveType {
    DRAW, RECYCLE, WASTE_TO_TABLEAU, WASTE_TO_FOUNDATION,
    TABLEAU_TO_TABLEAU, TABLEAU_TO_FOUNDATION
}

data class Move(
    val type: MoveType,
    val from: Int = -1,
    val to: Int = -1,
    val count: Int = 1
)

data class SuggestedMove(
    val move: Move,
    val score: Int,
    val explanation: String
)

object SolitaireEngine {
    private fun canStack(card: Card, target: Card) =
        card.isRed != target.isRed && card.rank == target.rank - 1

    private fun canFoundation(card: Card, state: GameState) =
        card.rank == (state.foundations[card.suit] ?: 0) + 1

    fun legalMoves(state: GameState): List<Move> {
        val moves = mutableListOf<Move>()

        if (state.stock.isNotEmpty()) moves += Move(MoveType.DRAW)
        else if (state.waste.isNotEmpty()) moves += Move(MoveType.RECYCLE)

        state.waste.lastOrNull()?.let { card ->
            if (canFoundation(card, state))
                moves += Move(MoveType.WASTE_TO_FOUNDATION)

            state.tableau.forEachIndexed { index, pile ->
                val target = pile.lastOrNull()
                if ((target == null && card.rank == 13) ||
                    (target != null && target.faceUp && canStack(card, target))) {
                    moves += Move(MoveType.WASTE_TO_TABLEAU, to = index)
                }
            }
        }

        state.tableau.forEachIndexed { from, pile ->
            pile.forEachIndexed { index, card ->
                if (!card.faceUp) return@forEachIndexed
                val moving = pile.drop(index)
                val valid = moving.zipWithNext().all { (a, b) -> canStack(b, a) }
                if (!valid) return@forEachIndexed

                if (index == pile.lastIndex && canFoundation(card, state))
                    moves += Move(MoveType.TABLEAU_TO_FOUNDATION, from = from)

                state.tableau.forEachIndexed { to, targetPile ->
                    if (from == to) return@forEachIndexed
                    val target = targetPile.lastOrNull()
                    if ((target == null && card.rank == 13) ||
                        (target != null && target.faceUp && canStack(card, target))) {
                        moves += Move(MoveType.TABLEAU_TO_TABLEAU, from, to, moving.size)
                    }
                }
            }
        }
        return moves
    }

    fun apply(state: GameState, move: Move): GameState {
        val stock = state.stock.toMutableList()
        val waste = state.waste.toMutableList()
        val tableau = state.tableau.map { it.toMutableList() }
        val foundations = state.foundations.toMutableMap()

        when (move.type) {
            MoveType.DRAW -> {
                require(stock.isNotEmpty())
                waste += stock.removeAt(stock.lastIndex).copy(faceUp = true)
            }
            MoveType.RECYCLE -> {
                require(stock.isEmpty() && waste.isNotEmpty())
                stock.addAll(waste.asReversed())
                waste.clear()
            }
            MoveType.WASTE_TO_TABLEAU -> {
                val c = waste.removeAt(waste.lastIndex)
                tableau[move.to].add(c)
            }
            MoveType.WASTE_TO_FOUNDATION -> {
                val c = waste.removeAt(waste.lastIndex)
                foundations[c.suit] = c.rank
            }
            MoveType.TABLEAU_TO_FOUNDATION -> {
                val pile = tableau[move.from]
                val c = pile.removeAt(pile.lastIndex)
                foundations[c.suit] = c.rank
                revealTop(pile)
            }
            MoveType.TABLEAU_TO_TABLEAU -> {
                val source = tableau[move.from]
                val moving = source.takeLast(move.count)
                repeat(move.count) { source.removeAt(source.lastIndex) }
                tableau[move.to].addAll(moving)
                revealTop(source)
            }
        }
        return GameState(stock, waste, tableau, foundations)
    }

    private fun revealTop(pile: MutableList<Card>) {
        if (pile.isNotEmpty() && !pile.last().faceUp) {
            pile[pile.lastIndex] = pile.last().copy(faceUp = true)
        }
    }
}

object SmartSolver {
    fun rankedMoves(state: GameState): List<SuggestedMove> =
        SolitaireEngine.legalMoves(state).map { move ->
            val score = when (move.type) {
                MoveType.TABLEAU_TO_FOUNDATION -> 80
                MoveType.WASTE_TO_FOUNDATION -> 75
                MoveType.WASTE_TO_TABLEAU -> 30
                MoveType.DRAW -> 5
                MoveType.RECYCLE -> -5
                MoveType.TABLEAU_TO_TABLEAU -> {
                    val source = state.tableau[move.from]
                    val remaining = source.size - move.count
                    20 +
                        if (remaining > 0 && !source[remaining - 1].faceUp) 100 else 0 +
                        if (state.tableau[move.to].isEmpty()) 45 else 0
                }
            }
            val explanation = when (move.type) {
                MoveType.TABLEAU_TO_FOUNDATION,
                MoveType.WASTE_TO_FOUNDATION -> "نقل ورقة إلى الأساس."
                MoveType.WASTE_TO_TABLEAU -> "نقل الورقة المكشوفة إلى عمود مناسب."
                MoveType.DRAW -> "سحب ورقة واحدة من المخزون."
                MoveType.RECYCLE -> "إعادة تدوير أوراق المخزون."
                MoveType.TABLEAU_TO_TABLEAU -> {
                    val remaining = state.tableau[move.from].size - move.count
                    when {
                        remaining > 0 && !state.tableau[move.from][remaining - 1].faceUp ->
                            "كشف ورقة مخفية."
                        state.tableau[move.to].isEmpty() -> "فتح عمود فارغ."
                        else -> "ترتيب الأوراق بين الأعمدة."
                    }
                }
            }
            SuggestedMove(move, score, explanation)
        }.sortedByDescending { it.score }
}
