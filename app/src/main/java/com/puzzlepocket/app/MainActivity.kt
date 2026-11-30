package com.puzzlepocket.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.puzzlepocket.app.ui.AppRoot
import com.puzzlepocket.app.ui.theme.PuzzlePocketTheme
import com.puzzlepocket.app.ui.theme.isLight
import com.puzzlepocket.core.shop.ThemeCatalog

class MainActivity : ComponentActivity() {
    private lateinit var services: AppServices

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        services = AppServices(this)
        services.play.checkSignIn()          // automatic Play Games sign-in result
        services.ads.gatherConsentThenStart() // consent form (EEA/UK) first, then ads

        setContent {
            val progress by services.store.state.collectAsState()
            val theme = ThemeCatalog.byId(progress.themeId)
            // Status/navigation bar icons must contrast with the theme (dark icons on "Paper Light").
            LaunchedEffect(theme.id) {
                val style = if (theme.isLight()) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                else SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            PuzzlePocketTheme(theme) { AppRoot(services) }
        }
    }

    override fun onDestroy() {
        services.sound.release()
        super.onDestroy()
    }
}
