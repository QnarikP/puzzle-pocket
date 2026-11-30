package com.puzzlepocket.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.puzzlepocket.core.audio.Sfx
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.StatChip
import com.puzzlepocket.app.ui.common.formatTime

@Composable
fun ProfileScreen(services: AppServices, onBack: () -> Unit) {
    val progress by services.store.state.collectAsState()
    val signedIn by services.play.signedIn.collectAsState()
    val name by services.play.playerName.collectAsState()
    val privacyRequired by services.ads.privacyOptionsRequired.collectAsState()

    GameScaffold(title = "Profile", onBack = onBack) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Text(if (signedIn) (name ?: "Signed in") else "Not signed in", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (!signedIn) {
                Button(onClick = { services.play.signIn() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign in with Google Play Games")
                }
                Text(
                    "Sign in to save scores on leaderboards and unlock achievements.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("Level", "${progress.level}", Modifier.weight(1f))
                StatChip("Points", "${progress.totalPoints}", Modifier.weight(1f))
                StatChip("Streak", "${progress.streak}", Modifier.weight(1f))
                StatChip("Games", "${progress.gamesPlayed}", Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Text("Personal bests", fontWeight = FontWeight.Bold)
            GameId.entries.forEach { game ->
                val best = progress.best[game]
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(game.title, Modifier.weight(1f))
                    Text(
                        when {
                            best == null -> "–"
                            game.lowerIsBetter -> formatTime(best)
                            else -> best.toString()
                        },
                    )
                }
                HorizontalDivider()
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { services.play.showAllLeaderboards() }, modifier = Modifier.fillMaxWidth()) { Text("Leaderboards") }
            OutlinedButton(onClick = { services.play.showAchievements() }, modifier = Modifier.fillMaxWidth()) { Text("Achievements") }
            if (privacyRequired) {
                OutlinedButton(onClick = { services.ads.showPrivacyOptions() }, modifier = Modifier.fillMaxWidth()) { Text("Privacy options (ads)") }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sound effects", Modifier.weight(1f))
                Switch(checked = progress.soundOn, onCheckedChange = { on ->
                    services.store.setSound(on)
                    if (on) services.sfx(Sfx.TAP)
                })
            }
        }
    }
}
