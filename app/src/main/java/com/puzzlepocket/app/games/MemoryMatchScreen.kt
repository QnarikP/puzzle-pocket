package com.puzzlepocket.app.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.ads.BannerAd
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.TickWhileResumed
import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.app.ui.common.formatTime
import com.puzzlepocket.core.memory.FlipResult
import com.puzzlepocket.core.memory.MemoryGame
import com.puzzlepocket.core.progress.Points
import kotlinx.coroutines.delay

private val symbols = listOf("★", "♥", "♣", "♠", "♦", "☀", "☂", "♪", "✿", "⚑")
private val symbolColors = listOf(
    Color(0xFFFFD54F), Color(0xFFE57373), Color(0xFF81C784), Color(0xFF90CAF9), Color(0xFFFF8A65),
    Color(0xFFFFF176), Color(0xFFBA68C8), Color(0xFF4DD0E1), Color(0xFFF48FB1), Color(0xFFAED581),
)

@Composable
fun MemoryMatchScreen(services: AppServices, onExit: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) { MemoryGame(pairs = 8) }
    var frame by remember { mutableIntStateOf(0) }
    var seconds by remember(game) { mutableLongStateOf(0L) }
    var started by remember(game) { mutableStateOf(false) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }
    val adsReady by services.ads.adsReady.collectAsState()

    TickWhileResumed(game, running = { started && !game.isComplete }) { seconds++ }
    // Hide a wrong pair after a short look
    LaunchedEffect(frame) {
        if (game.hasPendingMismatch) {
            delay(700)
            game.hideMismatch()
            frame++
        }
    }

    GameScaffold(
        title = GameId.MEMORY_MATCH.title,
        onBack = onExit,
        stats = remember(frame, seconds, game) { listOf("Moves" to "${game.moves}", "Time" to formatTime(seconds)) },
        bottomBar = { if (adsReady) BannerAd(services.ads.bannerId) },
    ) {
        Spacer(Modifier.height(12.dp))
        val cols = 4
        Column(Modifier.fillMaxWidth().aspectRatio(cols / (game.cards.size / cols).toFloat())) {
            for (r in 0 until game.cards.size / cols) {
                Row(Modifier.weight(1f)) {
                    for (c in 0 until cols) {
                        val i = r * cols + c
                        val up = frame >= 0 && (game.faceUp[i] || game.matched[i])
                        val rotation by animateFloatAsState(if (up) 180f else 0f, label = "flip")
                        Box(
                            Modifier.weight(1f).fillMaxSize().padding(5.dp)
                                .graphicsLayer { rotationY = rotation; cameraDistance = 12f * density }
                                .background(
                                    when {
                                        game.matched[i] -> Color(0xFF2E7D32)
                                        rotation > 90f -> Color(0xFF3949AB)
                                        else -> Color(0xFF5C6BC0)
                                    },
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    if (summary != null) return@clickable
                                    started = true
                                    val result = game.flip(i)
                                    if (result != FlipResult.IGNORED) frame++
                                    when (result) {
                                        FlipResult.FIRST -> services.sfx(Sfx.FLIP)
                                        FlipResult.MATCH -> services.sfx(Sfx.MATCH)
                                        FlipResult.MISMATCH -> services.sfx(Sfx.FLIP)
                                        FlipResult.IGNORED -> Unit
                                    }
                                    if (game.isComplete) {
                                        summary = services.finishGame(
                                            GameId.MEMORY_MATCH,
                                            leaderboardScore = seconds * 1000,
                                            bestScore = seconds,
                                            points = Points.memory(game.pairs, game.moves, seconds),
                                            title = "All pairs found!",
                                            detail = "${game.moves} moves in ${formatTime(seconds)}",
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (rotation > 90f) {
                                val s = game.cards[i]
                                Text(
                                    symbols[s],
                                    fontSize = 34.sp,
                                    color = symbolColors[s],
                                    modifier = Modifier.graphicsLayer { rotationY = 180f }, // un-mirror
                                )
                            } else {
                                Text("?", fontSize = 28.sp, color = Color.White.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; round++ },
        onHome = onExit,
    )
}
