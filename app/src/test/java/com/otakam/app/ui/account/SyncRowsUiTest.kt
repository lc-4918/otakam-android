package com.otakam.app.ui.account

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.sync.SyncStore
import com.otakam.app.ui.premium.LocalPremiumGate
import com.otakam.app.ui.premium.PremiumFeature
import com.otakam.app.ui.premium.PremiumGate
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.settings.SettingsCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * La synchronisation des parcours est premium, sans essai (Luc, 2026-12-21) : refusee par le serveur, sa
 * ligne du profil presente l'offre au lieu de ne rien faire.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class SyncRowsUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()

    @Test fun `a refused sync offers premium on touch`() {
        // Le dernier passage a recu le refus du serveur (402) : avant la premiere lecture de l'etat.
        SyncStore(app).saveEntitlement(false, null)
        val gate = PremiumGate { app.premiumStatus.value }
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalPremiumGate provides gate) {
                    SettingsCard { SyncRows(app.syncCoordinator) }
                }
            }
        }
        compose.onNodeWithText(app.getString(R.string.sync_inactive)).assertExists()
        compose.onNodeWithText(app.getString(R.string.profile_sync)).performClick()
        compose.waitForIdle()
        assertEquals(PremiumFeature.SYNC, gate.offered)
    }

    @Test fun `a running sync spins at the end of its row`() {
        var running by mutableStateOf(false)
        var requests = 0
        compose.setContent {
            MaterialTheme { SettingsCard { SyncNowRow(running) { requests++ } } }
        }
        compose.onNodeWithTag("sync_spinner").assertDoesNotExist()
        compose.onNodeWithText(app.getString(R.string.sync_now)).performClick()
        compose.runOnIdle { assertEquals(1, requests) }

        // Un passage tres court : le spinner reste le temps minimum (l'attente ne passe pas avec waitForIdle).
        compose.runOnIdle { running = true }
        compose.onNodeWithTag("sync_spinner").assertExists()
        compose.runOnIdle { running = false }
        compose.waitForIdle()
        val label = compose.onNodeWithText(app.getString(R.string.sync_running)).getUnclippedBoundsInRoot()
        val spinner = compose.onNodeWithTag("sync_spinner").getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        assertTrue("le spinner suit le libelle", spinner.left >= label.right)
        assertTrue("le spinner est au bord droit", root.right - spinner.right < 40.dp)
        // Un passage a la fois : la ligne ne repond plus tant qu'il tourne.
        compose.onNodeWithText(app.getString(R.string.sync_running)).performClick()
        assertEquals(1, requests)

        compose.mainClock.advanceTimeBy(SYNC_SPINNER_MIN_MS)
        compose.waitForIdle()
        compose.onNodeWithTag("sync_spinner").assertDoesNotExist()
        compose.onNodeWithText(app.getString(R.string.sync_now)).assertExists()
    }

    @Test fun `sync has no trial`() {
        assertFalse(PremiumFeature.SYNC.trial)
    }
}
