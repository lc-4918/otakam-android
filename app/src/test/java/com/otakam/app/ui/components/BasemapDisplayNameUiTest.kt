package com.otakam.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.otakam.app.map.CommunityBasemap
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La carte des traces publiees s'affiche "Otakam traces", traduit, sous l'ancien nom "Communaute" garde en base. */
@RunWith(RobolectricTestRunner::class)
class BasemapDisplayNameUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun show(providerId: String, storedName: String) =
        compose.setContent { Text(basemapDisplayName(providerId, storedName)) }

    @Test @Config(qualifiers = "es") fun `the community map follows the language`() {
        show(CommunityBasemap.PROVIDER_ID, CommunityBasemap.NAME)
        compose.onNodeWithText("Otakam trazas").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "es") fun `a name chosen by the user is kept`() {
        show(CommunityBasemap.PROVIDER_ID, "Mis amigos")
        compose.onNodeWithText("Mis amigos").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "es") fun `another map with the same name is kept`() {
        show("custom", CommunityBasemap.NAME)
        compose.onNodeWithText(CommunityBasemap.NAME).assertIsDisplayed()
    }

    @Test @Config(qualifiers = "es") fun `the shipped community composite follows the language`() {
        show(com.otakam.app.map.compositeBasemapId(4), com.otakam.app.data.seed.Composites.COMMUNITY_NAME)
        compose.onNodeWithText("Otakam + Otakam trazas").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "es") fun `a composite named by the user is kept`() {
        show(com.otakam.app.map.compositeBasemapId(4), "Mi mapa")
        compose.onNodeWithText("Mi mapa").assertIsDisplayed()
    }
}
