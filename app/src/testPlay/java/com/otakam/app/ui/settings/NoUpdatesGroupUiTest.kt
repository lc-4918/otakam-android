package com.otakam.app.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.tour.SnapshotChangesRule
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Le Play Store met l'application a jour : les reglages n'en disent rien (choix de Luc, 2026-12-23). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class NoUpdatesGroupUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()

    private fun openGeneralTab() {
        runBlocking {
            app.repository.ensureSeed()
            app.repository.settings.upsert((app.repository.settings.get() ?: SettingsEntity()).copy(updateCheckMode = "auto"))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("settings_logo", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText(app.getString(R.string.settings_tab_general))[0].performClick()
        compose.waitForIdle()
    }

    @Test fun `aucun groupe des mises a jour dans les reglages`() {
        openGeneralTab()
        // Le bas de l'onglet est bien la : l'absence du groupe ne vient pas d'un ecran vide.
        compose.onNodeWithText(app.getString(R.string.action_reset_all_settings)).performScrollTo()
        compose.onAllNodesWithText("Mises à jour", substring = true).assertCountEquals(0)
    }
}
