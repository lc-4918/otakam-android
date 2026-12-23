package com.otakam.app.data.sync

import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.account.Account
import com.otakam.app.account.AccountApi
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountStore
import com.otakam.app.account.ReversibleCipher
import com.otakam.app.account.ScriptedServer
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.LayerEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID

/** Un passage demande depuis l'ecran ("Synchroniser maintenant"), donc depuis le thread principal. */
@RunWith(RobolectricTestRunner::class)
class SyncCoordinatorTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val syncStore = SyncStore(context.getSharedPreferences("sync-${UUID.randomUUID()}", 0))
    private val accountStore = AccountStore(context.getSharedPreferences("account-${UUID.randomUUID()}", 0), ReversibleCipher())

    @After fun close() = database.close()

    private object NoFiles : SyncLayerFiles {
        override suspend fun readLayerGeoJson(layer: LayerEntity): String? = null
        override suspend fun writeReceivedGeometry(layer: LayerEntity, geoJson: String) = layer
        override suspend fun deleteLayerFiles(geometryFile: String) = Unit
    }

    private fun coordinator(transport: BinaryTransport): SyncCoordinator {
        val photos = SyncPhotos(File(context.filesDir, "images"), syncStore) { null }
        val engine = SyncEngine(database, SyncApi("https://otakam.test", "1.0.0", transport), syncStore, NoFiles, photos)
        val session = AccountSession(AccountApi("https://otakam.test", "1.0.0", ScriptedServer()), accountStore, "test:/oauth")
        return SyncCoordinator(database, engine, syncStore, session, SyncScheduler(context))
    }

    private fun signIn() = accountStore.saveSession("token", Account(7, "jeanne", "jeanne@example.org", hasPassword = true))

    @Test fun `a run asked from the main thread keeps the network off it`() {
        signIn()
        val calledOnMainThread = mutableListOf<Boolean>()
        val coordinator = coordinator { _, url, _, _ ->
            calledOnMainThread += Looper.myLooper() == Looper.getMainLooper()
            val body = if (url.endsWith("/status")) """{"entitled":true}"""
            else """{"serverTime":"2026-12-23T10:00:00Z","revision":0}"""
            BinaryResponse(200, emptyMap(), body.toByteArray())
        }
        assertEquals(Looper.getMainLooper(), Looper.myLooper())
        assertEquals(SyncOutcome.Done(), runBlocking { coordinator.runNow() })
        assertEquals(listOf(false, false), calledOnMainThread)
        assertFalse(coordinator.state.value.running)
    }

    @Test fun `an unreadable answer is an error, not a crash`() {
        signIn()
        val coordinator = coordinator { _, _, _, _ -> BinaryResponse(200, emptyMap(), "<html>Wi-Fi</html>".toByteArray()) }
        assertEquals(SyncOutcome.Failed(SyncEngine.ERROR_UNREADABLE), runBlocking { coordinator.runNow() })
        assertEquals(SyncEngine.ERROR_UNREADABLE, coordinator.state.value.lastError)
        assertFalse(coordinator.state.value.running)
    }

    @Test fun `signed out, nothing is sent`() {
        val coordinator = coordinator { _, _, _, _ -> error("aucun envoi attendu") }
        assertNull(runBlocking { coordinator.runNow() })
    }
}
