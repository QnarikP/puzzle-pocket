package com.puzzlepocket.app.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.R
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.popOnChange
import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.core.merge.Direction
import com.puzzlepocket.core.merge.MergeGame
import com.puzzlepocket.core.progress.Points
import kotlin.math.abs

private fun tileColor(v: Int): Color = when (v) {
    0 -> Color(0x22FFFFFF)
    2 -> Color(0xFF5C6BC0)
    4 -> Color(0xFF3F51B5)
    8 -> Color(0xFF26A69A)
    16 -> Color(0xFF00897B)
    32 -> Color(0xFF7CB342)
    64 -> Color(0xFFC0CA33)
    128 -> Color(0xFFFFB300)
    256 -> Color(0xFFFB8C00)
    512 -> Color(0xFFF4511E)
    1024 -> Color(0xFFE53935)
    2048 -> Color(0xFFD81B60)
    else -> Color(0xFF8E24AA)
}

@Composable
fun MergeScreen(services: AppServices, onExit: () -> Unit) {
    var game by remember { mutableStateOf(MergeGame()) }
    var frame by remember { mutableIntStateOf(0) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }
    var goalShown by remember(game) { mutableStateOf(false) }
    var usedUndo by remember(game) { mutableStateOf(false) }
    val rewardedReady by services.ads.rewardedReady.collectAsState()

    fun swipe(dir: Direction) {
        if (summary != null || !game.move(dir)) return
        frame++
        services.sfx(if (game.lastMerged.isNotEmpty()) Sfx.MERGE else Sfx.MOVE)
        if (game.reachedGoal && !goalShown) {
            goalShown = true
            services.play.unlock(R.string.achievement_merge_2048)
        }
        if (game.isOver) {
            summary = services.finishGame(
                GameId.MERGE_TILES,
                leaderboardScore = game.score,
                bestScore = game.score,
                points = Points.merge(game.score),
                title = "No more moves",
                detail = "Score ${game.score} · best tile ${game.bestTile}",
                win = false,
            )
        }
    }

    GameScaffold(
        title = GameId.MERGE_TILES.title,
        onBack = onExit,
        stats = remember(frame, game) { listOf("Score" to "${game.score}", "Best tile" to "${game.bestTile}") },
    ) {
        if (frame < 0) return@GameScaffold
        Spacer(Modifier.height(12.dp))
        if (goalShown) Text("You made ${game.goal}! Keep going.", color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .padding(6.dp)
                .pointerInput(game) {
                    var total = androidx.compose.ui.geometry.Offset.Zero
                    detectDragGestures(
                        onDragStart = { total = androidx.compose.ui.geometry.Offset.Zero },
                        onDragEnd = {
                            val minSwipe = 40f
                            if (abs(total.x) > abs(total.y) && abs(total.x) > minSwipe) {
                                swipe(if (total.x > 0) Direction.RIGHT else Direction.LEFT)
                            } else if (abs(total.y) > minSwipe) {
                                swipe(if (total.y > 0) Direction.DOWN else Direction.UP)
                            }
                        },
                        onDrag = { change, drag -> change.consume(); total += drag },
                    )
                },
        ) {
            for (r in 0 until game.size) {
                Row(Modifier.weight(1f)) {
                    for (c in 0 until game.size) {
                        val cellIndex = r * game.size + c
                        val v = game.grid[cellIndex]
                        val bg by animateColorAsState(tileColor(v), label = "tile")
                        // New tile pops in from small; merged tiles "bump" bigger then settle.
                        val popKey = when (cellIndex) {
                            game.lastSpawn -> frame
                            in game.lastMerged -> -frame
                            else -> 0
                        }
                        Box(
                            Modifier.weight(1f).fillMaxSize().padding(5.dp)
                                .popOnChange(popKey, from = if (popKey > 0) 0.3f else 1.2f)
                                .background(bg, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (v != 0) {
                                Text(
                                    "$v",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = when {
                                        v < 100 -> 32.sp; v < 1000 -> 26.sp; v < 10000 -> 20.sp; else -> 16.sp
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Swipe to move. Equal tiles merge.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    services.ads.showRewarded {
                        if (game.undo()) { usedUndo = true; frame++; services.sfx(Sfx.TAP) }
                    }
                },
                enabled = rewardedReady && game.canUndo && !usedUndo,
            ) { Text("▶ Undo") }
            OutlinedButton(onClick = { game = MergeGame(); frame++ }) { Text("Restart") }
        }
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; game = MergeGame(); frame++ },
        onHome = onExit,
    )
}
