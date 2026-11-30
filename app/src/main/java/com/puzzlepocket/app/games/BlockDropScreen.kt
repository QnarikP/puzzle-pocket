package com.puzzlepocket.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.puzzlepocket.core.blocks.BlockDropGame
import com.puzzlepocket.core.blocks.PieceType
import com.puzzlepocket.core.progress.Points
import kotlinx.coroutines.delay

private val blockColors = listOf(
    Color.Transparent,
    Color(0xFF4DD0E1), Color(0xFFFFD54F), Color(0xFFBA68C8), Color(0xFF81C784),
    Color(0xFFE57373), Color(0xFF64B5F6), Color(0xFFFFB74D),
)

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
            )
        }
    }

    fun act(action: BlockDropGame.() -> Unit) {
        if (game.isOver || paused) return
        game.action()
        frame++
        checkOver()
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
            frame++
            checkOver()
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
                modifier = Modifier.fillMaxHeight().aspectRatio(game.width / game.height.toFloat(), matchHeightConstraintsFirst = true)
                    .pointerInput(game) { detectTapGestures { act { rotate() } } }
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
                                while (dx > cell) { act { moveRight() }; dx -= cell }
                                while (dx < -cell) { act { moveLeft() }; dx += cell }
                                while (dy > cell) { act { softDrop() }; dy -= cell }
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
            ControlButton("◀") { act { moveLeft() } }
            ControlButton("⟳") { act { rotate() } }
            ControlButton("▼") { act { softDrop() } }
            ControlButton("⤓") { act { hardDrop() } }
            ControlButton("▶") { act { moveRight() } }
        }
        if (paused && !game.isOver) {
            Text("Paused", modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.secondary)
        }
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; paused = false; game = BlockDropGame(); frame++ },
        onHome = onExit,
    )
}

@Composable
private fun ControlButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(60.dp)) {
        Text(label, fontSize = 20.sp)
    }
}

@Composable
private fun BoardCanvas(game: BlockDropGame, frame: Int, modifier: Modifier) {
    Canvas(modifier.background(Color(0xFF11142B), RoundedCornerShape(8.dp))) {
        if (frame < 0) return@Canvas // reading `frame` makes Compose redraw after every game change
        val cell = size.width / game.width
        // grid lines
        for (x in 0..game.width) drawLine(Color(0x22FFFFFF), Offset(x * cell, 0f), Offset(x * cell, size.height))
        for (y in 0..game.height) drawLine(Color(0x22FFFFFF), Offset(0f, y * cell), Offset(size.width, y * cell))
        // locked blocks
        for (y in 0 until game.height) for (x in 0 until game.width) {
            val c = game.cellAt(x, y)
            if (c != 0) drawBlock(x, y, cell, blockColors[c])
        }
        if (!game.isOver) {
            val color = blockColors[game.current.type.color]
            // ghost (where the piece will land)
            val ghost = game.current.copy(y = game.ghostY())
            ghost.cells().filter { it.y >= 0 }.forEach { drawBlock(it.x, it.y, cell, color.copy(alpha = 0.25f)) }
            game.current.cells().filter { it.y >= 0 }.forEach { drawBlock(it.x, it.y, cell, color) }
        }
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
    Box(Modifier.size(64.dp).background(Color(0xFF11142B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(52.dp)) {
            if (frame < 0) return@Canvas
            val cell = size.width / 4
            val offX = (4 - type.box) / 2f
            type.rotations[0].forEach {
                drawRoundRect(
                    color = blockColors[type.color],
                    topLeft = Offset((it.x + offX) * cell + 1f, (it.y + 1) * cell + 1f),
                    size = Size(cell - 2f, cell - 2f),
                    cornerRadius = CornerRadius(cell * 0.18f),
                )
            }
        }
    }
}
