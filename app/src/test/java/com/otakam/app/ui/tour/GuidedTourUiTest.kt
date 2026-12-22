package com.otakam.app.ui.tour

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.location.LocationHub
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.MapSurface
import com.otakam.app.ui.nav.AppRoot
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.theme.OtakamTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * La visite guidee jouee dans l'application entiere, du menu du logo a la fenetre de fin.
 *
 * Seule la carte est remplacee (cf. MainScreenUiTest) : le bouton, la bande, ses etapes et leur glisser sont les
 * vrais, sous le voile. Le moteur d'itineraire pointe sur un port ferme : la visite ne doit rien lui demander.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w412dp-h869dp-xhdpi", application = TestOtakamApp::class)
class GuidedTourUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val tour get() = ViewModelProvider(compose.activity)[GuidedTourState::class.java]
    private val steps get() = tour.demoPlanner!!.targets.map { DemoPlace.of(it) }

    private object BlankMap : MapSurface {
        @Composable override fun Render(
            modifier: Modifier, controller: MapController, styleJson: String?, ambientCacheMb: Int, onReady: () -> Unit,
        ) = Unit
    }

    @Before fun open() {
        LocationHub.stopRequestedByUser()
        TrackWatch.setDashboard(false)
        runBlocking {
            app.repository.adminSettingsApplied = false
            app.repository.ensureSeed()
            val current = app.repository.settings.get() ?: SettingsEntity()
            app.repository.settings.upsert(current.copy(
                geocodingUrl = "http://127.0.0.1:1", routingUrl = "http://127.0.0.1:1", routePlannerEnabled = false,
            ))
        }
        compose.setContent { OtakamTheme { AppRoot(autoCheckUpdates = false, map = BlankMap) } }
        compose.waitForIdle()
    }

    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(10_000, condition)
    private fun shown(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun start() {
        compose.runOnIdle { tour.listOpen = true }
        compose.onNodeWithTag("tour_row_ROUTE_PLANNER").performScrollTo().performClick()
        waitForStep(0)
    }

    private fun waitForStep(index: Int) = waitFor { tour.stepIndex == index && shown("tour_bubble") }

    private fun next(expected: Int) {
        compose.onNodeWithTag("tour_next").performClick()
        waitForStep(expected)
    }

    @Test fun `les visites s'ouvrent depuis le logo des reglages, et la visite choisie commence`() {
        compose.onNodeWithContentDescription(app.getString(R.string.action_menu)).performClick()
        compose.onNodeWithContentDescription(app.getString(R.string.settings_title)).performClick()
        waitFor { shown("settings_logo") }
        compose.onNodeWithTag("settings_logo").performClick()
        compose.onNodeWithTag("menu_guided_tours").performClick()
        compose.onNodeWithTag("tour_start_dialog").assertIsDisplayed()
        compose.onNodeWithText(app.getString(R.string.onboarding_tours_title)).assertIsDisplayed()
        compose.onNodeWithTag("tour_row_ROUTE_PLANNER").performScrollTo().performClick()
        waitForStep(0)
        assertFalse("les reglages se referment", shown("settings_logo"))
    }

    @Test fun `la fenetre des reglages montre l'essentiel, puis toutes les visites`() {
        compose.runOnIdle { tour.startOpen = true }
        waitFor { shown("tour_start_dialog") }
        assertFalse("hors de l'essentiel", shown("tour_row_HYBRID_MAP"))
        compose.onNodeWithTag("tour_start_all").performScrollTo().performClick()
        waitFor { shown("tour_list") }
        assertFalse(shown("tour_start_dialog"))
        compose.onNodeWithTag("tour_row_HYBRID_MAP").performScrollTo().assertIsDisplayed()
    }

    @Test fun `Suivant mene la visite au bout, et le vrai planificateur n'a pas bouge`() {
        start()
        for (index in 1..5) next(index)
        assertEquals(RoutePlannerTourScript.RightOrder, steps)
        compose.onNodeWithTag("tour_next").performClick()
        waitFor { shown("tour_all") }
        assertEquals(setOf(GuidedTour.ROUTE_PLANNER), GuidedTourPrefs.completed(app))
        compose.onNodeWithTag("tour_close").performClick()
        waitFor { tour.running == null }
        waitFor { !shown("planner_add_step") }
        assertTrue(runBlocking { app.repository.settings.get() }!!.routePlannerEnabled.not())
    }

    @Test fun `les gestes de l'utilisateur menent la visite, a travers le voile`() {
        start()
        compose.onNodeWithTag("tour_hole").performClick()
        waitForStep(1)
        compose.onNodeWithTag("planner_discipline").performClick()
        // La discipline deja choisie compte aussi : la visite avance.
        compose.onNode(hasText(app.getString(R.string.profile_hybrid_bike)) and hasAnyAncestor(isPopup())).performClick()
        waitForStep(2)
        compose.onNodeWithTag("tour_hole").performTouchInput { click(Offset(centerX, height * 0.2f)) }
        compose.onNodeWithTag("tour_hole").performTouchInput { click(Offset(centerX, height * 0.8f)) }
        waitForStep(3)
        compose.onNodeWithTag("planner_add_step").performClick()
        waitForStep(4)
        assertEquals(RoutePlannerTourScript.WrongOrder, steps)
        waitFor { tour.demoPlanner!!.done != null }
        // La pastille 1, glissee sous la 2 : un vrai glisser, pris par la bande a travers le trou.
        val bounds = compose.runOnIdle { tour.boundsOf(TourTarget.PLANNER_STEPS)!! }
        val rowHeight = bounds.height / 4
        compose.onNodeWithTag("tour_overlay").performTouchInput {
            val badge = Offset(bounds.left + 12 * density, bounds.top + rowHeight * 1.5f)
            down(badge)
            advanceEventTime(700)
            repeat(10) { moveBy(Offset(0f, rowHeight * 1.2f / 10)); advanceEventTime(30) }
            up()
        }
        waitForStep(5)
        assertEquals(RoutePlannerTourScript.RightOrder, steps)
    }

    @Test fun `le voile arrete les touchers, et le retour du telephone quitte la visite`() {
        start()
        next(1)
        // Le champ de depart est hors du trou de cette etape : rien ne s'y ouvre.
        val outside = compose.runOnIdle { tour.boundsOf(TourTarget.PLANNER_STEPS)!!.center }
        compose.onNodeWithTag("tour_overlay").performTouchInput { click(outside) }
        compose.waitForIdle()
        assertNull(tour.demoPlanner!!.editingId)
        assertEquals(1, tour.stepIndex)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor { tour.running == null }
        assertTrue(GuidedTourPrefs.completed(app).isEmpty())
    }

    @Test fun `Retour revient a l'etape d'avant, a refaire`() {
        start()
        for (index in 1..4) next(index)
        compose.onNodeWithTag("tour_back").performClick()
        waitForStep(3)
        assertEquals(listOf(DemoPlace.ANNECY, DemoPlace.FAVERGES), steps)
    }
}
