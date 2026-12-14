package com.otakam.app.ui.routes

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.basemap.BasemapAccessStore
import com.otakam.app.basemap.BasemapRight
import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.basemap.PreferencesBasemapAccessStore
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.SettingsEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Le fond Otakam dans la vraie application : choisi sans droit, il ouvre sa page d'apercu au lieu de
 * s'afficher ; avec le droit, il se choisit ; le droit fini, la carte revient sur le fond par defaut.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class OtakamBasemapSelectionTest {

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val db = AppDatabase.get(app)
    private val hour = 3600_000L

    private fun settle() = repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }

    private fun storedRight(right: BasemapRight, untilMs: Long?) =
        PreferencesBasemapAccessStore(app).save(BasemapAccessStore.Saved(right, untilMs, false, "jeton", untilMs))

    private fun currentBasemap() = runBlocking { db.settings().get() }!!.defaultBasemapId

    @Test fun `sans droit, choisir le fond Otakam ouvre son apercu et ne change pas la carte`() {
        runBlocking { app.repository.ensureSeed() }
        val vm = MainViewModel(app)
        settle()
        val before = currentBasemap()
        vm.selectBasemap(OtakamBasemap.PROVIDER_ID)
        settle()
        assertNotNull(vm.otakamOffer.value)
        assertEquals(before, currentBasemap())
        vm.dismissOtakamOffer()
        assertNull(vm.otakamOffer.value)
    }

    @Test fun `pendant l essai, le fond Otakam se choisit`() {
        storedRight(BasemapRight.TRIAL, System.currentTimeMillis() + 48 * hour)
        runBlocking { app.repository.ensureSeed() }
        val vm = MainViewModel(app)
        settle()
        vm.selectBasemap(OtakamBasemap.PROVIDER_ID)
        settle()
        assertNull(vm.otakamOffer.value)
        assertEquals(OtakamBasemap.PROVIDER_ID, currentBasemap())
    }

    @Test fun `le droit fini, la carte revient sur le fond par defaut`() {
        storedRight(BasemapRight.NONE, null)
        runBlocking {
            app.repository.ensureSeed()
            db.settings().upsert(db.settings().get()!!.copy(defaultBasemapId = OtakamBasemap.PROVIDER_ID))
        }
        MainViewModel(app)
        settle()
        assertEquals(SettingsEntity().defaultBasemapId, currentBasemap())
    }
}
