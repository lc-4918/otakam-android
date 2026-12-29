package com.otakam.app.ui.routes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.location.rememberLocationControls
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La banniere d'eloignement ne couvre pas les chiffres du tableau de bord, si haut qu'il monte. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de")
class AlertBannerPlacementTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test fun `without a dashboard the banner stays under the top buttons`() {
        assertEquals(400, alertBannerTopPx(400, bannerHeightPx = 100, dashboardTopPx = null, minTopPx = 50))
    }

    @Test fun `a low dashboard does not move the banner`() {
        assertEquals(400, alertBannerTopPx(400, bannerHeightPx = 100, dashboardTopPx = 500, minTopPx = 50))
    }

    @Test fun `a high dashboard pushes the banner above it`() {
        assertEquals(320, alertBannerTopPx(400, bannerHeightPx = 100, dashboardTopPx = 420, minTopPx = 50))
    }

    @Test fun `the banner never goes under the status bar`() {
        assertEquals(50, alertBannerTopPx(400, bannerHeightPx = 100, dashboardTopPx = 120, minTopPx = 50))
    }

    @Test fun `on screen the banner follows the dashboard up and comes back down`() {
        var dashboardTop by mutableStateOf<Int?>(null)
        val controller = MapController()
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                MapNoticeLayer(
                    location = rememberLocationControls(controller),
                    followed = TrackWatch.Followed(1L, "Tour du lac d'Annecy", 0, 1, emptyList()),
                    alerting = true, awayM = 388.0, alertDistanceM = 50, stopNotice = null, imperial = false,
                    topControlsPx = 250, dashboardTopPx = { dashboardTop },
                )
            }
        }
        fun bannerBounds() = compose.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot
        val initialBounds = bannerBounds()
        assertTrue("sous les boutons du haut", initialBounds.top >= 250f)

        compose.runOnIdle { dashboardTop = 260 }
        compose.waitForIdle()
        assertTrue("au-dessus du tableau de bord", bannerBounds().bottom <= 260f)
        assertEquals("sans etre ecrasee", initialBounds.height, bannerBounds().height, 0.5f)

        compose.runOnIdle { dashboardTop = null }
        compose.waitForIdle()
        assertEquals(initialBounds.top, bannerBounds().top, 0.5f)
    }
}
