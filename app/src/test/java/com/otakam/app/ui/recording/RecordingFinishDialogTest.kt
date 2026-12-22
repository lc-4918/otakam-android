package com.otakam.app.ui.recording

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.otakam.app.domain.model.RoutingProfile
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * La boite de fin d'enregistrement : la corbeille jette le parcours apres confirmation, "Continuer" la
 * referme sans rien jeter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class RecordingFinishDialogTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private var discarded = 0
    private var dismissed = 0
    private var savedName: String? = null

    /** La recherche des communes, qui repond quand le test le decide. */
    private val townsName = CompletableDeferred<String>()

    private fun show() = compose.setContent {
        RecordingFinishDialog(
            dark = false,
            folders = emptyList(),
            defaultProfile = RoutingProfile.of(null),
            smoothByDefault = false,
            provisionalName = "Trace_20261222",
            suggestName = { townsName.await() },
            onSave = { savedName = it.name },
            onDismiss = { dismissed++ },
            onDiscard = { discarded++ },
        )
    }

    @Test fun `la corbeille demande confirmation, et Annuler ne jette rien`() {
        show()
        compose.onNodeWithTag("recording_discard").performClick()
        compose.onNodeWithText("Supprimer cette trace ?").assertExists()
        compose.onNodeWithText("Annuler").performClick()
        compose.onNodeWithText("Supprimer cette trace ?").assertDoesNotExist()
        assertEquals(0, discarded)
        assertEquals(0, dismissed)
    }

    @Test fun `Supprimer dans la confirmation jette le parcours`() {
        show()
        compose.onNodeWithTag("recording_discard").performClick()
        compose.onNodeWithTag("recording_discard_confirm").performClick()
        assertEquals(1, discarded)
    }

    @Test fun `Continuer referme la boite sans rien jeter`() {
        show()
        compose.onNodeWithText("Continuer").performClick()
        assertEquals(1, dismissed)
        assertEquals(0, discarded)
    }

    @Test fun `on peut enregistrer sans attendre les communes`() {
        show()
        compose.onNodeWithText("Trace_20261222").assertExists()
        compose.onNodeWithText("Enregistrer").performClick()
        assertEquals("Trace_20261222", savedName)
    }

    @Test fun `le nom des communes remplace le nom provisoire`() {
        show()
        townsName.complete("Annecy_20261222")
        compose.waitForIdle()
        compose.onNodeWithText("Enregistrer").performClick()
        assertEquals("Annecy_20261222", savedName)
    }

    @Test fun `le nom des communes ne remplace pas ce qu'on a tape`() {
        show()
        compose.onNodeWithText("Trace_20261222").performTextReplacement("Col du matin")
        townsName.complete("Annecy_20261222")
        compose.waitForIdle()
        compose.onNodeWithText("Enregistrer").performClick()
        assertEquals("Col du matin", savedName)
    }

    @Test fun `un champ vide reprend le nom propose`() {
        show()
        compose.onNodeWithText("Trace_20261222").performTextReplacement("")
        compose.onNodeWithText("Enregistrer").performClick()
        assertEquals("Trace_20261222", savedName)
    }
}
