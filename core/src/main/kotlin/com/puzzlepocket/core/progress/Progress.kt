package com.puzzlepocket.core.progress

import kotlin.math.floor
import kotlin.math.sqrt

/** One XP level system shared by all games. */
object Leveling {
    /** Level 1 at 0 XP, level 2 at 100, 3 at 400, 4 at 900 ... (100 * (level-1)²). */
    fun levelForXp(xp: Long): Int = floor(sqrt(xp.coerceAtLeast(0) / 100.0)).toInt() + 1

    fun xpForLevel(level: Int): Long = 100L * (level - 1) * (level - 1)

    /** 0f..1f progress inside the current level. */
    fun progressInLevel(xp: Long): Float {
        val level = levelForXp(xp)
        val start = xpForLevel(level)
        val end = xpForLevel(level + 1)
        return ((xp - start).toFloat() / (end - start)).coerceIn(0f, 1f)
    }
}

/** Daily play streak. Days are epoch days (LocalDate.toEpochDay()). */
object Streak {
    fun update(currentStreak: Int, lastPlayedDay: Long, today: Long): Int = when {
        lastPlayedDay == today -> currentStreak.coerceAtLeast(1)
        lastPlayedDay == today - 1 -> currentStreak + 1
        else -> 1
    }
}

/**
 * Points awarded at the end of a game. All games feed one point total and one XP bar.
 * Numbers are first guesses for balance; tune after playtesting.
 */
object Points {
    fun blockDrop(score: Long): Int = (score / 20).toInt().coerceAtLeast(1)

    fun merge(score: Long): Int = (score / 40).toInt().coerceAtLeast(1)

    fun sudoku(basePoints: Int, seconds: Long, mistakes: Int, hints: Int): Int {
        val timeBonus = ((900 - seconds) / 6).coerceAtLeast(0).toInt()
        return (basePoints + timeBonus - mistakes * 20 - hints * 25).coerceAtLeast(10)
    }

    fun slide(size: Int, moves: Int, seconds: Long): Int {
        val base = when (size) { 3 -> 40; 4 -> 120; else -> 300 }
        val par = size * size * size * 3
        val bonus = ((par - moves).coerceAtLeast(0) / 2) + ((300 - seconds) / 5).coerceAtLeast(0).toInt()
        return base + bonus
    }

    fun sort(level: Int, moves: Int, colors: Int): Int {
        val par = colors * 5
        return 20 + level * 2 + ((par - moves).coerceAtLeast(0) * 2)
    }

    fun carSort(level: Int, moves: Int, colors: Int): Int {
        val par = colors * 6
        return 25 + level * 2 + ((par - moves).coerceAtLeast(0) * 2)
    }

    fun memory(pairs: Int, moves: Int, seconds: Long): Int {
        val bonus = ((pairs * 2 - moves).coerceAtLeast(-pairs) * 5) + ((120 - seconds) / 3).coerceAtLeast(0).toInt()
        return (pairs * 10 + bonus).coerceAtLeast(10)
    }
}
