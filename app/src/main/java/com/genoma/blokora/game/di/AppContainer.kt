package com.genoma.blokora.game.di

import android.content.Context
import com.genoma.blokora.game.R
import com.genoma.blokora.game.account.AccountService
import com.genoma.blokora.game.account.CredentialManagerGoogleAuth
import com.genoma.blokora.game.account.DataStoreAccountRepository
import com.genoma.blokora.game.account.FileProfilePhotos
import com.genoma.blokora.game.data.accountDataStore
import com.genoma.blokora.game.data.DataStoreGamePreferences
import com.genoma.blokora.game.data.DataStoreSavedGameRepository
import com.genoma.blokora.game.data.DataStoreStatisticsRepository
import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.StatisticsRepository
import com.genoma.blokora.game.data.savedGameDataStore
import com.genoma.blokora.game.data.settingsDataStore
import com.genoma.blokora.game.data.statisticsDataStore
import com.genoma.blokora.game.domain.engine.BlockGenerator
import com.genoma.blokora.game.domain.engine.GameController
import com.genoma.blokora.game.domain.engine.ScoreManager
import com.genoma.blokora.game.feedback.GameFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * Manual dependency injection: the app's long-lived objects, created once in
 * [com.genoma.blokora.game.BlokoraApplication] and handed to ViewModels by their factories.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferences: GamePreferences = DataStoreGamePreferences(appContext.settingsDataStore)
    val statistics: StatisticsRepository = DataStoreStatisticsRepository(appContext.statisticsDataStore)
    val savedGames: SavedGameRepository = DataStoreSavedGameRepository(appContext.savedGameDataStore)

    val feedback: GameFeedback = GameFeedback.None

    /** Work that should finish even if the screen that started it closes (e.g. a photo download). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val accounts = AccountService(
        repository = DataStoreAccountRepository(appContext.accountDataStore),
        google = CredentialManagerGoogleAuth(appContext, appContext.getString(R.string.google_web_client_id)),
        photos = FileProfilePhotos(File(appContext.filesDir, "profile")),
        scope = appScope,
    )

    /** Each game screen gets its own controller (and random generator). */
    fun newGameController(): GameController = GameController(
        trayGenerator = BlockGenerator(),
        scoreManager = ScoreManager(),
    )
}
