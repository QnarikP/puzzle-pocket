package com.puzzlepocket.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.games.BlockDropScreen
import com.puzzlepocket.app.games.ColorSortScreen
import com.puzzlepocket.app.games.MemoryMatchScreen
import com.puzzlepocket.app.games.MergeScreen
import com.puzzlepocket.app.games.SlidePuzzleScreen
import com.puzzlepocket.app.games.SudokuScreen

/** Very small navigation: "home", "profile", "daily" or a GameId name. */
@Composable
fun AppRoot(services: AppServices) {
    var route by rememberSaveable { mutableStateOf("home") }
    val goHome = { route = "home" }
    if (route != "home") BackHandler { goHome() }

    when (route) {
        "home" -> HomeScreen(
            services,
            onOpenGame = { route = it.name },
            onOpenDaily = { route = "daily" },
            onOpenProfile = { route = "profile" },
        )
        "profile" -> ProfileScreen(services, onBack = goHome)
        "daily" -> SudokuScreen(services, onExit = goHome, startDaily = true)
        GameId.BLOCK_DROP.name -> BlockDropScreen(services, goHome)
        GameId.SUDOKU.name -> SudokuScreen(services, goHome)
        GameId.MERGE_TILES.name -> MergeScreen(services, goHome)
        GameId.COLOR_SORT.name -> ColorSortScreen(services, goHome)
        GameId.SLIDE_PUZZLE.name -> SlidePuzzleScreen(services, goHome)
        GameId.MEMORY_MATCH.name -> MemoryMatchScreen(services, goHome)
        else -> LaunchedEffect(route) { route = "home" }
    }
}
