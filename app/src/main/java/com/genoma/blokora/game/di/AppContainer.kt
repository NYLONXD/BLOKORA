package com.genoma.blokora.game.di

import android.annotation.SuppressLint
import android.content.Context
import com.genoma.blokora.game.account.AccountService
import com.genoma.blokora.game.account.CloudStore
import com.genoma.blokora.game.account.CloudSync
import com.genoma.blokora.game.account.DataStoreAccountRepository
import com.genoma.blokora.game.account.FileProfilePhotos
import com.genoma.blokora.game.account.FirebaseGoogleAuth
import com.genoma.blokora.game.account.FirestoreCloudStore
import com.genoma.blokora.game.account.SyncedStatisticsRepository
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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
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

    /** Work that should finish even if the screen that started it closes (e.g. a photo download). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Firebase, when this build has a project (app/google-services.json). Without one the game
     * runs as before: guests only, everything on the phone.
     */
    private val firebase: FirebaseApp? =
        FirebaseApp.getApps(appContext).firstOrNull() ?: FirebaseApp.initializeApp(appContext)

    private val google = FirebaseGoogleAuth(
        context = appContext,
        auth = firebase?.let(FirebaseAuth::getInstance),
        webClientId = firebase?.let { appContext.webClientId() },
    )

    /** The stats on the phone. The rest of the app uses [statistics], which also syncs them. */
    private val localStatistics = DataStoreStatisticsRepository(appContext.statisticsDataStore)

    private val sync = CloudSync(
        cloud = firebase?.let { FirestoreCloudStore(FirebaseFirestore.getInstance(it)) } ?: CloudStore.None,
        local = localStatistics,
        currentUserId = { google.currentUserId },
        scope = appScope,
    )

    val preferences: GamePreferences = DataStoreGamePreferences(appContext.settingsDataStore)
    val statistics: StatisticsRepository = SyncedStatisticsRepository(localStatistics, sync)
    val savedGames: SavedGameRepository = DataStoreSavedGameRepository(appContext.savedGameDataStore)

    val feedback: GameFeedback = GameFeedback.None

    val accounts = AccountService(
        repository = DataStoreAccountRepository(appContext.accountDataStore),
        google = google,
        sync = sync,
        localStats = localStatistics,
        photos = FileProfilePhotos(File(appContext.filesDir, "profile")),
        scope = appScope,
    )

    init {
        accounts.start()
    }

    /**
     * The Web client ID that Firebase made for Google sign-in. The google-services plugin writes
     * it from google-services.json, so it exists only when that file does: hence the lookup by name.
     */
    @SuppressLint("DiscouragedApi")
    private fun Context.webClientId(): String? {
        val id = resources.getIdentifier("default_web_client_id", "string", packageName)
        return if (id != 0) getString(id) else null
    }

    /** Each game screen gets its own controller (and random generator). */
    fun newGameController(): GameController = GameController(
        trayGenerator = BlockGenerator(),
        scoreManager = ScoreManager(),
    )
}
