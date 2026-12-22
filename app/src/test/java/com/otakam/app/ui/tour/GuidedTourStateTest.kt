package com.otakam.app.ui.tour

import androidx.test.core.app.ApplicationProvider
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.ui.routes.TestOtakamApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = TestOtakamApp::class)
class GuidedTourStateTest {
    private val tour = GuidedTourState()

    @Test fun `l'essentiel vient en tete de la liste, dans l'ordre choisi`() {
        assertEquals(TourGroup.ESSENTIAL, TourGroup.entries.first())
        assertEquals(
            listOf(GuidedTour.PERSONALIZE, GuidedTour.BASEMAP, GuidedTour.LIBRARY, GuidedTour.ROUTE_PLANNER, GuidedTour.RECORDING,
                GuidedTour.FOLLOW_TRACK),
            GuidedTour.entries.filter { it.group == TourGroup.ESSENTIAL },
        )
        assertEquals("groupes d'un seul tenant", GuidedTour.listed, GuidedTour.listed.sortedBy { it.group })
        assertEquals("la mini-visite de l'accueil n'est pas dans la liste", 11, GuidedTour.listed.size)
    }

    @Test fun `un geste qui montre un resultat le laisse lire, puis Suivant continue`() {
        tour.start(GuidedTour.BASEMAP)
        tour.prepare(GuidedTour.BASEMAP, SceneTourScript(GuidedTour.BASEMAP.steps))
        assertEquals(TourScene.MAP, tour.scene)
        tour.perform()
        assertEquals("sans resultat, le geste mene a l'etape suivante", 1, tour.stepIndex)
        tour.perform()
        assertEquals(TourTarget.LAYERS_ADD, tour.target)
        tour.perform()
        assertEquals(2, tour.stepIndex)
        assertEquals(TourScene.LAYERS_ONLINE, tour.scene)
        assertEquals(TourTarget.LAYERS_TABS, tour.target)
        tour.perform()
        assertTrue(tour.ended)
        tour.quit()
        assertNull(tour.scene)
    }

    @Test fun `Retour efface le resultat de l'etape d'avant`() {
        tour.start(GuidedTour.LIBRARY)
        tour.prepare(GuidedTour.LIBRARY, SceneTourScript(GuidedTour.LIBRARY.steps))
        repeat(3) { tour.perform() }
        assertEquals(2, tour.stepIndex)
        tour.previous()
        assertEquals(TourScene.LIBRARY, tour.scene)
        assertEquals(TourTarget.LIBRARY_SEARCH, tour.target)
    }

    @Test fun `seule l'entree montree du menu fait avancer`() {
        tour.start(GuidedTour.DOWNLOAD_ALONG_TRACK)
        tour.prepare(GuidedTour.DOWNLOAD_ALONG_TRACK, SceneTourScript(GuidedTour.DOWNLOAD_ALONG_TRACK.steps))
        tour.menuEntryTouched(null)
        assertEquals(0, tour.stepIndex)
        tour.menuEntryTouched(TourTarget.TRACK_MENU_DOWNLOAD)
        assertEquals(1, tour.stepIndex)
    }

    @Test fun `la derniere etape passee, la visite est finie, puis quitter efface tout`() {
        tour.listOpen = true
        tour.start(GuidedTour.ROUTE_PLANNER)
        assertFalse(tour.listOpen)
        assertNull("le vrai planificateur tant que la carte n'est pas degagee", tour.demoPlanner)
        tour.prepare(GuidedTour.ROUTE_PLANNER, RoutePlannerTourScript(RoutingProfile.entries.first(), DemoRoute(emptyList())))
        assertNotNull(tour.demoPlanner)
        repeat(5) { tour.next() }
        assertFalse(tour.ended)
        tour.perform()
        assertTrue(tour.ended)
        tour.quit()
        assertNull(tour.running)
        assertNull(tour.demoPlanner)
        assertEquals(0, tour.stepIndex)
    }

    @Test fun `la visite suivante est la premiere non faite, en reprenant du debut`() {
        val tours = listOf(GuidedTour.ROUTE_PLANNER, GuidedTour.LIBRARY, GuidedTour.BASEMAP)
        assertEquals(GuidedTour.LIBRARY, nextTour(GuidedTour.ROUTE_PLANNER, emptySet(), tours))
        assertEquals(GuidedTour.BASEMAP, nextTour(GuidedTour.ROUTE_PLANNER, setOf(GuidedTour.LIBRARY), tours))
        assertEquals(GuidedTour.ROUTE_PLANNER, nextTour(GuidedTour.BASEMAP, setOf(GuidedTour.LIBRARY), tours))
        assertNull(nextTour(GuidedTour.ROUTE_PLANNER, tours.toSet(), tours))
    }

    @Test fun `les visites faites se retiennent`() {
        val context = ApplicationProvider.getApplicationContext<TestOtakamApp>()
        assertTrue(GuidedTourPrefs.completed(context).isEmpty())
        GuidedTourPrefs.markCompleted(context, GuidedTour.ROUTE_PLANNER)
        assertEquals(setOf(GuidedTour.ROUTE_PLANNER), GuidedTourPrefs.completed(context))
    }
}
