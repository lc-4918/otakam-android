package com.otakam.app.ui.routes

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.basemap.BasemapAccessStore
import com.otakam.app.basemap.BasemapRight
import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.basemap.PreferencesBasemapAccessStore
import com.otakam.app.data.db.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Le fond Otakam dans la vraie application : gratuit, il se choisit sans compte ni essai, y compris pour un
 * telephone dont l'essai etait fini avant la gratuite.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class OtakamBasemapSelectionTest {

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val db = AppDatabase.get(app)

    private fun settle() = repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }

    private fun currentBasemap() = runBlocking { db.settings().get() }!!.defaultBasemapId

    private fun selectOtakamFromAnotherBasemap() {
        runBlocking {
            app.repository.ensureSeed()
            db.settings().upsert(db.settings().get()!!.copy(defaultBasemapId = "osm"))
        }
        val vm = MainViewModel(app)
        settle()
        vm.selectBasemap(OtakamBasemap.PROVIDER_ID)
        settle()
    }

    @Test fun `sans compte ni essai, le fond Otakam se choisit`() {
        selectOtakamFromAnotherBasemap()
        assertEquals(OtakamBasemap.PROVIDER_ID, currentBasemap())
    }

    @Test fun `un essai fini avant la gratuite n empeche pas de choisir le fond Otakam`() {
        // Ce qu'une version a essai gardait d'un telephone sans droit.
        PreferencesBasemapAccessStore(app).save(BasemapAccessStore.Saved(BasemapRight.NONE, null, null, null))
        selectOtakamFromAnotherBasemap()
        assertEquals(OtakamBasemap.PROVIDER_ID, currentBasemap())
    }
}
