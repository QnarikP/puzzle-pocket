package com.puzzlepocket.app.play

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.annotation.StringRes
import com.google.android.gms.games.PlayGames
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play Games Services v2: this is the app's "Sign in with Google".
 * Players are signed in automatically with their Play Games profile on app start;
 * [signIn] is only needed if the automatic sign-in failed or was declined.
 */
class PlayGamesManager(private val activity: Activity) {
    private val _signedIn = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _playerName = MutableStateFlow<String?>(null)
    val playerName: StateFlow<String?> = _playerName.asStateFlow()

    fun checkSignIn() {
        PlayGames.getGamesSignInClient(activity).isAuthenticated()
            .addOnCompleteListener { task -> onAuthResult(task.isSuccessful && task.result.isAuthenticated()) }
    }

    fun signIn() {
        PlayGames.getGamesSignInClient(activity).signIn()
            .addOnCompleteListener { task -> onAuthResult(task.isSuccessful && task.result.isAuthenticated()) }
    }

    private fun onAuthResult(ok: Boolean) {
        _signedIn.value = ok
        if (ok) {
            PlayGames.getPlayersClient(activity).currentPlayer
                .addOnSuccessListener { player -> _playerName.value = player.displayName }
        }
    }

    fun submitScore(@StringRes leaderboard: Int, score: Long) {
        val id = idOrNull(leaderboard) ?: return
        if (!_signedIn.value) return
        PlayGames.getLeaderboardsClient(activity).submitScore(id, score)
    }

    fun unlock(@StringRes achievement: Int) {
        val id = idOrNull(achievement) ?: return
        if (!_signedIn.value) return
        PlayGames.getAchievementsClient(activity).unlock(id)
    }

    fun showLeaderboard(@StringRes leaderboard: Int) {
        val id = idOrNull(leaderboard) ?: return
        launch(PlayGames.getLeaderboardsClient(activity).getLeaderboardIntent(id))
    }

    fun showAllLeaderboards() = launch(PlayGames.getLeaderboardsClient(activity).allLeaderboardsIntent)

    fun showAchievements() = launch(PlayGames.getAchievementsClient(activity).achievementsIntent)

    private fun launch(task: Task<Intent>) {
        if (!_signedIn.value) {
            signIn()
            return
        }
        task.addOnSuccessListener { intent ->
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, REQUEST_UI)
        }.addOnFailureListener { Log.w(TAG, "Play Games UI failed", it) }
    }

    /** Returns null (and logs) while the id is still a placeholder from games-ids.xml. */
    private fun idOrNull(@StringRes res: Int): String? {
        val id = activity.getString(res)
        if (id.startsWith("REPLACE_")) {
            Log.i(TAG, "Skipping Play Games call: placeholder id $id")
            return null
        }
        return id
    }

    companion object {
        private const val TAG = "PlayGames"
        private const val REQUEST_UI = 9004
    }
}
