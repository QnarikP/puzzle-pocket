package com.puzzlepocket.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.R
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.shakeOnChange
import com.puzzlepocket.app.ui.theme.LocalTileColors
import com.puzzlepocket.core.audio.Sfx
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import com.puzzlepocket.core.blocks.BlockDropGame
import com.puzzlepocket.core.blocks.PieceType
import com.puzzlepocket.core.progress.Points
import kotlinx.coroutines.delay

/** Piece colour for a board value 1..7 from the current theme. */
private fun List<Color>.block(v: Int): Color = this[(v - 1).coerceIn(0, size - 1)]

@Composable
fun BlockDropScreen(services: AppServices, onExit: () -> Unit) {
    var game by remember { mutableStateOf(BlockDropGame()) }
    var frame by remember { mutableIntStateOf(0) } // bump to redraw after game changes
    var paused by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }

    fun checkOver() {
        if (game.isOver && summary == null) {
            if (game.bestMultiClear >= 4) services.play.unlock(R.string.achievement_four_lines)
            summary = services.finishGame(
                GameId.BLOCK_DROP,
                leaderboardScore = game.score,
                bestScore = game.score,
                points = Points.blockDrop(game.score),
                title = "Game over", detail = "Score ${game.score} · ${game.lines} lines · level ${game.level}",
                win = false,
            )
        }
    }

    var lastClears by remember { mutableIntStateOf(0) }
    var flashTrigger by remember { mutableIntStateOf(0) }

    /** Plays the right sound after any change, including the line-clear jingle. */
    fun afterChange(fallback: Sfx?) {
        if (game.clearEvents != lastClears) {
            lastClears = game.clearEvents
            flashTrigger++
            services.sfx(Sfx.CLEAR)
        } else if (fallback != null) {
            services.sfx(fallback)
        }
        frame++
        checkOver()
    }

    fun act(sound: Sfx?, action: BlockDropGame.() -> Boolean) {
        if (game.isOver || paused) return
        val changed = game.action()
        afterChange(if (changed) sound else null)
    }

    // Auto-pause when the app goes to the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) paused = true }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Gravity loop
    LaunchedEffect(game, paused) {
        while (!game.isOver && !paused) {
            delay(game.dropIntervalMs())
            if (paused) break
            game.tick()
            afterChange(null)
        }
    }

    GameScaffold(
        title = GameId.BLOCK_DROP.title,
        onBack = onExit,
        stats = remember(frame, game) { listOf("Score" to "${game.score}", "Lines" to "${game.lines}", "Level" to "${game.level}") },
    ) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            BoardCanvas(
                game = game,
                frame = frame,
                flashTrigger = flashTrigger,
                modifier = Modifier.fillMaxHeight().aspectRatio(game.width / game.height.toFloat(), matchHeightConstraintsFirst = true)
                    .pointerInput(game) { detectTapGestures { act(Sfx.ROTATE) { rotate() } } }
                    .pointerInput(game) {
                        var dx = 0f
                        var dy = 0f
                        detectDragGestures(
                            onDragStart = { dx = 0f; dy = 0f },
                            onDrag = { change, drag ->
                                change.consume()
                                val cell = size.width / game.width.toFloat()
                                dx += drag.x
                                dy += drag.y
                                while (dx > cell) { act(Sfx.MOVE) { moveRight() }; dx -= cell }
                                while (dx < -cell) { act(Sfx.MOVE) { moveLeft() }; dx += cell }
                                while (dy > cell) { act(null) { softDrop() }; dy -= cell }
                            },
                        )
                    },
            )
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("NEXT", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                NextPiece(game.next, frame)
                Spacer(Modifier.height(16.dp))
                FilledTonalButton(onClick = { paused = !paused }) { Text(if (paused) "▶" else "❚❚") }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Buttons for players who prefer them over swipes
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ControlButton("◀") { act(Sfx.MOVE) { moveLeft() } }
            ControlButton("⟳") { act(Sfx.ROTATE) { rotate() } }
            ControlButton("▼") { act(Sfx.MOVE) { softDrop() } }
            ControlButton("⤓") { act(Sfx.DROP) { hardDrop(); true } }
            ControlButton("▶") { act(Sfx.MOVE) { moveRight() } }
        }
        if (paused && !game.isOver) {
            Text("Paused", modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.secondary)
        }
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; paused = false; lastClears = 0; game = BlockDropGame(); frame++ },
        onHome = onExit,
    )
}

@Composable
private fun ControlButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(0.dp), modifier = Modifier.size(60.dp)) {
        Text(label, fontSize = 20.sp)
    }
}

@Composable
private fun BoardCanvas(game: BlockDropGame, frame: Int, flashTrigger: Int, modifier: Modifier) {
    val colors = LocalTileColors.current
    // Line clear: the board flashes white and bumps slightly.
    val flash = remember { Animatable(0f) }
    LaunchedEffect(flashTrigger) {
        if (flashTrigger == 0) return@LaunchedEffect
        flash.snapTo(0.55f)
        flash.animateTo(0f, tween(380))
    }
    Canvas(
        modifier
            .shakeOnChange(if (game.lastClearedRows.size >= 4) flashTrigger else 0)
            .background(Color(0xFF11142B), RoundedCornerShape(8.dp)),
    ) {
        if (frame < 0) return@Canvas // reading `frame` makes Compose redraw after every game change
        val cell = size.width / game.width
        // grid lines
        for (x in 0..game.width) drawLine(Color(0x22FFFFFF), Offset(x * cell, 0f), Offset(x * cell, size.height))
        for (y in 0..game.height) drawLine(Color(0x22FFFFFF), Offset(0f, y * cell), Offset(size.width, y * cell))
        // locked blocks
        for (y in 0 until game.height) for (x in 0 until game.width) {
            val c = game.cellAt(x, y)
            if (c != 0) drawBlock(x, y, cell, colors.block(c))
        }
        if (!game.isOver) {
            val color = colors.block(game.current.type.color)
            // ghost (where the piece will land)
            val ghost = game.current.copy(y = game.ghostY())
            ghost.cells().filter { it.y >= 0 }.forEach { drawBlock(it.x, it.y, cell, color.copy(alpha = 0.25f)) }
            game.current.cells().filter { it.y >= 0 }.forEach { drawBlock(it.x, it.y, cell, color) }
        }
        if (flash.value > 0f) drawRect(Color.White.copy(alpha = flash.value))
    }
}

private fun DrawScope.drawBlock(x: Int, y: Int, cell: Float, color: Color) {
    val pad = cell * 0.06f
    drawRoundRect(
        color = color,
        topLeft = Offset(x * cell + pad, y * cell + pad),
        size = Size(cell - 2 * pad, cell - 2 * pad),
        cornerRadius = CornerRadius(cell * 0.18f),
    )
}

@Composable
private fun NextPiece(type: PieceType, frame: Int) {
    val colors = LocalTileColors.current
    Box(Modifier.size(64.dp).background(Color(0xFF11142B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(52.dp)) {
            if (frame < 0) return@Canvas
            val cell = size.width / 4
            val offX = (4 - type.box) / 2f
            type.rotations[0].forEach {
                drawRoundRect(
                    color = colors.block(type.color),
                    topLeft = Offset((it.x + offX) * cell + 1f, (it.y + 1) * cell + 1f),
                    size = Size(cell - 2f, cell - 2f),
                    cornerRadius = CornerRadius(cell * 0.18f),
                )
            }
        }
    }
}
