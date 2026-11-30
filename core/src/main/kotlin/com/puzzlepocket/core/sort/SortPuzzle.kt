package com.puzzlepocket.core.sort

import kotlin.random.Random

/**
 * Colour sort puzzle: pour balls between tubes until every tube holds one colour.
 * Each tube is a list from bottom to top. Colours are 1..colors.
 */
class SortPuzzle(initial: List<List<Int>>, val capacity: Int) {
    private val tubes: MutableList<MutableList<Int>> = initial.map { it.toMutableList() }.toMutableList()
    private val history = ArrayDeque<Pair<Int, Int>>() // (from, to) with count stored separately
    private val historyCounts = ArrayDeque<Int>()

    var moves = 0
        private set

    val tubeCount: Int get() = tubes.size
    fun tube(i: Int): List<Int> = tubes[i]
    fun snapshot(): List<List<Int>> = tubes.map { it.toList() }

    val isSolved: Boolean
        get() = tubes.all { it.isEmpty() || (it.size == capacity && it.all { b -> b == it[0] }) }

    fun canPour(from: Int, to: Int): Boolean {
        if (from == to) return false
        val src = tubes[from]
        val dst = tubes[to]
        if (src.isEmpty() || dst.size >= capacity) return false
        return dst.isEmpty() || dst.last() == src.last()
    }

    /** Pours the top run of same-coloured balls. Returns how many moved (0 = illegal). */
    fun pour(from: Int, to: Int): Int {
        if (!canPour(from, to)) return 0
        val src = tubes[from]
        val dst = tubes[to]
        val color = src.last()
        var moved = 0
        while (src.isNotEmpty() && src.last() == color && dst.size < capacity) {
            dst.add(src.removeAt(src.lastIndex))
            moved++
        }
        history.addLast(from to to)
        historyCounts.addLast(moved)
        moves++
        return moved
    }

    fun undo(): Boolean {
        val (from, to) = history.removeLastOrNull() ?: return false
        val count = historyCounts.removeLast()
        repeat(count) { tubes[from].add(tubes[to].removeAt(tubes[to].lastIndex)) }
        moves++ // undo still costs a move, keeps scoring honest
        return true
    }

    val canUndo: Boolean get() = history.isNotEmpty()

    /** Adds an empty tube (offered as a rewarded-ad perk). */
    fun addEmptyTube() {
        tubes.add(mutableListOf())
    }

    companion object {
        /** Colours and empty tubes for a level number (1-based). Grows slowly, caps at 12 colours. */
        fun colorsForLevel(level: Int): Int = (3 + (level - 1) / 4).coerceAtMost(12)

        /**
         * Generates a solvable puzzle. Same level = same puzzle for everyone,
         * so level numbers can go on a leaderboard.
         */
        fun forLevel(level: Int, capacity: Int = 4): SortPuzzle {
            val colors = colorsForLevel(level)
            val rng = Random(level * 7919L + 17)
            repeat(40) {
                val balls = (1..colors).flatMap { c -> List(capacity) { c } }.shuffled(rng)
                val tubes = balls.chunked(capacity) + listOf(emptyList(), emptyList())
                val alreadySorted = tubes.all { t -> t.isEmpty() || t.all { it == t[0] } }
                if (!alreadySorted && SortSolver.isSolvable(tubes, capacity)) return SortPuzzle(tubes, capacity)
            }
            // Extremely unlikely fallback: a third empty tube makes it much easier.
            val balls = (1..colors).flatMap { c -> List(capacity) { c } }.shuffled(rng)
            return SortPuzzle(balls.chunked(capacity) + listOf(emptyList(), emptyList(), emptyList()), capacity)
        }
    }
}

/** Depth-first search with a visited set. Used only to check generated levels. */
object SortSolver {
    fun isSolvable(start: List<List<Int>>, capacity: Int, nodeLimit: Int = 200_000): Boolean {
        val seen = HashSet<String>()
        var nodes = 0
        fun key(state: List<List<Int>>) = state.map { it.joinToString(",") }.sorted().joinToString("|")
        fun solved(state: List<List<Int>>) =
            state.all { it.isEmpty() || (it.size == capacity && it.all { b -> b == it[0] }) }

        fun dfs(state: List<List<Int>>): Boolean {
            if (solved(state)) return true
            if (++nodes > nodeLimit) return false
            if (!seen.add(key(state))) return false
            for (from in state.indices) {
                val src = state[from]
                if (src.isEmpty()) continue
                // skip moving a finished tube or a uniform tube into an empty one
                val uniform = src.all { it == src[0] }
                for (to in state.indices) {
                    if (to == from) continue
                    val dst = state[to]
                    if (dst.size >= capacity) continue
                    if (dst.isNotEmpty() && dst.last() != src.last()) continue
                    if (dst.isEmpty() && uniform) continue
                    val color = src.last()
                    val s = src.toMutableList()
                    val d = dst.toMutableList()
                    while (s.isNotEmpty() && s.last() == color && d.size < capacity) d.add(s.removeAt(s.lastIndex))
                    val next = state.toMutableList()
                    next[from] = s
                    next[to] = d
                    if (dfs(next)) return true
                }
            }
            return false
        }
        return dfs(start)
    }
}
