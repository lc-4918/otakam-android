package com.otakam.app.ui.settings

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.ui.routes.TestOtakamApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La notification d'une zone a mettre a jour ouvre les reglages sur l'onglet des itineraires, ou sont les zones. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class SettingsRequestedTabUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()

    private fun zonesSectionShown() = compose.onAllNodesWithText(
        app.getString(R.string.settings_section_offline_routing), substring = true, ignoreCase = true,
    ).fetchSemanticsNodes().isNotEmpty()

    @Test fun `l'onglet demande s'ouvre, une seule fois`() {
        runBlocking { app.repository.ensureSeed() }
        var shown = 0
        compose.setContent {
            MaterialTheme {
                SettingsScreen(onBack = {}, requestedTab = SETTINGS_TAB_ZONES, onRequestedTabShown = { shown++ })
            }
        }
        compose.waitUntil(5_000) { zonesSectionShown() }
        assertEquals(1, shown)
    }
}
