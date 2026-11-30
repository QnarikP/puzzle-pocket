package com.puzzlepocket.core.sudoku

import kotlin.random.Random

enum class Difficulty(val clues: Int, val basePoints: Int) {
    EASY(40, 100),
    MEDIUM(32, 200),
    HARD(27, 350),
}

/** 81 cells, row-major, 0 = empty. */
class SudokuPuzzle(val puzzle: IntArray, val solution: IntArray)

object SudokuGenerator {

    /** Builds a puzzle with exactly one solution. Same seed + difficulty = same puzzle. */
    fun generate(difficulty: Difficulty, seed: Long): SudokuPuzzle {
        val rng = Random(seed)
        val solution = IntArray(81)
        fillGrid(solution, rng)

        val puzzle = solution.copyOf()
        var filled = 81
        for (idx in (0 until 81).shuffled(rng)) {
            if (filled <= difficulty.clues) break
            val keep = puzzle[idx]
            puzzle[idx] = 0
            if (countSolutions(puzzle.copyOf(), 2) != 1) {
                puzzle[idx] = keep
            } else {
                filled--
            }
        }
        return SudokuPuzzle(puzzle, solution)
    }

    fun isValidPlacement(grid: IntArray, idx: Int, value: Int): Boolean =
        candidates(grid, idx) and (1 shl value) != 0

    /** Counts solutions up to [limit] (stops early). Modifies [grid]. */
    fun countSolutions(grid: IntArray, limit: Int): Int {
        // choose the empty cell with the fewest candidates (fast in practice)
        var bestIdx = -1
        var bestMask = 0
        var bestCount = 10
        for (i in 0 until 81) {
            if (grid[i] != 0) continue
            val mask = candidates(grid, i)
            val count = Integer.bitCount(mask)
            if (count == 0) return 0
            if (count < bestCount) {
                bestIdx = i; bestMask = mask; bestCount = count
                if (count == 1) break
            }
        }
        if (bestIdx == -1) return 1
        var total = 0
        for (v in 1..9) {
            if (bestMask and (1 shl v) == 0) continue
            grid[bestIdx] = v
            total += countSolutions(grid, limit - total)
            if (total >= limit) break
        }
        grid[bestIdx] = 0
        return total
    }

    private fun fillGrid(grid: IntArray, rng: Random): Boolean {
        val idx = grid.indexOfFirst { it == 0 }
        if (idx == -1) return true
        val mask = candidates(grid, idx)
        for (v in (1..9).shuffled(rng)) {
            if (mask and (1 shl v) == 0) continue
            grid[idx] = v
            if (fillGrid(grid, rng)) return true
        }
        grid[idx] = 0
        return false
    }

    /** Bit v set (1..9) when v can be placed at idx. */
    private fun candidates(grid: IntArray, idx: Int): Int {
        val r = idx / 9
        val c = idx % 9
        var used = 0
        for (k in 0 until 9) {
            used = used or (1 shl grid[r * 9 + k]) or (1 shl grid[k * 9 + c])
        }
        val br = r / 3 * 3
        val bc = c / 3 * 3
        for (dr in 0 until 3) for (dc in 0 until 3) used = used or (1 shl grid[(br + dr) * 9 + bc + dc])
        return 0x3FE and used.inv()
    }
}

/** Play state for one Sudoku game. */
class SudokuGame(val difficulty: Difficulty, seed: Long, val maxMistakes: Int = 3) {
    private val source = SudokuGenerator.generate(difficulty, seed)
    val solution: IntArray = source.solution
    val given: BooleanArray = BooleanArray(81) { source.puzzle[it] != 0 }
    val cells: IntArray = source.puzzle.copyOf()

    var mistakes = 0
        private set
    var hintsUsed = 0
        private set

    val isSolved: Boolean get() = cells.contentEquals(solution)
    val isLost: Boolean get() = mistakes >= maxMistakes

    /** Enters a number. Returns true if it is correct. Wrong numbers stay visible (shown in red). */
    fun enter(idx: Int, value: Int): Boolean {
        if (given[idx] || isLost || isSolved) return false
        cells[idx] = value
        val ok = solution[idx] == value
        if (!ok) mistakes++
        return ok
    }

    fun erase(idx: Int) {
        if (!given[idx]) cells[idx] = 0
    }

    fun isWrong(idx: Int): Boolean = cells[idx] != 0 && cells[idx] != solution[idx]

    /** Fills the selected cell (or a random unsolved cell). Returns the filled index. */
    fun hint(preferred: Int? = null, rng: Random = Random): Int? {
        val target = preferred?.takeIf { cells[it] != solution[it] }
            ?: (0 until 81).filter { cells[it] != solution[it] }.randomOrNull(rng)
            ?: return null
        cells[target] = solution[target]
        hintsUsed++
        return target
    }

    /** How many of [value] are placed correctly (used to dim finished digits on the keypad). */
    fun countPlaced(value: Int): Int = (0 until 81).count { cells[it] == value && solution[it] == value }
}
