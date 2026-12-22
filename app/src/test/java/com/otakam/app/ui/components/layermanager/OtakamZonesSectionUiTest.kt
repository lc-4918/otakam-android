package com.otakam.app.ui.components.layermanager

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.otakam.app.R
import com.otakam.app.map.offline.TileMath
import com.otakam.app.ui.routes.TestOtakamApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Les zones hors ligne du fond Otakam : ce qu'elles occupent, lisibles ou verrouillees, et leur effacement. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w360dp-h640dp", application = TestOtakamApp::class)
class OtakamZonesSectionUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val deleted = mutableListOf<String>()
    private val readable = OtakamZoneItem("a", "Chartreuse", 40L shl 20, readable = true, validUntilMs = 1_800_000_000_000)
    private val locked = OtakamZoneItem("b", "Vercors", 60L shl 20, readable = false, validUntilMs = 1_700_000_000_000)

    private fun show() = compose.setContent {
        MaterialTheme { OtakamZonesSection(listOf(readable, locked), onDelete = { deleted += it }) }
    }

    @Test fun `the section shows the space used and the locked zones`() {
        show()
        val activity = compose.activity
        compose.onNodeWithText(activity.getString(R.string.otakam_zones_title, TileMath.formatSize(100L shl 20)))
            .assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.otakam_zone_locked, TileMath.formatSize(60L shl 20)))
            .assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.otakam_zone_readable_until, TileMath.formatSize(40L shl 20), ""),
            substring = true).assertIsDisplayed()
    }

    @Test fun `a zone is deleted only after confirmation`() {
        show()
        compose.onNodeWithTag(OtakamZoneTags.delete("b")).performClick()
        assertTrue(deleted.isEmpty())
        compose.onNodeWithTag(OtakamZoneTags.ConfirmDelete).performClick()
        assertEquals(listOf("b"), deleted)
    }
}
