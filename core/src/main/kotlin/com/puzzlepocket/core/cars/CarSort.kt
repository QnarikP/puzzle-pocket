package com.puzzlepocket.core.cars

import kotlin.random.Random

/**
 * Car Sort: a parking lot of one-way lanes that all open onto the same road.
 *
 * - Each lane is a list from the back wall to the front (index last = the car next to the road).
 * - Tapping a lane drives its front car out, and every car of the same colour right behind it
 *   follows as a convoy, into another lane whose front car has that colour (or that is empty).
 * - A small side street ("bay") has single parking spots. Any one car can wait there,
 *   and leave it again for any lane that accepts it.
 * - The lot is sorted when every lane is empty or full of one colour, and the bay is empty.
 *
 * Colours are 1..colors. A bay spot holds 0 when it is free.
 */
class CarSort(lanes: List<List<Int>>, val capacity: Int, baySpots: Int) {
    private val lanes: MutableList<MutableList<Int>> = lanes.map { it.toMutableList() }.toMutableList()
    private val bay: MutableList<Int> = MutableList(baySpots) { 0 }
    private val history = ArrayDeque<Move>()

    /** One drive. Lanes are 0..laneCount-1, bay spots are laneCount + spot. */
    data class Move(val from: Int, val to: Int, val count: Int)

    var moves = 0
        private set

    val laneCount: Int get() = lanes.size
    val baySize: Int get() = bay.size
    fun lane(i: Int): List<Int> = lanes[i].toList()
    fun bay(spot: Int): Int = bay[spot]

    val isSolved: Boolean
        get() = bay.all { it == 0 } && lanes.all { isDone(it, capacity) }

    /** True for a lane that is full of one colour (shown as "done" in the UI). */
    fun isLaneDone(i: Int): Boolean = lanes[i].isNotEmpty() && isDone(lanes[i], capacity)

    private fun frontAt(slot: Int): Int =
        if (slot < laneCount) lanes[slot].lastOrNull() ?: 0 else bay[slot - laneCount]

    /** How many cars would drive from [from] to [to] (0 = not allowed). Slots: lanes, then bay spots. */
    fun carsToMove(from: Int, to: Int): Int {
        if (from == to || from !in 0 until laneCount + baySize || to !in 0 until laneCount + baySize) return 0
        val color = frontAt(from)
        if (color == 0) return 0
        if (to >= laneCount) {
            // a bay spot takes one car, and only from a lane
            return if (from < laneCount && bay[to - laneCount] == 0) 1 else 0
        }
        val dst = lanes[to]
        if (dst.size >= capacity) return 0
        if (dst.isNotEmpty() && dst.last() != color) return 0
        if (from >= laneCount) return 1
        val run = lanes[from].takeLastWhile { it == color }.size
        return minOf(run, capacity - dst.size)
    }

    /** Drives the convoy. Returns how many cars moved (0 = illegal, nothing changes). */
    fun drive(from: Int, to: Int): Int {
        val count = carsToMove(from, to)
        if (count == 0) return 0
        repeat(count) { put(to, take(from)) }
        history.addLast(Move(from, to, count))
        moves++
        return count
    }

    private fun take(slot: Int): Int =
        if (slot < laneCount) lanes[slot].removeAt(lanes[slot].lastIndex)
        else bay[slot - laneCount].also { bay[slot - laneCount] = 0 }

    private fun put(slot: Int, color: Int) {
        if (slot < laneCount) lanes[slot].add(color) else bay[slot - laneCount] = color
    }

    val canUndo: Boolean get() = history.isNotEmpty()

    fun undo(): Boolean {
        val m = history.removeLastOrNull() ?: return false
        repeat(m.count) { put(m.from, take(m.to)) }
        moves++ // undo still costs a move, same rule as Color Sort
        return true
    }

    /** Opens one more bay spot (offered as a rewarded-ad perk). Old move history stays valid. */
    fun addBaySpot() {
        bay.add(0)
    }

