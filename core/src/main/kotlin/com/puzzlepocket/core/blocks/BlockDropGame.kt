package com.puzzlepocket.core.blocks

import kotlin.random.Random

/** A cell offset inside a piece's bounding box. */
data class Cell(val x: Int, val y: Int)

/**
 * The seven four-cell shapes used by falling-block puzzles.
 * [box] is the size of the rotation box; [color] is an index into the UI palette (1..7).
 */
enum class PieceType(val box: Int, val color: Int, base: List<Pair<Int, Int>>) {
    I(4, 1, listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)),
    O(2, 2, listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1)),
    T(3, 3, listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1)),
    S(3, 4, listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1)),
    Z(3, 5, listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1)),
    J(3, 6, listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1)),
    L(3, 7, listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1));

    /** Cells for each of the 4 rotations (clockwise). */
    val rotations: List<List<Cell>> = run {
        var cells = base.map { Cell(it.first, it.second) }
        List(4) {
            val current = cells
            cells = cells.map { Cell(box - 1 - it.y, it.x) }
            current
        }
    }
}

data class Piece(val type: PieceType, val rotation: Int, val x: Int, val y: Int) {
    fun cells(): List<Cell> = type.rotations[rotation].map { Cell(it.x + x, it.y + y) }
}

/**
 * Falling-block puzzle ("Block Drop"). Pure logic, no timing: the UI calls [tick]
 * every [dropIntervalMs] milliseconds.
 */
class BlockDropGame(
    val width: Int = 10,
    val height: Int = 20,
    seed: Long = Random.nextLong(),
) {
    private val rng = Random(seed)
    private val bag = ArrayDeque<PieceType>()

    /** Row-major board. 0 = empty, otherwise a [PieceType.color]. */
    val board = IntArray(width * height)

    var current: Piece = spawnPiece(nextFromBag())
        private set
    var next: PieceType = nextFromBag()
        private set

    var score = 0L
        private set
    var lines = 0
        private set
    var isOver = false
        private set
    /** Highest number of lines cleared with a single piece in this game. */
    var bestMultiClear = 0
        private set
    /** Number of pieces locked so far. */
    var piecesPlaced = 0
        private set

    /** Rows (before shifting) cleared by the last locked piece; empty if none. */
    var lastClearedRows: List<Int> = emptyList()
        private set
    /** Increases every time lines are cleared, so the UI can trigger an effect once. */
    var clearEvents = 0
        private set

    val level: Int get() = lines / 10 + 1

    fun dropIntervalMs(): Long = maxOf(90L, 800L - (level - 1) * 70L)

    fun cellAt(x: Int, y: Int): Int = board[y * width + x]

    fun moveLeft(): Boolean = tryMove(current.copy(x = current.x - 1))

    fun moveRight(): Boolean = tryMove(current.copy(x = current.x + 1))

    /** Rotates clockwise, nudging sideways ("wall kick") if the plain rotation is blocked. */
    fun rotate(): Boolean {
        if (isOver || current.type == PieceType.O) return false
        val rotated = current.copy(rotation = (current.rotation + 1) % 4)
        for (dx in intArrayOf(0, -1, 1, -2, 2)) {
            if (tryMove(rotated.copy(x = rotated.x + dx))) return true
        }
        return false
    }

    /** Gravity step. Locks the piece when it cannot fall further. */
    fun tick() {
        if (isOver) return
        if (!tryMove(current.copy(y = current.y + 1))) lockPiece()
    }

    /** Player pushes the piece down one row (+1 point). */
    fun softDrop(): Boolean {
        if (isOver) return false
        return if (tryMove(current.copy(y = current.y + 1))) {
            score += 1
            true
        } else {
            lockPiece()
            false
        }
    }

    /** Drops the piece to the bottom and locks it (+2 points per row). Returns rows dropped. */
    fun hardDrop(): Int {
        if (isOver) return 0
        val target = ghostY()
        val rows = target - current.y
        current = current.copy(y = target)
        score += rows * 2L
        lockPiece()
        return rows
    }

    /** The y the current piece would land at. */
    fun ghostY(): Int {
        var y = current.y
        while (fits(current.copy(y = y + 1))) y++
        return y
    }

    private fun tryMove(candidate: Piece): Boolean {
        if (isOver || !fits(candidate)) return false
        current = candidate
        return true
    }

    private fun fits(piece: Piece): Boolean = piece.cells().all { c ->
        c.x in 0 until width && c.y < height && (c.y < 0 || board[c.y * width + c.x] == 0)
    }

    private fun lockPiece() {
        var aboveTop = false
        for (c in current.cells()) {
            if (c.y < 0) aboveTop = true else board[c.y * width + c.x] = current.type.color
        }
        piecesPlaced++
        val cleared = clearLines()
        if (cleared > 0) {
            score += LINE_SCORES[cleared] * level
            lines += cleared
            bestMultiClear = maxOf(bestMultiClear, cleared)
        }
        if (aboveTop) {
            isOver = true
            return
        }
        current = spawnPiece(next)
        next = nextFromBag()
        if (!fits(current)) isOver = true
    }

    private fun clearLines(): Int {
        val rows = (0 until height).filter { y -> (0 until width).all { board[y * width + it] != 0 } }
        lastClearedRows = rows
        if (rows.isNotEmpty()) clearEvents++
        var cleared = 0
        var y = height - 1
        while (y >= 0) {
            val full = (0 until width).all { board[y * width + it] != 0 }
            if (full) {
                // shift everything above down one row
                for (yy in y downTo 1) {
                    for (x in 0 until width) board[yy * width + x] = board[(yy - 1) * width + x]
                }
                for (x in 0 until width) board[x] = 0
                cleared++
            } else {
                y--
            }
        }
        return cleared
    }

    private fun spawnPiece(type: PieceType) =
        Piece(type, 0, (width - type.box) / 2, if (type == PieceType.I) -1 else 0)

    /** "7-bag": every shape appears once per 7 pieces, which feels fair. */
    private fun nextFromBag(): PieceType {
        if (bag.isEmpty()) bag.addAll(PieceType.entries.shuffled(rng))
        return bag.removeFirst()
    }

    companion object {
        val LINE_SCORES = longArrayOf(0, 100, 300, 500, 800)
    }
}
