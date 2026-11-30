package com.puzzlepocket.app

import android.app.Activity
import com.puzzlepocket.app.ads.AdsManager
import com.puzzlepocket.app.audio.SoundPlayer
import com.puzzlepocket.app.data.ProgressStore
import com.puzzlepocket.app.play.PlayGamesManager
import com.puzzlepocket.core.audio.Sfx

/** What the game-over dialog shows. [win] = solved/completed (confetti + win sound), false = lost. */
data class FinishSummary(
    val title: String,
    val detail: String,
    val points: Int,
    val newBest: Boolean,
    val leveledUp: Boolean,
    val newLevel: Int,
    val win: Boolean,
    val id: Long = System.nanoTime(),
)

/** Single place that connects games to points, coins, sounds, leaderboards, achievements and ads. */
class AppServices(activity: Activity) {
    val store = ProgressStore(activity)
    val play = PlayGamesManager(activity)
    val ads = AdsManager(activity)
    val sound = SoundPlayer(enabled = { store.state.value.soundOn })

    fun sfx(effect: Sfx) = sound.play(effect)

    /**
     * Records a finished game.
     * [leaderboardScore] goes on the game's leaderboard (score, time in ms, level...); null = don't submit.
     * [bestScore] is the local personal best value (see [GameId.lowerIsBetter]); null = not a record.
     */
    fun finishGame(
        game: GameId,
        leaderboardScore: Long?,
        bestScore: Long?,
        points: Int,
        title: String,
        detail: String,
        win: Boolean = true,
    ): FinishSummary {
        val safePoints = points.coerceIn(0, MAX_POINTS_PER_GAME)
        val result = store.recordGame(game, bestScore, safePoints)
        val p = result.progress

        if (leaderboardScore != null && leaderboardScore in game.plausible) play.submitScore(game.leaderboard, leaderboardScore)
        play.submitScore(R.string.leaderboard_total_points, p.totalPoints)

        play.unlock(R.string.achievement_first_game)
        if (p.playedGames.size == GameId.entries.size) play.unlock(R.string.achievement_try_them_all)
        if (p.totalPoints >= 1_000) play.unlock(R.string.achievement_points_1000)
        if (p.totalPoints >= 10_000) play.unlock(R.string.achievement_points_10000)
        if (p.streak >= 7) play.unlock(R.string.achievement_streak_7)

        sfx(if (win || result.newBest) Sfx.WIN else Sfx.LOSE)
        return FinishSummary(title, detail, safePoints, result.newBest, result.leveledUp, p.level, win)
    }

    /** "Double points" reward after a game. */
    fun grantBonus(points: Int) {
        val p = store.addPoints(points.coerceIn(0, MAX_POINTS_PER_GAME))
        play.submitScore(R.string.leaderboard_total_points, p.totalPoints)
        sfx(Sfx.COIN)
    }

    companion object {
        /** Sanity cap so a bug (or a tampered value) can't push absurd totals to the leaderboard. */
        const val MAX_POINTS_PER_GAME = 50_000
    }
}
