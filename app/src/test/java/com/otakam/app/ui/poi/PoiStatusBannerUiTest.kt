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
import com.otakam.app.domain.model.PoiCategory
import com.otakam.app.poi.Poi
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

    private val restaurant = Poi(
        uuid = "osm:node/1", label = "Restaurant", lat = 41.65, lon = -0.88,
        category = PoiCategory.RESTAURANTS, city = null, imageUrl = null, webUrl = null, bikeTheme = false,
    )

    /** Une cellule en echec parmi d'autres ne merite pas un bandeau : le service n'est pas muet. */
    @Test fun `un echec partiel se tait quand une autre cellule a repondu`() {
        val poiState = PoiState().apply {
            showLayer(true)
            show(listOf(restaurant), pending = false, cache = true, missing = true, answered = true)
        }
        showBanner(poiState)
        compose.onNodeWithContentDescription(context.getString(R.string.action_close)).assertDoesNotExist()

        // Sans Internet, le constat reste du : c'est au telephone de retrouver du reseau.
        poiState.online = false
        compose.onNodeWithText(context.getString(R.string.poi_needs_network)).assertIsDisplayed()
    }

    /** Le rond du bouton montre deja la recherche : aucun bandeau ne couvre la carte, si longue soit-elle. */
    @Test fun `une recherche en cours ne montre aucun bandeau`() {
        compose.mainClock.autoAdvance = false
        val poiState = PoiState().apply {
            showLayer(true)
            show(emptyList(), pending = true, cache = false, missing = true)
        }
        showBanner(poiState)
        compose.mainClock.advanceTimeBy(30_000)
        compose.onNodeWithContentDescription(context.getString(R.string.action_close)).assertDoesNotExist()
    }
}
