package com.puzzlepocket.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.R
import com.puzzlepocket.app.ads.BannerAd
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.TickWhileResumed
import com.puzzlepocket.app.ui.common.popOnChange
import com.puzzlepocket.app.ui.common.shakeOnChange
import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.app.ui.common.formatTime
import com.puzzlepocket.core.progress.Points
import com.puzzlepocket.core.sudoku.Difficulty
import com.puzzlepocket.core.sudoku.SudokuGame
import kotlinx.coroutines.delay
import kotlin.random.Random

/** [daily] = today's puzzle, the same grid for every player. */
private data class SudokuSetup(val difficulty: Difficulty, val daily: Boolean)

@Composable
fun SudokuScreen(services: AppServices, onExit: () -> Unit, startDaily: Boolean = false) {
    var setup by remember {
        mutableStateOf(if (startDaily) SudokuSetup(Difficulty.MEDIUM, daily = true) else null)
    }
    val current = setup
    if (current == null) {
        DifficultyPicker(services, onPick = { setup = it }, onBack = onExit)
    } else {
        SudokuPlay(services, current, onExit = onExit, onNewGame = { setup = null })
    }
}

@Composable
private fun DifficultyPicker(services: AppServices, onPick: (SudokuSetup) -> Unit, onBack: () -> Unit) {
    val progress by services.store.state.collectAsState()
    val dailyDone = progress.dailySudokuDoneDay == services.store.today()
    GameScaffold(title = GameId.SUDOKU.title, onBack = onBack) {
        Spacer(Modifier.height(24.dp))
        Text("Choose a difficulty", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        Difficulty.entries.forEach { d ->
            Button(
                onClick = { onPick(SudokuSetup(d, daily = false)) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            ) {
                Text(d.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 18.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(
            onClick = { onPick(SudokuSetup(Difficulty.MEDIUM, daily = true)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (dailyDone) "Daily puzzle ✓ (play again)" else "★ Today's daily puzzle")
        }
    }
}

@Composable
private fun SudokuPlay(services: AppServices, setup: SudokuSetup, onExit: () -> Unit, onNewGame: () -> Unit) {
    val game = remember(setup) {
        val seed = if (setup.daily) services.store.today() * 31 + 7 else Random.nextLong()
        SudokuGame(setup.difficulty, seed)
    }
    var frame by remember { mutableIntStateOf(0) }
    var selected by remember(game) { mutableIntStateOf(-1) }
    var seconds by remember(game) { mutableLongStateOf(0L) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }
    var wrongShake by remember { mutableIntStateOf(0) }
    var correctPop by remember { mutableIntStateOf(0) }
    val rewardedReady by services.ads.rewardedReady.collectAsState()
    val adsReady by services.ads.adsReady.collectAsState()

    TickWhileResumed(game, running = { !game.isSolved && !game.isLost && summary == null }) { seconds++ }

    fun afterMove() {
        frame++
        if (summary != null) return
        if (game.isSolved) {
            val points = Points.sudoku(setup.difficulty.basePoints, seconds, game.mistakes, game.hintsUsed)
            if (setup.difficulty == Difficulty.HARD) services.play.unlock(R.string.achievement_sudoku_hard)
            if (setup.daily) services.store.markDailySudokuDone()
            // Only the daily puzzle goes on the leaderboard (fair: everyone has the same grid).
            summary = services.finishGame(
                GameId.SUDOKU,
                // Hints make times meaningless: the daily leaderboard needs a hint-free solve,
                // and a personal best allows at most 3 hints.
                leaderboardScore = if (setup.daily && game.hintsUsed == 0) seconds * 1000 else null,
                bestScore = if (game.hintsUsed <= 3) seconds else null,
                points = points,
                title = if (setup.daily) "Daily solved!" else "Solved!",
                detail = "Time ${formatTime(seconds)} · mistakes ${game.mistakes}",
            )
        } else if (game.isLost) {
            summary = services.finishGame(
                GameId.SUDOKU, leaderboardScore = null, bestScore = null, points = 5,
                title = "Out of mistakes", detail = "${game.maxMistakes} mistakes. Try a new puzzle!",
                win = false,
            )
        }
    }

    GameScaffold(
        title = if (setup.daily) "Daily Sudoku" else "Sudoku · ${setup.difficulty.name.lowercase()}",
        onBack = onExit,
        stats = remember(frame, seconds, game) {
            listOf("Time" to formatTime(seconds), "Mistakes" to "${game.mistakes}/${game.maxMistakes}", "Hints" to "${game.hintsUsed}")
        },
        bottomBar = { if (adsReady) BannerAd(services.ads.bannerId) },
    ) {
        SudokuGrid(game, frame, selected, correctPop, Modifier.shakeOnChange(wrongShake), onSelect = { selected = it })
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (n in 1..9) {
                val done = frame >= 0 && game.countPlaced(n) >= 9
                Button(
                    onClick = {
                        if (selected >= 0 && !game.given[selected]) {
                            if (game.enter(selected, n)) { correctPop++; services.sfx(Sfx.TAP) } else { wrongShake++; services.sfx(Sfx.ERROR) }
                            afterMove()
                        }
                    },
                    enabled = !done,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(0.dp),
                ) { Text("$n", fontSize = 22.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { if (selected >= 0) { game.erase(selected); afterMove() } },
                modifier = Modifier.weight(1f),
            ) { Text("Erase") }
            OutlinedButton(
                onClick = {
                    services.ads.showRewarded {
                        val idx = game.hint(selected.takeIf { it >= 0 })
                        if (idx != null) { selected = idx; correctPop++; services.sfx(Sfx.MATCH) }
                        afterMove()
                    }
                },
                enabled = rewardedReady,
                modifier = Modifier.weight(1f),
            ) { Text("▶ Hint") }
        }
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; onNewGame() },
        onHome = onExit,
        playAgainLabel = "New puzzle",
    )
}

@Composable
private fun SudokuGrid(game: SudokuGame, frame: Int, selected: Int, correctPop: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val selValue = if (selected >= 0 && frame >= 0) game.cells[selected] else 0
    Column(
        modifier.fillMaxWidth().aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
            .border(2.dp, lineColor, RoundedCornerShape(6.dp))
            .drawBehind {
                val step = size.width / 3
                for (i in 1..2) {
                    drawLine(lineColor, Offset(step * i, 0f), Offset(step * i, size.height), strokeWidth = 4f)
                    drawLine(lineColor, Offset(0f, step * i), Offset(size.width, step * i), strokeWidth = 4f)
                }
            },
    ) {
        for (r in 0 until 9) {
            Row(Modifier.weight(1f)) {
                for (c in 0 until 9) {
                    val idx = r * 9 + c
                    val v = game.cells[idx]
                    val related = selected >= 0 && (selected / 9 == r || selected % 9 == c ||
                        (selected / 27 == r / 3 && (selected % 9) / 3 == c / 3))
                    val bg = when {
                        idx == selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        v != 0 && v == selValue -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        related -> Color.White.copy(alpha = 0.06f)
                        else -> Color.Transparent
                    }
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .popOnChange(if (idx == selected) correctPop else 0, from = 0.5f)
                            .border(0.5.dp, lineColor.copy(alpha = 0.3f))
                            .background(bg)
                            .clickable { onSelect(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (v != 0) {
                            Text(
                                "$v",
                                fontSize = 20.sp,
                                fontWeight = if (game.given[idx]) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    game.isWrong(idx) -> MaterialTheme.colorScheme.error
                                    game.given[idx] -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
