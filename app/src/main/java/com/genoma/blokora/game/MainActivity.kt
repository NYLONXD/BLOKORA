package com.genoma.blokora.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.genoma.blokora.game.presentation.game.GameRoute
import com.genoma.blokora.game.presentation.theme.BlokoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BlokoraTheme {
                // Until the home screen arrives (Step 13), Home leaves the app; the game is saved.
                GameRoute(onHome = ::finish)
            }
        }
    }
}
