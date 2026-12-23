package com.otakam.app.ui.routes

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.location.LocationHub
import com.otakam.app.location.TrackWatch
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.MapSurface
import com.otakam.app.ui.edit.JoinBridge
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/**
 * La retouche des traces, l'ecran entier compose pour de vrai (meme montage que MainScreenUiTest) : la
 * base, le depot, le ViewModel et les fichiers de geometrie sont ceux de production ; seule la carte est
 * remplacee par un espion qui retient le controleur. Un tap sur une trace est joue comme MapLibre le
 * joue : par `onPickLine`.
 *
 * Ce qui n'est pas teste ici : le glisser des ciseaux et la bulle, poses par la projection de MapLibre
 * (`screenOf`), qui n'existe pas sans carte.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class TrackEditScreenTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()

    private class SpySurface : MapSurface {
        var controller: MapController? = null
        @Composable override fun Render(
            modifier: Modifier, controller: MapController,
            styleJson: String?, ambientCacheMb: Int,
            onReady: () -> Unit,
        ) {
            SideEffect { this.controller = controller }
        }
    }

    private val surface = SpySurface()
    private val map: MapController get() = requireNotNull(surface.controller)

    @Before fun trackingOff() {
        LocationHub.stopRequestedByUser()
        TrackWatch.setDashboard(false)
    }

    private fun settings() = runBlocking {
        // Le geocodeur vise une adresse locale morte : la ligne en base se lit sans les reglages de
        // l'administration (cf. MobileAdminSettings).
        app.repository.adminSettingsApplied = false
        app.repository.ensureSeed()
        val current = app.repository.settings.get() ?: SettingsEntity()
        app.repository.settings.upsert(current.copy(trackEditEnabled = true, geocodingUrl = "http://127.0.0.1:1"))
    }

    /** Une trace d'un segment, ecrite pour de vrai, du sud au nord, a la longitude [lon]. */
    private fun track(name: String, file: String, lon: Double, fromLat: Double, toLat: Double, hasTime: Boolean = false,
                      routingProfile: String? = null): Long =
        runBlocking {
            val geojson = """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":""" +
                """{"type":"LineString","coordinates":[[$lon,$fromLat],[$lon,${(fromLat + toLat) / 2}],[$lon,$toLat]]},""" +
                """"properties":{}}]}"""
            java.io.File(java.io.File(app.filesDir, "layers").apply { mkdirs() }, file).writeText(geojson)
            app.repository.layers.insert(
                LayerEntity(name = name, folderId = null, geometryFile = file, hasLine = true, hasTime = hasTime,
                    routingProfile = routingProfile,
                    west = lon, east = lon, south = minOf(fromLat, toLat), north = maxOf(fromLat, toLat))
            )
        }

    private fun lines(id: Long) = runBlocking {
        val layer = requireNotNull(app.repository.layers.byId(id))
        app.repository.loadTrackLines(layer)
    }

    private fun open(): TrackEditStateHolder {
        // La retouche est gratuite (Luc, 2026-12-22) : tout ce fichier passe hors premium.
        app.setPremium(false)
        compose.setContent { MaterialTheme { MainScreen(onSettings = {}, map = surface) } }
        compose.waitForIdle()
        waitFor { surface.controller != null }
        waitFor {
            compose.onAllNodesWithContentDescription(app.getString(R.string.edit_toolbar)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(app.getString(R.string.edit_toolbar)).performClick()
        waitFor { present("edit_sheet") }
        return TrackEditStateHolder(ViewModelProvider(compose.activity)[MapScreenStates::class.java])
    }

    /** L'etat de la retouche, lu dans le porteur des etats de l'ecran. */
    private class TrackEditStateHolder(states: MapScreenStates) { val edit = states.edit }

    /**
     * Attend une condition en laissant tourner la boucle principale : les lectures de geometrie partent
     * sur Dispatchers.IO et reviennent par elle, ce que waitUntil seul ne fait pas avancer ici.
     */
    private fun waitFor(condition: () -> Boolean) {
        repeat(200) {
            // Horloge figee (cf. les bandeaux) : une image a la fois, pour que l'ecran se recompose sans
            // que le delai d'effacement du bandeau ne s'ecoule.
            if (!compose.mainClock.autoAdvance) compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            if (condition()) return
            Thread.sleep(100)
        }
        val e = ViewModelProvider(compose.activity)[MapScreenStates::class.java].edit
        throw AssertionError("condition jamais remplie : tool=${e.tool} cut=${e.cut != null} geo=${e.geometryLayerId} " +
            "second=${e.second} bridge=${e.joinBridge} routed=${e.routed} notice=${e.notice} busy=${e.busy} sheet=${present("edit_sheet")} confirm=${present("edit_cut_confirm")}")
    }

    private fun present(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun shown(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun tap(id: Long, lon: Double, lat: Double) = compose.runOnUiThread { map.onPickLine?.invoke("ly$id", lon, lat) }

    @Test fun `les outils attendent une trace choisie, puis s'allument pour elle`() {
        settings()
        val id = track("Boucle du Replat", "edit-a.geojson", 6.0, 45.0, 45.02)
        val holder = open()
        compose.onNodeWithTag("edit_reverse").assertIsNotEnabled()
        compose.onNodeWithTag("edit_cut").assertIsNotEnabled()
        assertTrue("la consigne", shown(app.getString(R.string.edit_sheet_pick)))

        tap(id, 6.0, 45.01)
        waitFor { holder.edit.selection != null }
        compose.onNodeWithTag("edit_reverse").assertIsEnabled()
        assertTrue("le nom de la trace choisie", shown("Boucle du Replat"))

        // Un tap dans le vide rend la trace.
        compose.runOnUiThread { map.onTapEmpty?.invoke() }
        waitFor { holder.edit.selection == null }
    }

    /** Inverser se fait d'un appui, sans boite : le bandeau le dit, et Annuler le defait. */
    @Test fun `inverser se fait sans boite et se defait depuis le bandeau`() {
        settings()
        val id = track("Boucle horodatee", "edit-b.geojson", 6.0, 45.0, 45.02, hasTime = true)
        val holder = open()
        tap(id, 6.0, 45.01)
        waitFor { holder.edit.selection != null }

        // L'horloge de test avance seule : figee, elle laisse le bandeau a l'ecran le temps de le lire.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("edit_reverse").performClick()
        waitFor { present("edit_notice") }
        assertTrue("les horaires effaces sont annonces", shown(app.getString(R.string.edit_done_reverse_timed, "Boucle horodatee")))
        assertEquals(45.02, lines(id)[0].first().lat, 1e-9)
        assertTrue("la trace reste choisie", holder.edit.selection != null)

        compose.onNodeWithTag("edit_notice_undo").performClick()
        waitFor { runCatching { lines(id)[0].first().lat == 45.0 }.getOrDefault(false) }
    }

    @Test fun `couper au point touche donne deux traces`() {
        settings()
        val id = track("Aller et retour", "edit-c.geojson", 6.0, 45.0, 45.02)
        val holder = open()
        tap(id, 6.0, 45.005)
        waitFor { holder.edit.selection != null }
        compose.onNodeWithTag("edit_cut").performClick()
        waitFor { present("edit_cut_confirm") && holder.edit.geometryLayerId == id }
        compose.onNodeWithTag("edit_cut_confirm").assertIsEnabled()
        assertTrue("la longueur du premier morceau", shown("556 m"))

        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("edit_cut_confirm").performClick()
        waitFor { present("edit_notice") }
        assertEquals(45.005, lines(id)[0].last().lat, 1e-6)
        val second = runBlocking { app.repository.layers.all().first() }
            .firstOrNull { it.name == app.getString(R.string.layer_part_two, "Aller et retour") }
        assertTrue("le second morceau existe", second != null)
        assertEquals(45.005, lines(second!!.id)[0].first().lat, 1e-6)
    }

    /** La trace la plus proche est proposee d'office : choisir, Joindre, Joindre. */
    @Test fun `joindre propose la trace la plus proche et la relie`() {
        settings()
        val a = track("Montee", "edit-d.geojson", 6.0, 45.0, 45.01)
        val b = track("Descente", "edit-e.geojson", 6.0, 45.011, 45.02)
        val holder = open()
        tap(a, 6.0, 45.005)
        waitFor { holder.edit.selection != null }
        compose.onNodeWithTag("edit_join").performClick()
        // Les deux champs ensemble : sous le banc Compose, la proposition revient du fond sur un autre fil et les
        // ecrit l'un apres l'autre. N'attendre que le premier laissait lire le second trop tot.
        waitFor { holder.edit.second != null && holder.edit.secondSuggested }
        assertEquals(b, holder.edit.second?.layerId)
        waitFor { present("edit_join_confirm") }

        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("edit_join_confirm").performClick()
        waitFor { present("edit_notice") }
        val joined = lines(a)
        assertEquals(1, joined.size)
        assertEquals(6, joined[0].size)
        assertNull("la seconde couche, videe, disparait", runBlocking { app.repository.layers.byId(b) })
    }

    private var routingServer: ServerSocket? = null

    @After fun stopRoutingServer() { routingServer?.close() }

    /** Un faux Valhalla, qui note chaque demande recue et ne trouve jamais de chemin. */
    private fun recordRoutingRequests(): List<String> {
        val requests = CopyOnWriteArrayList<String>()
        val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        routingServer = socket
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                client.use { connection ->
                    val reader = connection.getInputStream().bufferedReader()
                    val head = generateSequence { reader.readLine() }.takeWhile { it.isNotEmpty() }.toList()
                    val length = head.firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                        ?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
                    val body = CharArray(length).also { if (length > 0) reader.read(it) }.concatToString()
                    requests += URLDecoder.decode(head.firstOrNull().orEmpty() + body, "UTF-8")
                    connection.getOutputStream().write("HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                }
            }
        }
        runBlocking {
            val current = app.repository.settings.get()!!
            app.repository.settings.upsert(current.copy(routeEngine = "valhalla", routingUrl = "http://127.0.0.1:${socket.localPort}"))
        }
        return requests
    }

    /**
     * Le chemin de liaison part de la discipline de la premiere trace, et un appui de plus en propose une autre. Les
     * vrais touchers de ces boutons sont dans JoinBridgeChoiceTest : leur forme les arrete ici, sans dessin natif.
     */
    @Test fun `joindre propose la discipline de la trace et en laisse choisir une autre`() {
        settings()
        val requests = recordRoutingRequests()
        val a = track("Montee", "edit-f.geojson", 6.0, 45.0, 45.01, routingProfile = "mtb")
        track("Descente", "edit-g.geojson", 6.0, 45.011, 45.02, routingProfile = "road")
        val holder = open()
        tap(a, 6.0, 45.005)
        waitFor { holder.edit.selection != null }
        compose.onNodeWithTag("edit_join").performClick()
        waitFor { present("edit_join_confirm") }
        assertTrue("la discipline de la premiere trace", shown("VTT"))
        assertTrue("aucune demande tant qu'on reste en ligne droite", requests.isEmpty())

        compose.onNodeWithTag("edit_join_routed").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { requests.isNotEmpty() }
        assertEquals(JoinBridge.ROUTED, holder.edit.joinBridge)
        assertTrue(requests.last(), "\"costing\":\"bicycle\"" in requests.last())
        assertTrue("le premier appui n'ouvre pas le menu", !shown("Gravel"))

        compose.onNodeWithTag("edit_join_routed").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { shown("Gravel") }
        compose.onNodeWithText("Randonnée").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { "\"costing\":\"pedestrian\"" in requests.last() }
        assertTrue("la discipline choisie s'affiche", shown("Randonnée"))
    }
}
