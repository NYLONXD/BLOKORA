package com.genoma.blokora.game.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Opens real preference DataStores on files in a temporary folder. [reopen] closes the current
 * store and opens a new one on the same file, which is what an app restart looks like to it.
 */
class DataStoreHarness(folder: TemporaryFolder, name: String) {

    val file: File = File(folder.root, "$name.preferences_pb")
    private var scope = newScope()

    var store: DataStore<Preferences> = open()
        private set

    fun reopen(): DataStore<Preferences> {
        close()
        scope = newScope()
        store = open()
        return store
    }

    fun close() = runBlocking { scope.coroutineContext.job.cancelAndJoin() }

    private fun newScope() = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private fun open() = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = { file },
    )
}
