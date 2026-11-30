package com.puzzlepocket.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.FinishSummary

/** Shared frame for every game: back button, title, live stats, content, optional bottom bar. */
@Composable
fun GameScaffold(
    title: String,
    onBack: () -> Unit,
    stats: List<Pair<String, String>> = emptyList(),
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (stats.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stats.forEach { (label, value) -> StatChip(label, value, Modifier.weight(1f)) }
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            bottomBar()
        }
    }
}

@Composable
fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label.uppercase(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * End-of-game dialog. "Double points" is a rewarded ad and is shown only when one is ready.
 * [onPlayAgain] and [onHome] are where the app may show an interstitial (natural break).
 */
@Composable
fun GameOverDialog(
    summary: FinishSummary,
    rewardedReady: Boolean,
    onDoublePoints: () -> Unit,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    playAgainLabel: String = "Play again",
) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(summary.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(summary.detail, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text("+${summary.points} points", fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary)
                if (summary.newBest) Text("New personal best!", color = MaterialTheme.colorScheme.primary)
                if (summary.leveledUp) Text("Level up! You are now level ${summary.newLevel}", color = MaterialTheme.colorScheme.primary)
                if (rewardedReady) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onDoublePoints) { Text("▶ Watch an ad to double your points") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onPlayAgain) { Text(playAgainLabel) } },
        dismissButton = { TextButton(onClick = onHome) { Text("Home") } },
    )
}

/** Centers its content in the remaining space. */
@Composable
fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

fun formatTime(seconds: Long): String = "%d:%02d".format(seconds / 60, seconds % 60)
