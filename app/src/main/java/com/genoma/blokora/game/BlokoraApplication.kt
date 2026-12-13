package com.genoma.blokora.game

import android.app.Application
import com.genoma.blokora.game.di.AppContainer

class BlokoraApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
