package com.puzzlepocket.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import com.puzzlepocket.app.ui.common.pressScale
import com.puzzlepocket.core.audio.Sfx
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.ads.BannerAd
import com.puzzlepocket.app.ui.common.formatTime

@Composable
fun HomeScreen(
    services: AppServices,
    onOpenGame: (GameId) -> Unit,
    onOpenDaily: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenShop: () -> Unit,
) {
    val progress by services.store.state.collectAsState()
    val signedIn by services.play.signedIn.collectAsState()
    val name by services.play.playerName.collectAsState()
    val adsReady by services.ads.adsReady.collectAsState()
    val dailyDone = progress.dailySudokuDoneDay == services.store.today()

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(span = { GridItemSpan(2) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Puzzle Pocket", fontSize = 26.sp, fontWeight = FontWeight.Black)
                            Text(
                                if (signedIn) "Hi, ${name ?: "player"}!" else "Playing offline",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(onClick = onOpenShop) {
                            Text("● ${progress.coins}  Shop", fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onOpenProfile) {
                            Icon(Icons.Filled.Person, contentDescription = "Profile")
                        }
                    }
                }
                item(span = { GridItemSpan(2) }) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(44.dp).background(MaterialTheme.colorScheme.secondary, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${progress.level}", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSecondary, fontSize = 20.sp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Level ${progress.level}", fontWeight = FontWeight.Bold)
                                    Text("${progress.pointsToNextLevel} points to level ${progress.level + 1}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("★ ${progress.totalPoints}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    Text("🔥 ${progress.streak} day streak", fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress.levelProgress },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                            )
                        }
                    }
                }
                item(span = { GridItemSpan(2) }) {
                    Card(
                        onClick = onOpenDaily,
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF00897B)),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("📅", fontSize = 30.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Daily Sudoku", fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    if (dailyDone) "Done today ✓ Come back tomorrow" else "Same puzzle for everyone today. Beat the leaderboard!",
                                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
                itemsIndexed(GameId.entries) { index, game ->
                    GameCard(game, index, best = progress.best[game], onClick = { services.sfx(Sfx.TAP); onOpenGame(game) })
                }
                item(span = { GridItemSpan(2) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { services.play.showAllLeaderboards() }, modifier = Modifier.weight(1f)) {
                            Text("🏆 Leaderboards")
                        }
                        OutlinedButton(onClick = { services.play.showAchievements() }, modifier = Modifier.weight(1f)) {
                            Text("🎖 Achievements")
                        }
                    }
                }
            }
            // Banner on the menu only, away from game controls.
            if (adsReady) BannerAd(services.ads.bannerId)
        }
    }
}

@Composable
private fun GameCard(game: GameId, index: Int, best: Long?, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    // Staggered entrance: cards rise and fade in one after another.
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(60L * index)
        appear.animateTo(1f, tween(320))
    }
    Column(
        Modifier
            .graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 40f }
            .pressScale(interaction)
            .aspectRatio(0.95f)
            .background(
                Brush.verticalGradient(listOf(game.color, game.color.copy(red = game.color.red * 0.8f, green = game.color.green * 0.8f, blue = game.color.blue * 0.8f))),
                RoundedCornerShape(20.dp),
            )
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(14.dp),
    ) {
        Text(game.symbol, fontSize = 40.sp, color = Color.White)
        Spacer(Modifier.weight(1f))
        Text(game.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
        Text(game.tagline, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f), lineHeight = 13.sp)
        if (best != null) {
            Text(
                "Best: " + if (game.lowerIsBetter) formatTime(best) else best.toString(),
                fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
