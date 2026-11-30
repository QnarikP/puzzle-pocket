package com.puzzlepocket.core.slide

import kotlin.random.Random

/** Sliding number puzzle. Tiles 1..n²-1, 0 is the gap. Solved = in order with the gap last. */
class SlidePuzzle(val size: Int = 4, seed: Long = Random.nextLong()) {
    val tiles = IntArray(size * size) { if (it == size * size - 1) 0 else it + 1 }
    var moves = 0
        private set

    init {
        require(size in 3..6)
        // Shuffle by making random legal moves, so the puzzle is always solvable.
        val rng = Random(seed)
        var previousGap = -1
        do {
            repeat(size * size * 25) {
                val gap = tiles.indexOf(0)
                val options = neighbors(gap).filter { it != previousGap }
                val pick = options.random(rng)
                swap(gap, pick)
                previousGap = gap
            }
        } while (isSolved)
    }

    val isSolved: Boolean
        get() = (0 until size * size - 1).all { tiles[it] == it + 1 }

    /**
     * Taps the tile at [index]. Any tile in the same row/column as the gap slides
     * (pushing the tiles between it and the gap). Returns true if something moved.
     */
    fun tap(index: Int): Boolean {
        if (isSolved) return false
        val gap = tiles.indexOf(0)
        val (gr, gc) = gap / size to gap % size
        val (tr, tc) = index / size to index % size
        val step = when {
            index == gap -> return false
            tr == gr -> if (tc < gc) -1 else 1
            tc == gc -> if (tr < gr) -size else size
            else -> return false
        }
        var g = gap
        while (g != index) {
            swap(g, g + step)
            g += step
        }
        moves++
        return true
    }

    private fun neighbors(i: Int): List<Int> {
        val n = size // note: inside buildList, `size` would mean the list's size
        val r = i / n
        val c = i % n
        val result = ArrayList<Int>(4)
        if (r > 0) result.add(i - n)
        if (r < n - 1) result.add(i + n)
        if (c > 0) result.add(i - 1)
        if (c < n - 1) result.add(i + 1)
        return result
    }

    private fun swap(a: Int, b: Int) {
        val t = tiles[a]; tiles[a] = tiles[b]; tiles[b] = t
    }
}
