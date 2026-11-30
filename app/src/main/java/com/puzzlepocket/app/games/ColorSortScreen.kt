package com.puzzlepocket.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.R
import com.puzzlepocket.app.ads.BannerAd
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.core.audio.Sfx
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import com.puzzlepocket.core.progress.Points
import com.puzzlepocket.core.sort.SortPuzzle

/** 12 colours that stay distinguishable; shapes differ too, for colour-blind players. */
private val ballColors = listOf(
    Color.Transparent,
    Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835),
    Color(0xFF8E24AA), Color(0xFFFB8C00), Color(0xFF00ACC1), Color(0xFFEC407A),
    Color(0xFF6D4C41), Color(0xFFC0CA33), Color(0xFF3949AB), Color(0xFFBDBDBD),
)
private val ballMarks = listOf("", "●", "■", "▲", "◆", "★", "✚", "♥", "♣", "♠", "☀", "☾", "✱")

private const val FREE_UNDOS = 5

@Composable
fun ColorSortScreen(services: AppServices, onExit: () -> Unit) {
    val progress by services.store.state.collectAsState()
    var level by remember { mutableIntStateOf(progress.sortLevel) }
    var puzzle by remember(level) { mutableStateOf(SortPuzzle.forLevel(level)) }
    var frame by remember { mutableIntStateOf(0) }
    var selected by remember(puzzle) { mutableIntStateOf(-1) }
    var undosLeft by remember(puzzle) { mutableIntStateOf(FREE_UNDOS) }
    var extraTubeUsed by remember(puzzle) { mutableStateOf(false) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }
    val rewardedReady by services.ads.rewardedReady.collectAsState()
    val adsReady by services.ads.adsReady.collectAsState()

    fun onTubeTap(i: Int) {
        if (summary != null) return
        if (selected == -1) {
            if (puzzle.tube(i).isNotEmpty()) { selected = i; services.sfx(Sfx.TAP) }
        } else {
            if (i == selected) { selected = -1; return }
            if (puzzle.pour(selected, i) == 0) {
                if (puzzle.tube(i).isNotEmpty()) { selected = i; services.sfx(Sfx.ERROR) } // can't pour there: pick that tube instead
                frame++
                return
            }
            services.sfx(Sfx.POUR)
            selected = -1
            frame++
            if (puzzle.isSolved) {
                val colors = SortPuzzle.colorsForLevel(level)
                services.store.setSortLevel(level + 1)
                if (level >= 50) services.play.unlock(R.string.achievement_sort_level_50)
                summary = services.finishGame(
                    GameId.COLOR_SORT,
                    leaderboardScore = level.toLong(),
                    bestScore = level.toLong(),
                    points = Points.sort(level, puzzle.moves, colors),
                    title = "Level $level complete!",
                    detail = "${puzzle.moves} moves",
                )
            }
        }
    }

    GameScaffold(
        title = GameId.COLOR_SORT.title,
        onBack = onExit,
        stats = remember(frame, puzzle) { listOf("Level" to "$level", "Moves" to "${puzzle.moves}", "Undo" to "$undosLeft") },
        bottomBar = { if (adsReady) BannerAd(services.ads.bannerId) },
    ) {
        Spacer(Modifier.height(24.dp))
        val perRow = 6
        val tubes = (0 until puzzle.tubeCount).chunked(perRow)
        tubes.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { i ->
                    Tube(
                        balls = if (frame >= 0) puzzle.tube(i).toList() else emptyList(), // copy so Compose sees the change
                        capacity = puzzle.capacity,
                        selected = i == selected,
                        onClick = { onTubeTap(i) },
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (undosLeft > 0 && puzzle.undo()) { undosLeft--; selected = -1; frame++ }
                },
                enabled = undosLeft > 0 && puzzle.canUndo,
            ) { Text("Undo") }
            OutlinedButton(
                onClick = { services.ads.showRewarded { puzzle.addEmptyTube(); extraTubeUsed = true; frame++; services.sfx(Sfx.COIN) } },
                enabled = rewardedReady && !extraTubeUsed,
            ) { Text("▶ +1 tube") }
            OutlinedButton(onClick = { puzzle = SortPuzzle.forLevel(level); frame++ }) { Text("Restart") }
        }
        Spacer(Modifier.height(8.dp))
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; level += 1 },
        onHome = onExit,
        playAgainLabel = "Next level",
    )
}

@Composable
private fun Tube(balls: List<Int>, capacity: Int, selected: Boolean, onClick: () -> Unit) {
    val lift by animateDpAsState(if (selected) (-16).dp else 0.dp, spring(dampingRatio = 0.5f), label = "lift")
    Column(
        Modifier
            .offset(y = lift)
            .width(44.dp)
            .border(2.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .background(Color(0x22FFFFFF), RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // top of the tube is drawn first
        for (slot in capacity - 1 downTo 0) {
            val color = balls.getOrNull(slot)
            Box(
                Modifier.padding(2.dp).size(32.dp)
                    .background(if (color == null) Color.Transparent else ballColors[color], CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (color != null) Text(ballMarks[color], color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}
