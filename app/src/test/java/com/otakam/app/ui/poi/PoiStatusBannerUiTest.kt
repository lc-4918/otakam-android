package com.otakam.app.ui.poi

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.ui.components.MapController
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Le bandeau qui dit pourquoi la couche des points d'interet ne montre rien, et sa croix.
 *
 * Le message du zoom ne part pas tout seul : sans la croix, il n'y avait pas d'autre moyen de le lever que
 * de zoomer. On l'eprouve donc pour de vrai, sur la JVM (cf. TESTS.md).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class PoiStatusBannerUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun showBanner(poiState: PoiState) {
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                PoiStatusBanner(poi = poiState, controller = MapController(), topControlsPx = 0)
            }
        }
    }

    @Test fun `la croix leve un constat`() {
        val poiState = PoiState().apply {
            online = false
            showLayer(true)
            show(emptyList(), pending = false, cache = true, missing = false)
        }
        showBanner(poiState)
        val message = context.getString(R.string.poi_from_cache)
        compose.onNodeWithText(message).assertIsDisplayed()

        compose.onNodeWithContentDescription(context.getString(R.string.action_close)).performClick()

        compose.onNodeWithText(message).assertDoesNotExist()
    }

    @Test fun `un autre message revient apres la croix`() {
        val poiState = PoiState().apply {
            online = false
            showLayer(true)
            show(emptyList(), pending = false, cache = true, missing = false)
        }
        showBanner(poiState)
        compose.onNodeWithContentDescription(context.getString(R.string.action_close)).performClick()

        // Le reseau manque a present : c'est une autre nouvelle, elle se montre.
        poiState.show(emptyList(), pending = false, cache = false, missing = true)

        compose.onNodeWithText(context.getString(R.string.poi_needs_network)).assertIsDisplayed()
    }

    /** Avec Internet, l'echec vient du service : reclamer une connexion enverrait chercher ailleurs. */
    @Test fun `un service muet se dit`() {
        showBanner(PoiState().apply {
            showLayer(true)
            show(emptyList(), pending = false, cache = false, missing = true)
        })
        compose.onNodeWithText(context.getString(R.string.poi_service_down)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.poi_needs_network)).assertDoesNotExist()
    }

    /** Une recherche qui dure se dit, et le message s'en va avec elle. Un echec partiel attend la fin. */
    @Test fun `une recherche longue s'annonce puis laisse la place au resultat`() {
        compose.mainClock.autoAdvance = false
        val poiState = PoiState().apply {
            showLayer(true)
            show(emptyList(), pending = true, cache = false, missing = true)
        }
        showBanner(poiState)
        val searching = context.getString(R.string.poi_searching)
        val serviceDown = context.getString(R.string.poi_service_down)
        compose.mainClock.advanceTimeBy(SearchingNoticeDelayMs - 500)
        compose.onNodeWithText(searching).assertDoesNotExist()
        compose.onNodeWithText(serviceDown).assertDoesNotExist()

        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText(searching).assertIsDisplayed()
        // Plus longtemps qu'un constat : il dure autant que la recherche.
        compose.mainClock.advanceTimeBy(10_000)
        compose.onNodeWithText(searching).assertIsDisplayed()

        // Horloge figee : l'ecriture passe par la file principale, videe avant d'avancer.
        compose.runOnUiThread { poiState.show(emptyList(), pending = false, cache = false, missing = true) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText(searching).assertDoesNotExist()
        compose.onNodeWithText(serviceDown).assertIsDisplayed()
    }
}
