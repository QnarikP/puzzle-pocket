package com.puzzlepocket.app.data

import android.content.Context
import com.puzzlepocket.app.GameId
import com.puzzlepocket.core.progress.Leveling
import com.puzzlepocket.core.progress.Streak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class PlayerProgress(
    val totalPoints: Long = 0,
    val streak: Int = 0,
    val lastPlayedDay: Long = -1,
    val gamesPlayed: Int = 0,
    val best: Map<GameId, Long> = emptyMap(),
    val playedGames: Set<GameId> = emptySet(),
    val sortLevel: Int = 1,
    val dailySudokuDoneDay: Long = -1,
) {
    /** XP equals lifetime points, so one bar grows from every game. */
    val level: Int get() = Leveling.levelForXp(totalPoints)
    val levelProgress: Float get() = Leveling.progressInLevel(totalPoints)
    val pointsToNextLevel: Long get() = Leveling.xpForLevel(level + 1) - totalPoints
}

/** Result of recording one finished game. */
data class RecordResult(val newBest: Boolean, val leveledUp: Boolean, val progress: PlayerProgress)

/**
 * Local progress on the device (SharedPreferences).
 * Next step: mirror this into Play Games "Saved Games" so progress survives a phone change.
 */
class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<PlayerProgress> = _state.asStateFlow()

    fun today(): Long = LocalDate.now().toEpochDay()

    fun recordGame(game: GameId, score: Long?, points: Int): RecordResult {
        val old = _state.value
        val day = today()
        val previousBest = old.best[game]
        val newBest = score != null && (previousBest == null ||
            (if (game.lowerIsBetter) score < previousBest else score > previousBest))
        val updated = old.copy(
            totalPoints = old.totalPoints + points,
            streak = Streak.update(old.streak, old.lastPlayedDay, day),
            lastPlayedDay = day,
            gamesPlayed = old.gamesPlayed + 1,
            best = if (newBest && score != null) old.best + (game to score) else old.best,
            playedGames = old.playedGames + game,
        )
        save(updated)
        return RecordResult(newBest, updated.level > old.level, updated)
    }

    /** Bonus points (for example "double points" from a rewarded ad). */
    fun addPoints(points: Int): PlayerProgress {
        val updated = _state.value.let { it.copy(totalPoints = it.totalPoints + points) }
        save(updated)
        return updated
    }

    fun setSortLevel(level: Int) = save(_state.value.copy(sortLevel = level))

    fun markDailySudokuDone() = save(_state.value.copy(dailySudokuDoneDay = today()))

    private fun save(p: PlayerProgress) {
        _state.value = p
        val editor = prefs.edit()
        editor.putLong("totalPoints", p.totalPoints)
        editor.putInt("streak", p.streak)
        editor.putLong("lastPlayedDay", p.lastPlayedDay)
        editor.putInt("gamesPlayed", p.gamesPlayed)
        editor.putInt("sortLevel", p.sortLevel)
        editor.putLong("dailySudokuDoneDay", p.dailySudokuDoneDay)
        editor.putStringSet("playedGames", p.playedGames.map { it.name }.toSet())
        for (g in GameId.entries) {
            val v = p.best[g]
            if (v != null) editor.putLong("best_${g.name}", v) else editor.remove("best_${g.name}")
        }
        editor.apply()
    }

    private fun load(): PlayerProgress = PlayerProgress(
        totalPoints = prefs.getLong("totalPoints", 0),
        streak = prefs.getInt("streak", 0),
        lastPlayedDay = prefs.getLong("lastPlayedDay", -1),
        gamesPlayed = prefs.getInt("gamesPlayed", 0),
        best = GameId.entries.mapNotNull { g ->
            if (prefs.contains("best_${g.name}")) g to prefs.getLong("best_${g.name}", 0) else null
        }.toMap(),
        playedGames = prefs.getStringSet("playedGames", emptySet()).orEmpty()
            .mapNotNull { name -> GameId.entries.firstOrNull { it.name == name } }.toSet(),
        sortLevel = prefs.getInt("sortLevel", 1),
        dailySudokuDoneDay = prefs.getLong("dailySudokuDoneDay", -1),
    )
}
