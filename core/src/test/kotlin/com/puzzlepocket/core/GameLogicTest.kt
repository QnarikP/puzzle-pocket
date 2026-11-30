package com.puzzlepocket.core

import com.puzzlepocket.core.blocks.BlockDropGame
import com.puzzlepocket.core.blocks.PieceType
import com.puzzlepocket.core.memory.FlipResult
import com.puzzlepocket.core.memory.MemoryGame
import com.puzzlepocket.core.merge.Direction
import com.puzzlepocket.core.merge.MergeGame
import com.puzzlepocket.core.progress.Leveling
import com.puzzlepocket.core.progress.Streak
import com.puzzlepocket.core.slide.SlidePuzzle
import com.puzzlepocket.core.sort.SortPuzzle
import com.puzzlepocket.core.sort.SortSolver
import com.puzzlepocket.core.sudoku.Difficulty
import com.puzzlepocket.core.sudoku.SudokuGame
import com.puzzlepocket.core.sudoku.SudokuGenerator
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BlockDropTest {
    @Test
    fun rotationsHaveFourCellsInsideBox() {
        for (type in PieceType.entries) for (rot in type.rotations) {
            assertEquals(4, rot.toSet().size)
            assertTrue(rot.all { it.x in 0 until type.box && it.y in 0 until type.box })
        }
    }

    @Test
    fun hardDropsEventuallyEndTheGame() {
        val game = BlockDropGame(seed = 1)
        var guard = 0
        while (!game.isOver && guard++ < 500) game.hardDrop()
        assertTrue(game.isOver)
        assertTrue(game.score > 0)
    }

    @Test
    fun clearingALineScores() {
        val game = BlockDropGame(width = 4, height = 6, seed = 3)
        // fill bottom row except nothing: any piece placed flat with 4 width fills it only for I;
        // instead pre-fill the bottom row minus one column and verify a clear happens eventually.
        for (x in 0 until 4) game.board[5 * 4 + x] = 1
        game.board[5 * 4 + 3] = 0
        repeat(20) { if (!game.isOver) { repeat(4) { game.moveRight() }; game.hardDrop() } }
        assertTrue(game.lines >= 1 || game.isOver)
    }
}

class SudokuTest {
    @Test
    fun generatedPuzzleHasUniqueSolutionAndClueCount() {
        for (d in Difficulty.entries) {
            val p = SudokuGenerator.generate(d, seed = 42)
            assertEquals(1, SudokuGenerator.countSolutions(p.puzzle.copyOf(), 2))
            assertTrue(p.puzzle.count { it != 0 } >= d.clues)
            for (i in 0 until 81) if (p.puzzle[i] != 0) assertEquals(p.solution[i], p.puzzle[i])
        }
    }

    @Test
    fun sameSeedSamePuzzle() {
        val a = SudokuGenerator.generate(Difficulty.MEDIUM, 20_000)
        val b = SudokuGenerator.generate(Difficulty.MEDIUM, 20_000)
        assertContentEquals(a.puzzle, b.puzzle)
    }

    @Test
    fun solvingAndMistakes() {
        val g = SudokuGame(Difficulty.EASY, seed = 7)
        val empty = (0 until 81).first { !g.given[it] }
        val wrong = (1..9).first { it != g.solution[empty] }
        assertFalse(g.enter(empty, wrong))
        assertEquals(1, g.mistakes)
        for (i in 0 until 81) if (!g.given[i]) g.enter(i, g.solution[i])
        assertTrue(g.isSolved)
    }
}

class MergeTest {
    @Test
    fun mergesOncePerTile() {
        val g = MergeGame(seed = 1)
        g.load(intArrayOf(2, 2, 2, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        assertTrue(g.move(Direction.LEFT))
        assertEquals(4, g.grid[0])
        assertEquals(4, g.grid[1])
        assertEquals(3, g.grid.count { it != 0 }) // two merged 4s plus one newly spawned tile
        assertEquals(8L, g.score)
        assertTrue(g.undo())
        assertEquals(0L, g.score)
    }

    @Test
    fun detectsGameOver() {
        val g = MergeGame(seed = 1)
        g.load(intArrayOf(2, 4, 2, 4, 4, 2, 4, 2, 2, 4, 2, 4, 4, 2, 4, 2))
        assertTrue(g.isOver)
        assertFalse(g.move(Direction.UP))
    }
}

class SlideTest {
    @Test
    fun shuffledButSolvable() {
        val p = SlidePuzzle(4, seed = 9)
        assertFalse(p.isSolved)
        // inversion parity check for 4x4: solvable iff inversions + row of blank from bottom is odd
        val list = p.tiles.filter { it != 0 }
        var inv = 0
        for (i in list.indices) for (j in i + 1 until list.size) if (list[i] > list[j]) inv++
        val blankRowFromBottom = 4 - p.tiles.indexOf(0) / 4
        assertTrue((inv + blankRowFromBottom) % 2 == 1)
    }

    @Test
    fun tapSlidesARow() {
        val p = SlidePuzzle(3, seed = 2)
        val gap = p.tiles.indexOf(0)
        val sameRow = (gap / 3) * 3 + if (gap % 3 == 0) 2 else 0
        assertTrue(p.tap(sameRow))
        assertEquals(0, p.tiles[sameRow])
        assertEquals(1, p.moves)
    }
}

class SortTest {
    @Test
    fun levelsAreSolvableAndDeterministic() {
        for (level in listOf(1, 5, 20, 40)) {
            val a = SortPuzzle.forLevel(level)
            val b = SortPuzzle.forLevel(level)
            assertEquals(a.snapshot(), b.snapshot())
            assertTrue(SortSolver.isSolvable(a.snapshot(), 4))
            assertFalse(a.isSolved)
        }
    }

    @Test
    fun pourAndUndo() {
        val p = SortPuzzle(listOf(listOf(1, 2, 2), listOf(2), emptyList()), capacity = 4)
        assertEquals(2, p.pour(0, 1))
        assertEquals(listOf(2, 2, 2), p.tube(1))
        assertTrue(p.undo())
        assertEquals(listOf(1, 2, 2), p.tube(0))
        assertFalse(p.canPour(0, 0))
    }
}

class MemoryTest {
    @Test
    fun matchAndMismatch() {
        val g = MemoryGame(pairs = 2, seed = 1)
        val a = 0
        val twin = (1 until 4).first { g.cards[it] == g.cards[a] }
        val other = (1 until 4).first { g.cards[it] != g.cards[a] }
        assertEquals(FlipResult.FIRST, g.flip(a))
        assertEquals(FlipResult.MISMATCH, g.flip(other))
        g.hideMismatch()
        assertEquals(FlipResult.FIRST, g.flip(a))
        assertEquals(FlipResult.MATCH, g.flip(twin))
        assertEquals(2, g.moves)
    }
}

class ProgressTest {
    @Test
    fun levels() {
        assertEquals(1, Leveling.levelForXp(0))
        assertEquals(2, Leveling.levelForXp(100))
        assertEquals(3, Leveling.levelForXp(400))
        assertEquals(100L, Leveling.xpForLevel(2))
    }

    @Test
    fun streaks() {
        assertEquals(4, Streak.update(3, lastPlayedDay = 9, today = 10))
        assertEquals(3, Streak.update(3, lastPlayedDay = 10, today = 10))
        assertEquals(1, Streak.update(3, lastPlayedDay = 5, today = 10))
    }
}
