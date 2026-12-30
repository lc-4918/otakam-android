package com.otakam.app.ui.routes

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.otakam.app.data.publication.CommunityTrack
import com.otakam.app.data.publication.CommunityTrackService
import com.otakam.app.data.publication.HiddenAuthor
import com.otakam.app.data.publication.PublicationApi
import com.otakam.app.data.publication.PublicationDiscipline
import com.otakam.app.data.sync.BinaryResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/** La fiche d'une trace du calque Communaute : ce qu'elle montre, l'ajout a la bibliotheque, le signalement. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class CommunityTrackDialogUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val track = CommunityTrack("a1", "Boucle de la Bastille", PublicationDiscipline.MOUNTAIN_BIKE, "france", 12400, "alice", "id-a")
    private val detail = """{"publication":{"id":"a1","name":"Boucle de la Bastille","description":"Belle vue sur Grenoble",
        "author":"alice","lengthMeters":12400,"ascentMeters":640,"descentMeters":640,"pageUrl":"https://otakam.com/traces/a1"},
        "geometry":{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},
        "geometry":{"type":"LineString","coordinates":[[5.72,45.19],[5.73,45.20]]}}]}}"""
    private val reports = mutableListOf<String>()
    private var offline = false

    private val service = CommunityTrackService(PublicationApi("https://otakam.test", "1.0.0") { method, _, _, body ->
        if (offline) throw IOException("hors ligne")
        if (method == "POST") {
            reports += body!!.toString(Charsets.UTF_8)
            BinaryResponse(204, emptyMap(), ByteArray(0))
        } else BinaryResponse(200, emptyMap(), detail.toByteArray())
    }, io = Dispatchers.Unconfined) { "session" }

    private var added: Pair<String, String?>? = null
    private var dismissed = false
    private var hiddenAuthor: HiddenAuthor? = null

    private fun show(signedIn: Boolean) {
        compose.setContent {
            MaterialTheme {
                CommunityTrackDialog(track, imperial = false, onDismiss = { dismissed = true },
                    onAdd = { geoJson, profile -> added = geoJson to profile },
                    onHideAuthor = { hiddenAuthor = it }, service = service, signedIn = signedIn)
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("community_description").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("community_problem").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun exists(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test fun `la fiche montre l auteur, la discipline, la longueur et les denivelees, puis ajoute une copie`() {
        show(signedIn = false)
        compose.onNodeWithTag("community_author").assertTextContains("alice", substring = true)
        compose.onNodeWithTag("community_facts").assertTextContains("VTT", substring = true)
        compose.onNodeWithTag("community_facts").assertTextContains("12", substring = true)
        compose.onNodeWithTag("community_facts").assertTextContains("D+ 640", substring = true)
        compose.onNodeWithTag("community_description").assertTextContains("Belle vue sur Grenoble")
        assertTrue(exists("community_open_page"))
        // Hors connexion au compte, pas de signalement.
        assertTrue(!exists("community_report"))
        compose.onNodeWithTag("community_add").assertIsEnabled().performClick()
        compose.waitForIdle()
        val (geoJson, profile) = added!!
        assertEquals("mtb", profile)
        val properties = Json.parseToJsonElement(geoJson).jsonObject.getValue("features").jsonArray[0]
            .jsonObject.getValue("properties").jsonObject
        assertTrue(properties.getValue("description").jsonPrimitive.content.contains("alice"))
        assertTrue(properties.getValue("description").jsonPrimitive.content.contains("CC BY-SA 4.0"))
    }

    @Test fun `sans reseau la fiche le dit et n ajoute rien`() {
        offline = true
        show(signedIn = true)
        compose.onNodeWithTag("community_problem").assertTextContains("Sans réseau", substring = true)
        compose.onNodeWithTag("community_add").assertIsNotEnabled()
    }

    @Test fun `an author can be hidden without an account, after a confirmation`() {
        show(signedIn = false)
        compose.onNodeWithTag("community_hide_author").performClick()
        compose.waitForIdle()
        assertEquals(null, hiddenAuthor)
        compose.onNodeWithTag("community_hide_author_confirm").performClick()
        compose.waitForIdle()
        assertEquals(HiddenAuthor("id-a", "alice"), hiddenAuthor)
    }

    /** Le serveur ne connait que quatre motifs : l'auteur vise est nomme dans le commentaire. */
    @Test fun `an author can be reported`() {
        show(signedIn = true)
        compose.onNodeWithTag("community_report").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("community_reason_AUTHOR").performClick()
        compose.onNodeWithTag("community_report_comment").performTextInput("Pseudonyme injurieux")
        compose.onNodeWithTag("community_report_send").performClick()
        compose.waitUntil(5_000) { exists("community_report_sent") }
        val sent = Json.parseToJsonElement(reports.single()).jsonObject
        assertEquals("OTHER", sent.getValue("reason").jsonPrimitive.content)
        assertEquals("[Auteur : alice] Pseudonyme injurieux", sent.getValue("comment").jsonPrimitive.content)
    }

    @Test fun `un compte connecte signale la trace avec un motif`() {
        show(signedIn = true)
        compose.onNodeWithTag("community_report").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("community_report_send").assertIsNotEnabled()
        compose.onNodeWithTag("community_reason_PRIVACY").performClick()
        compose.onNodeWithTag("community_report_comment").performTextInput("On voit ma maison")
        compose.onNodeWithTag("community_report_send").assertIsEnabled().performClick()
        compose.waitUntil(5_000) { exists("community_report_sent") }
        val sent = Json.parseToJsonElement(reports.single()).jsonObject
        assertEquals("PRIVACY", sent.getValue("reason").jsonPrimitive.content)
        assertEquals("On voit ma maison", sent.getValue("comment").jsonPrimitive.content)
    }
}
