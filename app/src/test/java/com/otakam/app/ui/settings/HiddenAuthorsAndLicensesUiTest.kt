package com.otakam.app.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.publication.HiddenAuthor
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Les auteurs masques, a reafficher depuis les reglages, et les licences des logiciels embarques. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class HiddenAuthorsAndLicensesUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test fun `each hidden author can be shown again`() {
        val shown = mutableListOf<HiddenAuthor>()
        val authors = listOf(HiddenAuthor("id-a", "alice"), HiddenAuthor("id-b", "bob"))
        compose.setContent { MaterialTheme { androidx.compose.foundation.layout.Column { HiddenAuthorsGroup(authors) { shown += it } } } }
        compose.onNodeWithText("alice").assertIsDisplayed()
        compose.onNodeWithTag("show_author_bob").performClick()
        assertEquals(listOf(authors[1]), shown)
    }

    @Test fun `the group is absent while nobody is hidden`() {
        compose.setContent { MaterialTheme { androidx.compose.foundation.layout.Column { HiddenAuthorsGroup(emptyList()) {} } } }
        assertTrue(compose.onAllNodesWithText("Auteurs masqués", ignoreCase = true).fetchSemanticsNodes().isEmpty())
    }

    @Test fun `about opens the licenses`() {
        compose.setContent { MaterialTheme { AboutDialog({}, {}, {}) } }
        compose.onNodeWithTag("about_licenses").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("licenses_text").assertIsDisplayed()
        compose.onNodeWithText("OPEN SOURCE SOFTWARE IN OTAKAM").assertIsDisplayed()
    }

    /** Les licences MIT, BSD et OFL demandent leur texte entier, avec le nom de leurs auteurs. */
    @Test fun `the license texts are complete`() {
        val text = licenseParagraphs(ApplicationProvider.getApplicationContext()).joinToString("\n\n")
        listOf("BRouter contributors", "Panayiotis Lipiridis", "MapLibre contributors", "SIL OPEN FONT LICENSE",
            "Permission is hereby granted", "Redistributions in binary form", "END OF TERMS AND CONDITIONS")
            .forEach { assertTrue(it, it in text) }
    }
}
