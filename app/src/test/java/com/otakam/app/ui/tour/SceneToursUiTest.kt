package com.otakam.app.ui.tour

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.domain.geo.RecordingPhase
import com.otakam.app.location.LocationHub
import com.otakam.app.location.TrackRecorder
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
        if (tour.target != null && tour.target !in drawnByMap) waitFor("$where : element introuvable") {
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

    @Test fun `enregistrer un parcours, sans en demarrer un`() {
        play(GuidedTour.RECORDING)
        assertEquals(RecordingPhase.IDLE, TrackRecorder.recording.value.phase)
    }

    @Test fun `personnaliser l'application`() = play(GuidedTour.PERSONALIZE)

    @Test fun `les parametres changes pendant la visite sont gardes`() {
        val before = stored().settings
        start(GuidedTour.PERSONALIZE)
        while (tour.target != TourTarget.SETTINGS_SCREEN_ON) {
            compose.onNodeWithTag("tour_next").performClick()
            waitForTarget("etape ${tour.stepIndex}")
        }
        touchTarget(TourTarget.SETTINGS_SCREEN_ON)
        waitFor("ecran allume") { stored().settings.keepScreenOn != before.keepScreenOn }
        compose.onNodeWithTag("tour_next").performClick()
        waitForTarget("barre de statut")
        touchTarget(TourTarget.SETTINGS_STATUS_BAR)
        waitFor("barre de statut") { stored().settings.statusBarTransparent != before.statusBarTransparent }
        compose.onNodeWithTag("tour_quit").performClick()
        waitFor("fermeture") { tour.running == null }
        assertEquals("rien d'autre n'a change, boutons montres compris",
            before.copy(keepScreenOn = !before.keepScreenOn, statusBarTransparent = !before.statusBarTransparent), stored().settings)
    }

    @Test fun `apres les boutons, on peut revenir a la carte sans rien regler`() {
        val before = stored()
        start(GuidedTour.PERSONALIZE)
        while (tour.step?.offersExit != true) {
            compose.onNodeWithTag("tour_next").performClick()
            waitForTarget("etape ${tour.stepIndex}")
        }
        compose.onNodeWithTag("tour_exit").performClick()
        waitFor("fermeture") { tour.running == null }
        assertEquals("vue, puisque c'est un choix qu'elle propose", setOf(GuidedTour.PERSONALIZE), GuidedTourPrefs.completed(app))
        assertEquals(before, stored())
    }

    @Test fun `l'acces au menu se choisit dans la visite`() {
        val label = app.getString(R.string.side_menu_swipe)
        start(GuidedTour.PERSONALIZE)
        while (tour.target != TourTarget.SETTINGS_ACCESS) {
            compose.onNodeWithTag("tour_next").performClick()
            waitForTarget("etape ${tour.stepIndex}")
        }
        val rows = compose.runOnIdle { tour.boundsOf(TourTarget.SETTINGS_ACCESS)!! }
        compose.onNodeWithTag("tour_overlay").performTouchInput { click(Offset(rows.center.x, rows.top + rows.height / 4)) }
        // Le menu deroulant est une fenetre au-dessus de la visite : son choix est le dernier affiche.
        waitFor("menu ouvert") { compose.onAllNodesWithText(label).fetchSemanticsNodes().size > 1 }
        compose.onAllNodesWithText(label).onLast().performClick()
        waitFor("acces au menu") { stored().settings.sideMenuMode == "swipe" }
        assertEquals("la visite est toujours la", TourTarget.SETTINGS_ACCESS, tour.target)
    }

    /** Un vrai toucher au milieu de l'element montre : il doit passer par le trou du voile. */
    private fun touchTarget(target: TourTarget) {
        val center = compose.runOnIdle { tour.boundsOf(target)!!.center }
        compose.onNodeWithTag("tour_overlay").performTouchInput { click(center) }
    }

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
