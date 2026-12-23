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

/** Les mises a jour se choisissent dans un select : Auto ou Manuel, et non plus deux puces. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class UpdatesGroupUiTest {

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

    @Test fun `les mises a jour se choisissent dans un select`() {
        openGeneralTab()
        val manual = app.getString(R.string.update_mode_manual)
        // Deux noeuds portent "Mises a jour" : le titre du groupe, puis la ligne a select.
        val row = compose.onAllNodesWithText(app.getString(R.string.settings_label_updates), substring = true)[1]
        row.performScrollTo()
        compose.onAllNodesWithText(manual).assertCountEquals(0)
        row.performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText(manual).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(manual).performClick()
        compose.waitUntil(5_000) { runBlocking { app.repository.settings.get()?.updateCheckMode } == "manual" }
    }
}
