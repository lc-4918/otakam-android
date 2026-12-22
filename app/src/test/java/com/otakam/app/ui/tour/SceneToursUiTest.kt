package com.otakam.app.ui.tour

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.location.LocationHub
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.MapSurface
import com.otakam.app.ui.nav.AppRoot
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.theme.OtakamTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Les visites faites de scenes, jouees dans l'application entiere : chaque etape doit trouver l'element qu'elle
 * montre, et la visite ne doit rien laisser derriere elle.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w412dp-h869dp-xhdpi", application = TestOtakamApp::class)
class SceneToursUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val tour get() = ViewModelProvider(compose.activity)[GuidedTourState::class.java]

    /** La carte n'est pas dessinee dans ces tests : ce qu'elle place, infobulle comprise, n'est pas a l'ecran. */
    private val drawnByMap = setOf(TourTarget.MAP_TRACK, TourTarget.MAP_WAYPOINT, TourTarget.WAYPOINT_BUBBLE, TourTarget.WAYPOINT_EDIT)

    private object BlankMap : MapSurface {
        @Composable override fun Render(
            modifier: Modifier, controller: MapController, styleJson: String?, ambientCacheMb: Int, onReady: () -> Unit,
        ) = Unit
    }

    /** Ce que l'utilisateur a range : ses traces, ses cartes et ses reglages. */
    private data class Stored(val layers: List<LayerEntity>, val maps: List<Any>, val images: Int, val settings: SettingsEntity)

    private fun stored() = runBlocking {
        val repository = app.repository
        Stored(repository.layers.all().first(), repository.providers.all().first() + repository.composites.all().first(),
            app.filesDir.resolve("images").listFiles().orEmpty().size, repository.settings.get()!!)
    }

    @Before fun open() {
        LocationHub.stopRequestedByUser()
        TrackWatch.setDashboard(false)
        runBlocking {
            app.repository.adminSettingsApplied = false
            app.repository.ensureSeed()
            val current = app.repository.settings.get() ?: SettingsEntity()
            // Les boutons retires de la carte : les visites qui en parlent les remettent, le temps qu'elles durent.
            app.repository.settings.upsert(current.copy(offTrackAlertEnabled = false, basemapControlMode = "swipe"))
        }
        compose.setContent { OtakamTheme { AppRoot(autoCheckUpdates = false, map = BlankMap) } }
        compose.waitForIdle()
    }

    private fun waitFor(what: String, condition: () -> Boolean) = try {
        compose.waitUntil(10_000, condition)
    } catch (timeout: Throwable) {
        throw AssertionError("$what (scene ${tour.scene}, cible ${tour.target})", timeout)
    }

    private fun shown(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun waitForTarget(where: String) {
        waitFor("$where : pas de bulle") { shown("tour_bubble") }
        if (tour.target !in drawnByMap) waitFor("$where : element introuvable") {
            tour.target?.let { tour.boundsOf(it) }?.isEmpty == false
        }
    }

    private fun start(which: GuidedTour) {
        compose.runOnIdle { tour.listOpen = true }
        compose.onNodeWithTag("tour_row_${which.name}").performScrollTo().performClick()
        waitForTarget("$which 0")
    }

    private fun play(which: GuidedTour) {
        val before = stored()
        start(which)
        which.steps.forEachIndexed { index, step ->
            assertEquals(index, tour.stepIndex)
            waitForTarget("$which $index")
            if (step.result != null) {
                compose.onNodeWithTag("tour_next").performClick()
                waitForTarget("$which $index, resultat")
            }
            compose.onNodeWithTag("tour_next").performClick()
        }
        waitFor("fin") { shown("tour_all") }
        compose.onNodeWithTag("tour_close").performClick()
        waitFor("fermeture") { tour.running == null }
        assertEquals(setOf(which), GuidedTourPrefs.completed(app))
        waitFor("quelque chose est reste") { stored() == before }
    }

    @Test fun `la bibliotheque`() = play(GuidedTour.LIBRARY)

    @Test fun `consulter une trace`() = play(GuidedTour.TRACK)

    @Test fun `consulter un waypoint`() = play(GuidedTour.WAYPOINT)

    @Test fun `changer de carte`() = play(GuidedTour.BASEMAP)

    @Test fun `carte hybride`() = play(GuidedTour.HYBRID_MAP)

    @Test fun `telecharger une zone`() = play(GuidedTour.DOWNLOAD_AREA)

    @Test fun `telecharger le long d'une trace`() = play(GuidedTour.DOWNLOAD_ALONG_TRACK)

    @Test fun `suivre une trace`() = play(GuidedTour.FOLLOW_TRACK)

    @Test fun `quitter en pleine visite retire la trace d'exemple`() {
        val before = stored()
        start(GuidedTour.LIBRARY)
        assertTrue(stored().layers.any { it.name == DemoTrackGpx.NAME && it.localOnly })
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor("fermeture") { tour.running == null }
        waitFor("la trace est restee") { stored() == before }
        assertTrue(GuidedTourPrefs.completed(app).isEmpty())
    }
}
