package com.puzzlepocket.app

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk

class PuzzlePocketApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Must run once before any Play Games call. Sign-in then happens automatically.
        PlayGamesSdk.initialize(this)
    }
}
