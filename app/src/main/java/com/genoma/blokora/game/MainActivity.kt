package com.genoma.blokora.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.genoma.blokora.game.presentation.BlokoraApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The system splash shows the GENOMA logo until the first frame, which draws the same
        // logo in the same place: the Compose splash then adds the loading bar.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BlokoraApplication).container
        setContent { BlokoraApp(container.preferences) }
    }
}
