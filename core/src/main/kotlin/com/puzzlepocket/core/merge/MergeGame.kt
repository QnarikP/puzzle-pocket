package com.puzzlepocket.core.merge

import kotlin.random.Random

enum class Direction { UP, DOWN, LEFT, RIGHT }

/** Slide-and-merge number puzzle ("Merge Tiles"). */
class MergeGame(val size: Int = 4, seed: Long = Random.nextLong(), val goal: Int = 2048) {
    private val rng = Random(seed)

    /** Row-major tile values, 0 = empty. */
    var grid = IntArray(size * size)
        private set
    var score = 0L
        private set
    var reachedGoal = false
        private set

    /** Cell that got the newest tile (for a "pop in" animation), -1 if none. */
    var lastSpawn = -1
        private set
    /** Cells that were produced by a merge in the last move (for a "bump" animation). */
    var lastMerged: Set<Int> = emptySet()
        private set

    private var undoGrid: IntArray? = null
    private var undoScore = 0L

    val bestTile: Int get() = grid.max()
    val canUndo: Boolean get() = undoGrid != null
    val isOver: Boolean get() = !canMove()

    init {
        spawn(); spawn()
    }

    /** Test helper / restore. */
    fun load(values: IntArray, score: Long = 0) {
        require(values.size == size * size)
        grid = values.copyOf()
        this.score = score
        undoGrid = null
    }

    fun move(dir: Direction): Boolean {
        val before = grid.copyOf()
        val beforeScore = score
        var moved = false
        val merges = HashSet<Int>()
        for (line in 0 until size) {
            val idx = lineIndices(dir, line)
            val values = idx.map { grid[it] }.filter { it != 0 }
            val merged = ArrayList<Int>(size)
            var i = 0
            while (i < values.size) {
                if (i + 1 < values.size && values[i] == values[i + 1]) {
                    val v = values[i] * 2
                    merges += idx[merged.size]
                    merged += v
                    score += v
                    if (v >= goal) reachedGoal = true
                    i += 2
                } else {
                    merged += values[i]
                    i++
                }
            }
            for (k in 0 until size) {
                val v = merged.getOrElse(k) { 0 }
                if (grid[idx[k]] != v) moved = true
                grid[idx[k]] = v
            }
        }
        if (moved) {
            lastMerged = merges
            undoGrid = before
            undoScore = beforeScore
            spawn()
        }
        return moved
    }

    /** One-step undo (the app offers it as a rewarded-ad perk). */
    fun undo(): Boolean {
        val prev = undoGrid ?: return false
        grid = prev
        score = undoScore
        undoGrid = null
        lastSpawn = -1
        lastMerged = emptySet()
        return true
    }

    fun canMove(): Boolean {
        if (grid.any { it == 0 }) return true
        for (r in 0 until size) for (c in 0 until size) {
            val v = grid[r * size + c]
            if (c + 1 < size && grid[r * size + c + 1] == v) return true
            if (r + 1 < size && grid[(r + 1) * size + c] == v) return true
        }
        return false
    }

    /** Indices of one row/column ordered from the side tiles move toward. */
    private fun lineIndices(dir: Direction, line: Int): IntArray = IntArray(size) { k ->
        when (dir) {
            Direction.LEFT -> line * size + k
            Direction.RIGHT -> line * size + (size - 1 - k)
            Direction.UP -> k * size + line
            Direction.DOWN -> (size - 1 - k) * size + line
        }
    }

    private fun spawn() {
        val empty = grid.indices.filter { grid[it] == 0 }
        if (empty.isEmpty()) return
        val cell = empty.random(rng)
        grid[cell] = if (rng.nextInt(10) == 0) 4 else 2
        lastSpawn = cell
    }
}
