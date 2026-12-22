package com.otakam.app.ui.premium

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.ui.routes.TestOtakamApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.RobolectricTestRunner

/**
 * La presentation des fonctions premium dans la popup d'offre : un accordeon, la fonction demandee en tete et
 * deja depliee ; ouverte par "Decouvrir Otakam Premium", tout replie et sans phrase d'accroche (Luc,
 * 2026-12-21, maquette docs/test-premium.html).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class PremiumShowcaseUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()

    private fun show(): PremiumGate {
        val gate = PremiumGate { app.premiumStatus.value }
        compose.setContent { MaterialTheme { PremiumOfferHost(gate, onProfile = {}) } }
        return gate
    }

    private fun exists(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun shown(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun `the asked feature comes first and open, with the trial tags`() {
        val gate = show()
        compose.runOnIdle { gate.require(PremiumFeature.POI) {} }
        compose.waitForIdle()
        compose.onNodeWithTag("premium_showcase_detail_POI").assertIsDisplayed()
        assertFalse(exists("premium_showcase_detail_SYNC"))
        // Les fonctions de l'essai sont marquees, les autres restent montrees.
        assertTrue(shown(app.getString(R.string.premium_showcase_in_trial)))
        compose.onNodeWithTag("premium_showcase_PUBLISH").performScrollTo().assertIsDisplayed()
        // La publication des traces est ouverte depuis le 2026-12-22 : plus rien n'est marque "Bientot".
        assertFalse(shown(app.getString(R.string.premium_showcase_soon)))
        assertTrue(shown(app.getString(R.string.premium_offer_trial_lead, app.getString(R.string.settings_sw_poi))))
    }

    @Test fun `the order puts the asked feature first`() {
        assertEquals(PremiumShowcaseItem.SYNC, PremiumShowcaseItem.ordered(PremiumFeature.SYNC).first())
        assertEquals(PremiumShowcaseItem.entries.toList(), PremiumShowcaseItem.ordered(null))
        assertEquals(4, PremiumShowcaseItem.ordered(PremiumFeature.POI).size)
        // La retouche des traces est gratuite depuis le 2026-12-22.
        assertTrue(PremiumShowcaseItem.entries.none { it.name == "TRACK_EDIT" })
        // L'itineraire hors ligne est gratuit depuis le 2026-12-21 : la presentation ne le montre plus.
        assertTrue(PremiumShowcaseItem.entries.none { it.name == "OFFLINE_ROUTING" })
    }

    @Test fun `publishing is asked like the other features, and comes first`() {
        assertEquals(PremiumShowcaseItem.PUBLISH, PremiumShowcaseItem.ordered(PremiumFeature.PUBLISH).first())
        val gate = show()
        compose.runOnIdle { gate.require(PremiumFeature.PUBLISH) {} }
        compose.waitForIdle()
        compose.onNodeWithTag("premium_showcase_detail_PUBLISH").assertIsDisplayed()
    }

    @Test fun `one feature open at a time`() {
        val gate = show()
        compose.runOnIdle { gate.require(PremiumFeature.SYNC) {} }
        compose.waitForIdle()
        compose.onNodeWithTag("premium_showcase_detail_SYNC").assertIsDisplayed()
        compose.onNodeWithTag("premium_showcase_OFFLINE_MAPS").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(exists("premium_showcase_detail_OFFLINE_MAPS"))
        assertFalse(exists("premium_showcase_detail_SYNC"))
        // Le texte se lit en clair : les balises de gras ne s'affichent pas, la limite gratuite est ecrite.
        assertTrue(shown("4 Go de cartes hors ligne"))
        assertFalse(shown("<b>"))
    }

    @Test fun `browsing opens everything closed, without the lead`() {
        val gate = show()
        compose.runOnIdle { gate.browse() }
        compose.waitForIdle()
        compose.onNodeWithTag("premium_offer").assertIsDisplayed()
        assertFalse(exists("premium_offer_feature"))
        PremiumShowcaseItem.entries.forEach { assertFalse(it.name, exists("premium_showcase_detail_${it.name}")) }
        // Sans fonction demandee, pas d'offre d'essai.
        assertFalse(exists("premium_offer_trial"))
        assertFalse(shown(app.getString(R.string.premium_showcase_in_trial)))
        compose.onNodeWithTag("premium_offer_account").performClick()
        compose.waitForIdle()
        assertFalse(gate.browsing)
    }
}
