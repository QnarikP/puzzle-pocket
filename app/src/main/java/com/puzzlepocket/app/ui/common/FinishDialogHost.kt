package com.puzzlepocket.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.FinishSummary
import com.puzzlepocket.app.ui.theme.LocalTileColors

/** Shows [GameOverDialog] for [summary] and wires rewarded "double points" + interstitial break. */
@Composable
fun FinishDialogHost(
    services: AppServices,
    summary: FinishSummary?,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    playAgainLabel: String = "Play again",
) {
    if (summary == null) return
    if (summary.win || summary.newBest) Confetti(LocalTileColors.current, seed = summary.id.toInt())
    var doubled by remember(summary) { mutableStateOf(false) }
    val rewardedReady by services.ads.rewardedReady.collectAsState()
    GameOverDialog(
        summary = if (doubled) summary.copy(points = summary.points * 2) else summary,
        rewardedReady = rewardedReady && !doubled,
        onDoublePoints = {
            services.ads.showRewarded {
                services.grantBonus(summary.points)
                doubled = true
            }
        },
        onPlayAgain = { services.ads.onGameFinishedBreak(onPlayAgain) },
        onHome = { services.ads.onGameFinishedBreak(onHome) },
        playAgainLabel = playAgainLabel,
    )
}
