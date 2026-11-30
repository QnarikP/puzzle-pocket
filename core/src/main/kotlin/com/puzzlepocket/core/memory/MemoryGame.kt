package com.puzzlepocket.core.memory

import kotlin.random.Random

enum class FlipResult { IGNORED, FIRST, MATCH, MISMATCH }

/** Card matching game. Each symbol id (0 until pairs) appears twice. */
class MemoryGame(val pairs: Int = 8, seed: Long = Random.nextLong()) {
    val cards: List<Int> = (0 until pairs).flatMap { listOf(it, it) }.shuffled(Random(seed))
    val faceUp = BooleanArray(cards.size)
    val matched = BooleanArray(cards.size)

    var moves = 0
        private set
    private var first: Int? = null
    private var pendingMismatch: Pair<Int, Int>? = null

    val isComplete: Boolean get() = matched.all { it }
    val hasPendingMismatch: Boolean get() = pendingMismatch != null

    fun flip(index: Int): FlipResult {
        if (pendingMismatch != null) hideMismatch()
        if (matched[index] || faceUp[index]) return FlipResult.IGNORED
        faceUp[index] = true
        val f = first
        if (f == null) {
            first = index
            return FlipResult.FIRST
        }
        first = null
        moves++
        return if (cards[f] == cards[index]) {
            matched[f] = true
            matched[index] = true
            FlipResult.MATCH
        } else {
            pendingMismatch = f to index
            FlipResult.MISMATCH
        }
    }

    /** Turns the two non-matching cards face down again (UI calls this after a short delay). */
    fun hideMismatch() {
        val (a, b) = pendingMismatch ?: return
        faceUp[a] = false
        faceUp[b] = false
        pendingMismatch = null
    }
}
