package com.otakam.app.ui.planner

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.ui.tour.SnapshotChangesRule
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.routing.RouteOutcome
import com.otakam.app.routing.RouteResult
import com.otakam.app.ui.routes.MainViewModel.EditedTrackDestination
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Enregistrer la trace" : le choix propose d'office, ce qu'il fait perdre, et ce qui part a l'enregistrement. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class EditTrackDialogsUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val saved = ArrayList<EditedTrackDestination>()

    /** Une trace horodatee dont un troncon vient d'etre calcule : ses heures sont perdues. */
    private fun editedTrack(): EditedTrack {
        val line = List(11) { TrackPoint(5.70 + it * 0.001, 45.0, 500.0, timeMs = 1_000L * it) }
        val steps = listOf(RouteStep(listOf("A"), 5.70, 45.0), RouteStep(listOf("B"), 5.71, 45.0, alongM = 800.0))
        val state = RoutePlannerState()
        state.openTrack(TrackOpening.prepare(7, "Vercors", RoutingProfile.FOOT, line, steps, emptyList(), 10.0, emptyList(), 5.0) { "" }!!)
        state.relocateStep(state.steps[1].id, 5.71, 45.01, "ailleurs")
        runBlocking {
            computeEdit(state, 5.0, { null }) { places ->
                RouteOutcome.Done(RouteResult(1_000.0, 60.0, places.map { TrackPoint(it.second, it.first, 500.0) }))
            }
        }
        return state.edited!!
    }

    private fun show(original: LayerEntity?, saving: Boolean = false) = compose.setContent {
        MaterialTheme {
            SaveEditedTrackDialog(edited = editedTrack(), original = original, layers = listOfNotNull(original),
                folders = emptyList(), dark = false, saving = saving, onSave = { saved += it }, onDismiss = {})
        }
    }

    private fun layer(source: String, publicationId: String? = null) =
        LayerEntity(id = 7, name = "Vercors", folderId = null, geometryFile = "x", source = source, hasLine = true,
            publicationId = publicationId)

    private fun present(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test fun `a stored route is replaced by default, with a warning about its times`() {
        show(layer("import", publicationId = "p1"))
        compose.onNodeWithTag("save_edited_replace").assertIsSelected()
        compose.onNodeWithTag("save_edited_times").assertIsDisplayed()
        assertTrue(present("save_edited_published"))
        compose.onNodeWithTag("save_edited_confirm").performClick()
        assertEquals(listOf<EditedTrackDestination>(EditedTrackDestination.Replace("Vercors")), saved)
    }

    @Test fun `a recorded outing becomes a new track by default, under a free name`() {
        show(layer("record"))
        compose.onNodeWithTag("save_edited_replace").assertIsNotSelected()
        assertTrue("rien n'est perdu", !present("save_edited_times"))
        compose.onNodeWithTag("save_edited_confirm").performClick()
        compose.onNodeWithTag("save_edited_name").performTextReplacement("Autre")
        compose.onNodeWithTag("save_edited_confirm").performClick()
        compose.onNodeWithTag("save_edited_name").performTextReplacement(" ")
        compose.onNodeWithTag("save_edited_confirm").assertIsNotEnabled()
        compose.onNodeWithTag("save_edited_replace").performClick()
        compose.onNodeWithTag("save_edited_confirm").assertIsEnabled()
        assertEquals(listOf<EditedTrackDestination>(EditedTrackDestination.NewTrack("Vercors_2", null),
            EditedTrackDestination.NewTrack("Autre", null)), saved)
    }

    @Test fun `a track deleted meanwhile can only be saved as a new one`() {
        show(original = null)
        compose.onNodeWithText(context.getString(R.string.steps_edit_save_gone)).assertIsDisplayed()
        assertTrue(!present("save_edited_replace"))
        compose.onNodeWithTag("save_edited_confirm").performClick()
        assertEquals(listOf<EditedTrackDestination>(EditedTrackDestination.NewTrack("Vercors", null)), saved)
    }

    @Test fun `nothing can be saved twice`() {
        show(layer("import"), saving = true)
        compose.onNodeWithTag("save_edited_confirm").assertIsNotEnabled()
    }
}
