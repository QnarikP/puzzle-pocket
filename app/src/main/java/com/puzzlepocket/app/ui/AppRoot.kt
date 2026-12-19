package com.puzzlepocket.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.GameId
import com.puzzlepocket.app.games.BlockDropScreen
import com.puzzlepocket.app.games.CarSortScreen
import com.puzzlepocket.app.games.ColorSortScreen
import com.puzzlepocket.app.games.MemoryMatchScreen
import com.puzzlepocket.app.games.MergeScreen
import com.puzzlepocket.app.games.SlidePuzzleScreen
import com.puzzlepocket.app.games.SudokuScreen

/** Very small navigation: "home", "profile", "shop", "daily" or a GameId name. */
@Composable
fun AppRoot(services: AppServices) {
    var route by rememberSaveable { mutableStateOf("home") }
    val goHome = { route = "home" }
    if (route != "home") BackHandler { goHome() }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            if (targetState == "home") {
                (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 6 }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { it / 4 })
            } else {
                (fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.94f)) togetherWith fadeOut(tween(160))
            }
        },
        label = "screens",
    ) { screen ->
        when (screen) {
            "home" -> HomeScreen(
                services,
                onOpenGame = { route = it.name },
                onOpenDaily = { route = "daily" },
                onOpenProfile = { route = "profile" },
                onOpenShop = { route = "shop" },
            )
            "profile" -> ProfileScreen(services, onBack = goHome)
            "shop" -> ShopScreen(services, onBack = goHome)
            "daily" -> SudokuScreen(services, onExit = goHome, startDaily = true)
            GameId.BLOCK_DROP.name -> BlockDropScreen(services, goHome)
            GameId.SUDOKU.name -> SudokuScreen(services, goHome)
            GameId.MERGE_TILES.name -> MergeScreen(services, goHome)
            GameId.COLOR_SORT.name -> ColorSortScreen(services, goHome)
            GameId.CAR_SORT.name -> CarSortScreen(services, goHome)
            GameId.SLIDE_PUZZLE.name -> SlidePuzzleScreen(services, goHome)
            GameId.MEMORY_MATCH.name -> MemoryMatchScreen(services, goHome)
            else -> LaunchedEffect(screen) { route = "home" }
        }
    }
}
