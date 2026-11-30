package com.puzzlepocket.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.puzzlepocket.app.ui.AppRoot
import com.puzzlepocket.app.ui.theme.PuzzlePocketTheme

class MainActivity : ComponentActivity() {
    private lateinit var services: AppServices

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        services = AppServices(this)
        services.play.checkSignIn()          // automatic Play Games sign-in result
        services.ads.gatherConsentThenStart() // consent form (EEA/UK) first, then ads

        setContent {
            PuzzlePocketTheme { AppRoot(services) }
        }
    }
}
