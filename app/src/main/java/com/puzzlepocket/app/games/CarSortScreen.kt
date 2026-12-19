package com.puzzlepocket.app.games

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import com.puzzlepocket.app.R
import com.puzzlepocket.app.ads.BannerAd
import com.puzzlepocket.app.ui.common.FinishDialogHost
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.core.cars.CarSort
import com.puzzlepocket.core.progress.Points
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 10 car paints that stay distinguishable; each also carries a mark for colour-blind players. */
private val carColors = listOf(
    Color.Transparent,
    Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835), Color(0xFF8E24AA),
    Color(0xFFFB8C00), Color(0xFF00ACC1), Color(0xFFEC407A), Color(0xFF6D4C41), Color(0xFF9E9E9E),
)
private val carMarks = listOf("", "●", "■", "▲", "◆", "★", "✚", "♥", "♣", "♠", "☀")

private const val FREE_UNDOS = 5
private val asphalt = Color(0xFF37474F)
private val laneLine = Color(0xFFFFF59D)

@Composable
fun CarSortScreen(services: AppServices, onExit: () -> Unit) {
    val progress by services.store.state.collectAsState()
    var level by remember { mutableIntStateOf(progress.carLevel) }
    var restarts by remember { mutableIntStateOf(0) }
    // Level checks run a solver: keep them off the main thread.
    val lot by produceState<CarSort?>(null, level, restarts) {
        value = null
        value = withContext(Dispatchers.Default) { CarSort.forLevel(level) }
    }
    var frame by remember { mutableIntStateOf(0) }
    var selected by remember(lot) { mutableIntStateOf(-1) }
    var undosLeft by remember(lot) { mutableIntStateOf(FREE_UNDOS) }
    var extraSpotUsed by remember(lot) { mutableStateOf(false) }
    var summary by remember { mutableStateOf<FinishSummary?>(null) }
    val rewardedReady by services.ads.rewardedReady.collectAsState()
    val adsReady by services.ads.adsReady.collectAsState()

    fun onSlotTap(game: CarSort, slot: Int) {
        if (summary != null) return
        val isBay = slot >= game.laneCount
        val hasCar = if (isBay) game.bay(slot - game.laneCount) != 0 else game.lane(slot).isNotEmpty()
        if (selected == -1) {
            if (hasCar) { selected = slot; services.sfx(Sfx.TAP) }
            return
        }
        if (slot == selected) { selected = -1; return }
        if (game.drive(selected, slot) == 0) {
            // can't drive there: pick that lane instead, if it has a car
            selected = if (hasCar) slot else -1
            services.sfx(Sfx.ERROR)
            frame++
            return
        }
        services.sfx(if (!isBay && game.isLaneDone(slot)) Sfx.CLEAR else Sfx.MOVE)
        selected = -1
        frame++
        if (game.isSolved) {
            val colors = CarSort.colorsForLevel(level)
            services.store.setCarLevel(level + 1)
            if (level >= 30) services.play.unlock(R.string.achievement_car_sort_level_30)
            summary = services.finishGame(
                GameId.CAR_SORT,
                leaderboardScore = level.toLong(),
                bestScore = level.toLong(),
                points = Points.carSort(level, game.moves, colors),
                title = "Lot $level sorted!",
                detail = "${game.moves} moves",
            )
        }
    }

    GameScaffold(
        title = GameId.CAR_SORT.title,
        onBack = onExit,
        stats = remember(frame, lot) {
            listOf("Lot" to "$level", "Moves" to "${lot?.moves ?: 0}", "Undo" to "$undosLeft")
        },
        bottomBar = { if (adsReady) BannerAd(services.ads.bannerId) },
    ) {
        val game = lot
        if (game == null) {
            Spacer(Modifier.weight(1f))
            CircularProgressIndicator()
            Spacer(Modifier.weight(1f))
        } else {
            // Copies taken per frame, so every move redraws the lot.
            val lanes = remember(frame, game) { (0 until game.laneCount).map { game.lane(it) } }
            val bay = remember(frame, game) { (0 until game.baySize).map { game.bay(it) } }
            val canUndo = remember(frame, game) { game.canUndo }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Side street", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    bay.forEachIndexed { spot, car ->
                        val slot = lanes.size + spot
                        BaySpot(car, selected == slot) { onSlotTap(game, slot) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.height(IntrinsicSize.Min)
                        .background(asphalt, RoundedCornerShape(12.dp)).padding(8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lanes.forEachIndexed { i, cars ->
                            Lane(
                                cars = cars,
                                capacity = game.capacity,
                                selected = i == selected,
                                done = cars.isNotEmpty() && game.isLaneDone(i),
                                onClick = { onSlotTap(game, i) },
                            )
                        }
                    }
                    // the road every lane opens onto
                    Box(
                        Modifier.padding(start = 6.dp).width(12.dp).fillMaxHeight()
                            .background(Color(0xFF263238), RoundedCornerShape(4.dp)),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { if (undosLeft > 0 && game.undo()) { undosLeft--; selected = -1; frame++ } },
                    enabled = undosLeft > 0 && canUndo,
                ) { Text("Undo") }
                OutlinedButton(
                    onClick = { services.ads.showRewarded { game.addBaySpot(); extraSpotUsed = true; frame++; services.sfx(Sfx.COIN) } },
                    enabled = rewardedReady && !extraSpotUsed,
                ) { Text("▶ +1 spot") }
                OutlinedButton(onClick = { restarts++ }) { Text("Restart") }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    FinishDialogHost(
        services, summary,
        onPlayAgain = { summary = null; level += 1 },
        onHome = onExit,
        playAgainLabel = "Next lot",
    )
}

@Composable
private fun Lane(cars: List<Int>, capacity: Int, selected: Boolean, done: Boolean, onClick: () -> Unit) {
    val border = when {
        selected -> MaterialTheme.colorScheme.secondary
        done -> laneLine
        else -> Color.White.copy(alpha = 0.25f)
    }
    Row(
        Modifier
            .border(2.dp, border, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // back wall on the left, front (next to the road) on the right
        for (slot in 0 until capacity) {
            val color = cars.getOrNull(slot)
            val isFront = slot == cars.lastIndex
            if (color == null) EmptyBay() else Car(color, lifted = selected && isFront)
        }
    }
}

@Composable
private fun EmptyBay() {
    Box(
        Modifier.size(width = 54.dp, height = 32.dp)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp)),
    )
}

@Composable
private fun BaySpot(color: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .border(2.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                RoundedCornerShape(8.dp))
            .background(asphalt, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (color == 0) EmptyBay() else Car(color, lifted = selected)
    }
}

/** A simple top-down car: body, windscreen at the front (right), four wheels and a colour mark. */
@Composable
private fun Car(color: Int, lifted: Boolean) {
    val nudge by animateDpAsState(if (lifted) 6.dp else 0.dp, spring(dampingRatio = 0.5f), label = "nudge")
    Box(Modifier.offset(x = nudge).size(width = 54.dp, height = 32.dp)) {
        // wheels
        for ((x, y) in listOf(8 to 0, 36 to 0, 8 to 26, 36 to 26)) {
            Box(Modifier.offset(x = x.dp, y = y.dp).size(width = 10.dp, height = 6.dp).background(Color(0xFF212121), RoundedCornerShape(2.dp)))
        }
        Box(
            Modifier.padding(vertical = 3.dp).fillMaxWidth().fillMaxHeight()
                .background(carColors[color], RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 12.dp, bottomEnd = 12.dp)),
        )
        // windscreen
        Box(
            Modifier.offset(x = 36.dp, y = 7.dp).size(width = 9.dp, height = 18.dp)
                .background(Color(0xCCB3E5FC), RoundedCornerShape(3.dp)),
        )
        Text(
            carMarks[color],
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
