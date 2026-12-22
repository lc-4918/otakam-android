package com.otakam.app.ui.routes

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.unit.dp
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.ui.edit.JoinBridge
import com.otakam.app.ui.theme.OtakamTheme
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Les deux boutons d'une jonction : la ligne droite, et la discipline avec son menu (choix de Luc, 2026-12-22). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-w360dp-h740dp-xhdpi")
class JoinBridgeChoiceTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private var bridge by mutableStateOf(JoinBridge.STRAIGHT)
    private var profile by mutableStateOf(RoutingProfile.MOUNTAIN_BIKE)

    /** Dans la largeur que la feuille lui laisse sur un ecran de 360 dp, le bouton des trois points retire. */
    private fun show() {
        compose.setContent {
            OtakamTheme {
                Box(Modifier.padding(12.dp).width(288.dp)) {
                    JoinBridgeChoice(bridge, profile, straightDetail = "+ 111 m",
                        routedDetail = "+ 1,2 km".takeIf { bridge == JoinBridge.ROUTED },
                        onBridge = { bridge = it }, onProfile = { profile = it }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    private fun shown(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    @Test fun `un appui retient la discipline, le suivant ouvre le menu`() {
        show()
        compose.onNodeWithTag("edit_join_straight").assertIsSelected()
        compose.onNodeWithTag("edit_join_routed").performClick()
        assertEquals(JoinBridge.ROUTED, bridge)
        assertFalse("pas encore de menu", shown("Gravel"))

        compose.onNodeWithTag("edit_join_routed").performClick()
        assertTrue("le menu des disciplines", shown("Gravel"))
        compose.onNodeWithText("Randonnée").performClick()
        assertEquals(RoutingProfile.FOOT, profile)
        assertFalse("le menu se referme", shown("Gravel"))

        compose.onNodeWithTag("edit_join_straight").performClick()
        assertEquals(JoinBridge.STRAIGHT, bridge)
    }

    @Test fun `les deux boutons ont la meme hauteur, avec ou sans longueur`() {
        show()
        fun height(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().size.height
        assertEquals(height("edit_join_straight"), height("edit_join_routed"))
    }

    @Test fun `la discipline est dite par le lecteur d'ecran`() {
        show()
        compose.onNodeWithContentDescription("Discipline : VTT", useUnmergedTree = true).assertExists()
    }

    private fun assertEveryNameFits() {
        bridge = JoinBridge.ROUTED
        show()
        RoutingProfile.entries.forEach { candidate ->
            profile = candidate
            compose.waitForIdle()
            val results = mutableListOf<TextLayoutResult>()
            compose.onNodeWithTag("edit_join_routed", useUnmergedTree = true).fetchSemanticsNode().let { root ->
                fun visit(node: SemanticsNode) {
                    if (node.config.contains(SemanticsActions.GetTextLayoutResult))
                        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                    node.children.forEach(::visit)
                }
                visit(root)
            }
            assertTrue(results.isNotEmpty())
            results.forEach { assertFalse("nom coupe : ${it.layoutInput.text}", it.isLineEllipsized(it.lineCount - 1)) }
        }
    }

    @Test fun `chaque nom tient en francais`() = assertEveryNameFits()

    @Config(qualifiers = "de-w360dp-h740dp-xhdpi")
    @Test fun `chaque nom tient en allemand`() = assertEveryNameFits()

    @Config(qualifiers = "eu-w360dp-h740dp-xhdpi")
    @Test fun `chaque nom tient en basque`() = assertEveryNameFits()

    @Config(qualifiers = "es-w360dp-h740dp-xhdpi")
    @Test fun `chaque nom tient en espagnol`() = assertEveryNameFits()
}
