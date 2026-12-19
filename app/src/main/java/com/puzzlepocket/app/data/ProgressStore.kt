package com.puzzlepocket.app.data

import android.content.Context
import com.puzzlepocket.app.GameId
import com.puzzlepocket.core.progress.Leveling
import com.puzzlepocket.core.progress.Streak
import com.puzzlepocket.core.shop.BuyResult
import com.puzzlepocket.core.shop.Shop
import com.puzzlepocket.core.shop.ThemeCatalog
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
    val carLevel: Int = 1,
    val dailySudokuDoneDay: Long = -1,
    /** Spendable shop currency. Earned 1:1 with points; spending never lowers XP. */
    val coins: Long = 0,
    val ownedThemes: Set<String> = setOf(ThemeCatalog.DEFAULT_ID),
    val themeId: String = ThemeCatalog.DEFAULT_ID,
    val soundOn: Boolean = true,
    val adCoinsDay: Long = -1,
    val adCoinsClaims: Int = 0,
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
            coins = old.coins + points,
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
        val updated = _state.value.let { it.copy(totalPoints = it.totalPoints + points, coins = it.coins + points) }
        save(updated)
        return updated
    }

    fun buyTheme(id: String): BuyResult {
        val p = _state.value
        val (result, left) = Shop.buy(id, p.coins, p.ownedThemes)
        if (result == BuyResult.BOUGHT) save(p.copy(coins = left, ownedThemes = p.ownedThemes + id, themeId = id))
        return result
    }

    fun selectTheme(id: String) {
        val p = _state.value
        if (id in p.ownedThemes || ThemeCatalog.byId(id).price == 0) save(p.copy(themeId = id))
    }

    fun setSound(on: Boolean) = save(_state.value.copy(soundOn = on))

    /** How many "free coins" ads are left today. */
    fun adCoinsLeftToday(): Int {
        val p = _state.value
        return if (p.adCoinsDay == today()) (Shop.AD_COINS_PER_DAY - p.adCoinsClaims).coerceAtLeast(0) else Shop.AD_COINS_PER_DAY
    }

    /** Call only after the rewarded ad paid out. Returns false when today's limit is used up. */
    fun claimAdCoins(): Boolean {
        if (adCoinsLeftToday() <= 0) return false
        val p = _state.value
        val claims = if (p.adCoinsDay == today()) p.adCoinsClaims + 1 else 1
        save(p.copy(coins = p.coins + Shop.AD_COINS, adCoinsDay = today(), adCoinsClaims = claims))
        return true
    }

    fun setSortLevel(level: Int) = save(_state.value.copy(sortLevel = level))

    fun setCarLevel(level: Int) = save(_state.value.copy(carLevel = level))

    fun markDailySudokuDone() = save(_state.value.copy(dailySudokuDoneDay = today()))

    private fun save(p: PlayerProgress) {
        _state.value = p
        val editor = prefs.edit()
        editor.putLong("totalPoints", p.totalPoints)
        editor.putInt("streak", p.streak)
        editor.putLong("lastPlayedDay", p.lastPlayedDay)
        editor.putInt("gamesPlayed", p.gamesPlayed)
        editor.putInt("sortLevel", p.sortLevel)
        editor.putInt("carLevel", p.carLevel)
        editor.putLong("dailySudokuDoneDay", p.dailySudokuDoneDay)
        editor.putStringSet("playedGames", p.playedGames.map { it.name }.toSet())
        editor.putLong("coins", p.coins)
        editor.putStringSet("ownedThemes", p.ownedThemes)
        editor.putString("themeId", p.themeId)
        editor.putBoolean("soundOn", p.soundOn)
        editor.putLong("adCoinsDay", p.adCoinsDay)
        editor.putInt("adCoinsClaims", p.adCoinsClaims)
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
        carLevel = prefs.getInt("carLevel", 1).coerceAtLeast(1),
        dailySudokuDoneDay = prefs.getLong("dailySudokuDoneDay", -1),
        // Coins did not exist in 0.1.0: existing players start with their lifetime points.
        coins = prefs.getLong("coins", prefs.getLong("totalPoints", 0)).coerceAtLeast(0),
        // Only keep ids that still exist in the catalog (ignores tampered or removed values).
        ownedThemes = (prefs.getStringSet("ownedThemes", emptySet()).orEmpty()
            .filter { id -> ThemeCatalog.all.any { it.id == id } } + ThemeCatalog.DEFAULT_ID).toSet(),
        themeId = ThemeCatalog.byId(prefs.getString("themeId", null) ?: ThemeCatalog.DEFAULT_ID).id,
        soundOn = prefs.getBoolean("soundOn", true),
        adCoinsDay = prefs.getLong("adCoinsDay", -1),
        adCoinsClaims = prefs.getInt("adCoinsClaims", 0),
    ).let { if (it.themeId in it.ownedThemes) it else it.copy(themeId = ThemeCatalog.DEFAULT_ID) }
}
