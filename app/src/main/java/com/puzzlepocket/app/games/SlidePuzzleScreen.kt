package com.puzzlepocket.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.ads.BannerAd
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.TickWhileResumed
import com.puzzlepocket.app.ui.common.popOnChange
import com.puzzlepocket.core.audio.Sfx
import androidx.compose.animation.animateColorAsState
import com.puzzlepocket.app.ui.common.formatTime
import com.puzzlepocket.core.progress.Points
import com.puzzlepocket.core.slide.SlidePuzzle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlidePuzzleScreen(services: AppServices, onExit: () -> Unit) {
    var size by remember { mutableIntStateOf(4) }
    var round by remember { mutableIntStateOf(0) }
    val puzzle = remember(size, round) { SlidePuzzle(size) }
    var frame by remember { mutableIntStateOf(0) }
    var seconds by remember(puzzle) { mutableLongStateOf(0L) }
    var started by remember(puzzle) { mutableStateOf(false) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }
    val adsReady by services.ads.adsReady.collectAsState()

    TickWhileResumed(puzzle, running = { started && !puzzle.isSolved }) { seconds++ }

    GameScaffold(
        title = GameId.SLIDE_PUZZLE.title,
        onBack = onExit,
        stats = remember(frame, seconds, puzzle) { listOf("Moves" to "${puzzle.moves}", "Time" to formatTime(seconds)) },
        bottomBar = { if (adsReady) BannerAd(services.ads.bannerId) },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in 3..5) {
                FilterChip(
                    selected = size == s,
                    onClick = { size = s; frame++ },
                    label = { Text("$s×$s") },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .padding(4.dp),
        ) {
            for (r in 0 until puzzle.size) {
                Row(Modifier.weight(1f)) {
                    for (c in 0 until puzzle.size) {
                        val idx = r * puzzle.size + c
                        val v = if (frame >= 0) puzzle.tiles[idx] else 0
                        val inPlace = v == idx + 1
                        val tileColor by animateColorAsState(
                            when {
                                v == 0 -> Color.Transparent
                                inPlace -> Color(0xFF26A69A)
                                else -> Color(0xFF42A5F5)
                            },
                            label = "tile",
                        )
                        Box(
                            Modifier.weight(1f).fillMaxSize().padding(3.dp)
                                .popOnChange(if (v != 0 && frame > 0) v * 2 + (if (inPlace) 1 else 0) else 0, from = 0.9f) // pops when a tile arrives here
                                .background(tileColor, RoundedCornerShape(10.dp))
                                .clickable(enabled = v != 0) {
                                    if (summary == null && puzzle.tap(idx)) {
                                        started = true
                                        frame++
                                        services.sfx(Sfx.MOVE)
                                        if (puzzle.isSolved) {
                                            summary = services.finishGame(
                                                GameId.SLIDE_PUZZLE,
                                                // leaderboard = 4×4 time in ms (lower is better)
                                                leaderboardScore = if (puzzle.size == 4) seconds * 1000 else null,
                                                bestScore = if (puzzle.size == 4) seconds else null,
                                                points = Points.slide(puzzle.size, puzzle.moves, seconds),
                                                title = "Solved!",
                                                detail = "${puzzle.size}×${puzzle.size} in ${puzzle.moves} moves, ${formatTime(seconds)}",
                                            )
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (v != 0) Text("$v", fontSize = if (puzzle.size >= 5) 22.sp else 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Tap a tile next to the gap (or in its row/column) to slide it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; round++ },
        onHome = onExit,
    )
}