    companion object {
        const val CAPACITY = 4

        /** Car colours for a level number (1-based). Grows slowly, caps at 10. */
        fun colorsForLevel(level: Int): Int = (3 + (level - 1) / 5).coerceAtMost(10)

        /** One empty lane always; from level 15 the bay shrinks from 2 spots to 1. */
        fun baySpotsForLevel(level: Int): Int = if (level < 15) 2 else 1

        /**
         * Generates a solvable lot. Same level = same lot for everyone,
         * so level numbers can go on a leaderboard.
         */
        fun forLevel(level: Int): CarSort {
            val colors = colorsForLevel(level)
            val spots = baySpotsForLevel(level)
            val rng = Random(level * 104_729L + 31)
            repeat(60) {
                val cars = (1..colors).flatMap { c -> List(CAPACITY) { c } }.shuffled(rng)
                val lanes = cars.chunked(CAPACITY) + listOf(emptyList())
                val alreadySorted = lanes.all { isDone(it, CAPACITY) }
                if (!alreadySorted && CarSolver.isSolvable(lanes, CAPACITY, spots)) return CarSort(lanes, CAPACITY, spots)
            }
            // Very unlikely fallback: a second empty lane makes any shuffle easy.
            val cars = (1..colors).flatMap { c -> List(CAPACITY) { c } }.shuffled(rng)
            return CarSort(cars.chunked(CAPACITY) + listOf(emptyList(), emptyList()), CAPACITY, spots)
        }

        internal fun isDone(lane: List<Int>, capacity: Int) =
            lane.isEmpty() || (lane.size == capacity && lane.all { it == lane[0] })
    }
}

/** Depth-first search with a visited set. Used only to check generated levels. */
object CarSolver {
    fun isSolvable(start: List<List<Int>>, capacity: Int, baySpots: Int, nodeLimit: Int = 150_000): Boolean {
        val seen = HashSet<String>()
        var nodes = 0

        // State: lanes + a sorted list of the cars waiting in the bay (spots are interchangeable).
        fun key(lanes: List<List<Int>>, bay: List<Int>) =
            lanes.map { it.joinToString(",") }.sorted().joinToString("|") + "#" + bay.sorted().joinToString(",")

        fun dfs(lanes: List<List<Int>>, bay: List<Int>): Boolean {
            if (bay.isEmpty() && lanes.all { CarSort.isDone(it, capacity) }) return true
            if (++nodes > nodeLimit) return false
            if (!seen.add(key(lanes, bay))) return false

            // 1) bay car back into a lane
            for ((bi, color) in bay.withIndex()) {
                for (to in lanes.indices) {
                    val dst = lanes[to]
                    if (dst.size >= capacity || (dst.isNotEmpty() && dst.last() != color)) continue
                    val next = lanes.toMutableList().also { it[to] = dst + color }
                    if (dfs(next, bay.filterIndexed { i, _ -> i != bi })) return true
                }
            }
            // 2) lane convoy into another lane
            for (from in lanes.indices) {
                val src = lanes[from]
                if (src.isEmpty() || CarSort.isDone(src, capacity)) continue
                val color = src.last()
                val uniform = src.all { it == color }
                for (to in lanes.indices) {
                    if (to == from) continue
                    val dst = lanes[to]
                    if (dst.size >= capacity || (dst.isNotEmpty() && dst.last() != color)) continue
                    if (dst.isEmpty() && uniform) continue // pointless: same lane, new place
                    val run = minOf(src.takeLastWhile { it == color }.size, capacity - dst.size)
                    val next = lanes.toMutableList()
                    next[from] = src.dropLast(run)
                    next[to] = dst + List(run) { color }
                    if (dfs(next, bay)) return true
                }
            }
            // 3) front car into a free bay spot
            if (bay.size < baySpots) {
                for (from in lanes.indices) {
                    val src = lanes[from]
                    if (src.isEmpty() || CarSort.isDone(src, capacity)) continue
                    val next = lanes.toMutableList().also { it[from] = src.dropLast(1) }
                    if (dfs(next, bay + src.last())) return true
                }
            }
            return false
        }
        return dfs(start, emptyList())
    }
}
