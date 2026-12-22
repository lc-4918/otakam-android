package com.otakam.app.ui.routes

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.location.LocationHub
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.MapSurface
import com.otakam.app.ui.measure.LockedTrack
import com.otakam.app.ui.measure.MeasureMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * La mesure sur trace, l'ecran entier compose pour de vrai (meme montage que TrackEditScreenTest) : base,
 * depot, ViewModel et fichiers de geometrie de production, la carte remplacee par un espion. Les taps de
 * la mesure sont joues comme MapLibre les joue : par `onRawTap`.
 *
 * Sans carte, l'index de rendu ne sait pas quelle trace passe sous le doigt (`lineKeysNear` est vide) :
 * le chemin complet se joue donc depuis une trace dont le profil est ouvert, ou le tap s'y rabat d'office.
 * Ne sont pas testes ici, faute de projection : le glisser des pastilles et le cadrage.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class TrackMeasureScreenTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()

    private class SpySurface : MapSurface {
        var controller: MapController? = null
        @Composable override fun Render(
            modifier: Modifier, controller: MapController,
            styleJson: String?, ambientCacheMb: Int,
            onReady: () -> Unit,
        ) {
            SideEffect { this.controller = controller }
        }
    }

    private val surface = SpySurface()
    private val map: MapController get() = requireNotNull(surface.controller)
    private val states get() = ViewModelProvider(compose.activity)[MapScreenStates::class.java]

    @Before fun trackingOff() {
        LocationHub.stopRequestedByUser()
        TrackWatch.setDashboard(false)
    }

    private fun settings() = runBlocking {
        // Le geocodeur vise une adresse locale morte : la ligne en base se lit sans les reglages de
        // l'administration (cf. MobileAdminSettings).
        app.repository.adminSettingsApplied = false
        app.repository.ensureSeed()
        val current = app.repository.settings.get() ?: SettingsEntity()
        app.repository.settings.upsert(current.copy(trackMeasureEnabled = true, geocodingUrl = "http://127.0.0.1:1"))
    }

    /** Une trace du sud au nord a 6 deg de longitude, qui monte de 100 m a 300 m. */
    private fun climbingTrack(name: String, file: String): Long = runBlocking {
        val geojson = """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":""" +
            """{"type":"LineString","coordinates":[[6.0,45.0,100],[6.0,45.01,200],[6.0,45.02,300]]},""" +
            """"properties":{}}]}"""
        java.io.File(java.io.File(app.filesDir, "layers").apply { mkdirs() }, file).writeText(geojson)
        app.repository.layers.insert(
            LayerEntity(name = name, folderId = null, geometryFile = file, hasLine = true,
                west = 6.0, east = 6.0, south = 45.0, north = 45.02)
        )
    }

    private fun open() {
        compose.setContent { MaterialTheme { MainScreen(onSettings = {}, map = surface) } }
        compose.waitForIdle()
        waitFor { surface.controller != null }
        waitFor { compose.onAllNodesWithContentDescription(app.getString(R.string.measure_title)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ruler() = compose.onNodeWithContentDescription(app.getString(R.string.measure_title)).performClick()

    private fun waitFor(condition: () -> Boolean) {
        repeat(200) {
            if (!compose.mainClock.autoAdvance) compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            if (condition()) return
            Thread.sleep(100)
        }
        val m = states.measure
        throw AssertionError("condition jamais remplie : mode=${m.mode} start=${m.start} end=${m.end} locked=${m.locked} " +
            "track=${m.track != null} sheet=${present("measure_sheet")}")
    }

    private fun present(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun shown(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun rawTap(lon: Double, lat: Double) = compose.runOnUiThread { map.onRawTap?.invoke(lon, lat) }

    /**
     * Profil ouvert, regle : la mesure se fait sur cette trace, deux taps suffisent, la feuille montre
     * distance, duree et denivele de A vers B. Inverser A et B retourne le denivele ; Nouvelle mesure
     * redemande A sur la meme trace ; la croix referme tout.
     */
    @Test fun `mesurer sur la trace du profil ouvert`() {
        settings()
        val id = climbingTrack("Montee du Replat", "measure-a.geojson")
        open()
        // Le profil s'ouvre au tap sur la trace, comme sur la carte.
        compose.runOnUiThread { map.onPickLine?.invoke("ly$id", 6.0, 45.01) }
        waitFor { runCatching { requireNotNull(ViewModelProvider(compose.activity)[MainViewModel::class.java].activeLayerId.value) }.isSuccess }

        ruler()
        val measure = states.measure
        waitFor { measure.picking }
        assertEquals("la trace du profil est retenue", LockedTrack(id, "Montee du Replat"), measure.locked)
        assertTrue("la consigne la nomme", shown(app.getString(R.string.measure_pick_start_on, "Montee du Replat")))

        // Taps a cote de la trace : ils s'y rabattent quand meme.
        rawTap(6.01, 45.005)
        waitFor { measure.start != null }
        assertTrue("2e etape", shown(app.getString(R.string.measure_pick_end, "Montee du Replat")))
        rawTap(6.01, 45.015)
        waitFor { measure.mode == MeasureMode.RESULT && present("measure_sheet") && present("measure_ascent") }
        assertEquals(1112.0, measure.meters!!, 5.0)
        assertTrue("la duree estimee", present("measure_duration"))
        assertTrue("la regle reste allumee", measure.active)
        assertTrue("le denivele positif dans le sens A vers B", shown("100 m"))

        compose.onNodeWithTag("measure_swap").performClick()
        waitFor { measure.start!!.alongM > measure.end!!.alongM }

        compose.onNodeWithTag("measure_new").performClick()
        waitFor { measure.picking && measure.start == null }
        assertEquals("toujours sur la meme trace", id, measure.locked?.layerId)

        ruler()
        waitFor { !measure.active }
        assertNull("plus aucun tap detourne", map.onRawTap)
    }

    /** Sans trace sous le doigt, la mesure le dit au lieu de rester muette. */
    @Test fun `un tap loin de toute trace le dit`() {
        settings()
        climbingTrack("Montee", "measure-b.geojson")
        open()
        ruler()
        val measure = states.measure
        waitFor { measure.picking }
        // Horloge figee : le message reste le temps de le lire.
        compose.mainClock.autoAdvance = false
        rawTap(7.0, 46.0)
        waitFor { present("measure_notice") }
        assertTrue(shown(app.getString(R.string.measure_no_track)))
        assertNull("rien n'est pose", measure.start)
    }
}
