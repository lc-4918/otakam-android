package com.otakam.app.ui.settings

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.otakam.app.R
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.ui.routes.TestOtakamApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La fenetre « Creer une carte hybride » : titre, opacite en bulle, croix a la place d'Annuler. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w360dp-h640dp", application = TestOtakamApp::class)
class CompositeEditorDialogUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val saved = mutableListOf<CompositeEntity>()
    private var dismissed = 0
    private val providers = listOf(
        ProviderEntity("osm", "OSM", "Monde", "XYZ", "https://osm", sortOrder = 1),
        ProviderEntity("sat", "Satellite", "Monde", "XYZ", "https://sat", sortOrder = 2),
    )

    private fun dialog(existing: CompositeEntity? = null) {
        compose.setContent {
            MaterialTheme {
                CompositeEditorDialog(existing, providers, onSave = { saved += it }, onDismiss = { dismissed++ })
            }
        }
        compose.waitForIdle()
    }

    private fun string(id: Int) = compose.activity.getString(id)

    private fun exists(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test fun `la fenetre s'intitule creer une carte hybride`() {
        dialog()
        compose.onNodeWithTag(SettingsPopupTags.Title).assertTextEquals("Créer une carte hybride")
    }

    @Test fun `l'opacite s'ouvre en bulle d'un appui sur sa valeur`() {
        dialog()
        assertFalse(exists("${CompositeEditorTags.Opacity}_bubble"))
        compose.onNodeWithTag("${CompositeEditorTags.Opacity}_value").assertTextEquals("50 %")
        compose.onNodeWithTag("${CompositeEditorTags.Opacity}_value").performClick()
        compose.waitForIdle()
        assertTrue(exists("${CompositeEditorTags.Opacity}_bubble"))
    }

    @Test fun `la croix ferme sans enregistrer, et il n'y a plus d'Annuler`() {
        dialog()
        assertTrue(compose.onAllNodesWithText(string(R.string.action_cancel)).fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag(SettingsPopupTags.Close).performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
        assertTrue(saved.isEmpty())
    }

    @Test fun `enregistrer attend un nom, puis garde les deux couches et l'opacite`() {
        dialog()
        compose.onNodeWithTag(CompositeEditorTags.Save).assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(CompositeEditorTags.Dialog)))
            .performTextInput("Mon hybride")
        compose.waitForIdle()
        compose.onNodeWithTag(CompositeEditorTags.Save).assertIsEnabled()
        compose.onNodeWithTag(CompositeEditorTags.Save).performClick()
        compose.waitForIdle()
        val composite = saved.single()
        assertEquals("Mon hybride", composite.name)
        assertEquals("osm", composite.foregroundProviderId)
        assertEquals("osm", composite.backgroundProviderId)
        assertEquals(0.5f, composite.foregroundOpacity)
    }
}
