package com.otakam.app.ui.offline

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.map.offline.Bbox
import com.otakam.app.map.offline.OfflineQuota
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * L'ecran de configuration du telechargement : le long d'une trace, son titre, sa ligne d'explication, et
 * la portion a emporter - toute la trace par defaut. Le nom en haut, les curseurs en bulles, la carte dessous.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class OfflineDownloadConfigScreenTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()

    /** Une trace plein nord de 10 km. */
    private val trace = (0..10).map { i -> 6.0 to 45.0 + i * 1000.0 / 111_195.0 }

    private fun ecran(corridor: List<Pair<Double, Double>>?, pois: Boolean = false) = compose.setContent {
        OfflineDownloadConfigScreen(
            bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
            styleJson = null, onDismiss = {}, onDownload = {}, poiAvailable = pois,
            corridorPoints = corridor, corridorName = "GR 9", overview = {},
        )
    }

    @Test fun `le long d'une trace, le titre et la portion entiere par defaut`() {
        ecran(trace)
        compose.onNodeWithText(ctx.getString(R.string.offline_config_title_track), substring = true).assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.offline_config_section_value, 0, 10)).assertIsDisplayed()
    }

    @Test fun `une zone garde son titre, sans portion`() {
        ecran(null)
        compose.onNodeWithText(ctx.getString(R.string.offline_config_title)).assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.offline_config_section_label)).assertDoesNotExist()
    }

    private fun showWithTileLimit(tileLimit: Long) {
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.5, 45.5), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {}, overview = {}, tileLimit = tileLimit,
            )
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("...").fetchSemanticsNodes().isEmpty()
        }
    }

    /** Au-dela de ce que le service de la carte accepte, la limite se lit sous la taille et rien ne part. */
    @Test fun `a zone over the tile limit of the service cannot be downloaded`() {
        showWithTileLimit(5)
        compose.waitUntil(5_000) { compose.onAllNodesWithTag(OfflineTileLimitHintTag).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(OfflineTileLimitHintTag).assertTextEquals(ctx.getString(R.string.offline_tile_limit, "5"))
        compose.onNodeWithText(ctx.getString(R.string.offline_action_download)).assertIsNotEnabled()
    }

    @Test fun `a zone within the tile limit of the service can be downloaded`() {
        showWithTileLimit(1_000_000)
        val download = compose.onNodeWithText(ctx.getString(R.string.offline_action_download))
        compose.waitUntil(5_000) { runCatching { download.assertIsEnabled() }.isSuccess }
        compose.onNodeWithTag(OfflineTileLimitHintTag).assertDoesNotExist()
    }

    /** L'explication de la largeur est derriere le "i" : absente de l'ecran, elle parait au toucher. */
    @Test fun `l'explication de la largeur parait au toucher du i`() {
        ecran(trace)
        compose.onNodeWithTag("info_tip_text").assertDoesNotExist()
        // Le premier "i" est celui du titre (cf. le test suivant) ; celui de la largeur vient ensuite.
        compose.onAllNodesWithTag("info_tip")[1].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(ctx.getString(R.string.offline_config_width_hint)).assertIsDisplayed()
    }

    /** Le nom en haut, puis dans l'ordre ou l'on decide : zoom, portion, largeur, enfin la carte. */
    @Test fun `les reglages se suivent dans l'ordre`() {
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {},
                corridorPoints = trace, corridorName = "GR 9",
                overview = {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.testTag("apercu"),
                    )
                },
            )
        }
        fun y(res: Int) = compose.onNodeWithText(ctx.getString(res), substring = true).fetchSemanticsNode().positionInRoot.y
        val nom = y(R.string.offline_config_name_label)
        val zoom = y(R.string.offline_config_zoom_label)
        val portion = y(R.string.offline_config_section_label)
        val largeur = y(R.string.offline_config_width_label)
        val carte = compose.onNodeWithTag("apercu").fetchSemanticsNode().positionInRoot.y
        assertTrue(nom < zoom && zoom < portion && portion < largeur && largeur < carte)
    }

    /**
     * Les curseurs s'ouvrent dans une bulle, d'un appui sur leur valeur : fermes, ils ne tiennent qu'une
     * ligne, et la place revient a la carte.
     */
    private fun assertOpensInBubble(tag: String) {
        ecran(trace)
        compose.onNodeWithTag("${tag}_bubble").assertDoesNotExist()
        compose.onNodeWithTag("${tag}_value").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("${tag}_bubble").assertIsDisplayed()
    }

    @Test fun `the zoom slider opens in a bubble`() = assertOpensInBubble("offline_zoom")

    @Test fun `the section slider opens in a bubble`() = assertOpensInBubble("offline_section")

    @Test fun `the width slider opens in a bubble`() = assertOpensInBubble("offline_width")

    /** La carte de ce qu'on emporte prend toute la hauteur que les cartes de reglage laissent. */
    @Config(qualifiers = "fr-w360dp-h760dp")
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun `the overview takes the remaining height`() {
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {}, poiAvailable = true,
                corridorPoints = trace, corridorName = "GR 9",
                overview = {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.fillMaxSize().testTag("apercu"),
                    )
                },
            )
        }
        val overview = compose.onNodeWithTag("apercu").fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithText(ctx.getString(R.string.offline_action_download)).fetchSemanticsNode().boundsInRoot
        val density = ctx.resources.displayMetrics.density
        // Plus haute que l'ancienne miniature de 170 dp, et jusqu'au bouton, a l'ecart pres.
        assertTrue("hauteur ${overview.height / density} dp", overview.height / density > 170f)
        assertTrue("jusqu'au bouton", button.top - overview.bottom < 40f * density)
    }

    /** La croix reste au coin haut : sous un titre de deux lignes, elle ne descend pas au milieu du bloc. */
    @Test fun `la croix de fermeture est en haut`() {
        ecran(trace)
        val croix = compose.onNode(hasContentDescription(ctx.getString(R.string.action_close)))
            .fetchSemanticsNode().boundsInRoot
        val titre = compose.onNodeWithText(ctx.getString(R.string.offline_config_title_track), substring = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("la croix commence au-dessus du titre", croix.top <= titre.top)
        assertTrue("et ne descend pas sous lui", croix.bottom <= titre.bottom + 1f)
    }

    /** Les points d'interet ont aussi leur "i" : l'explication n'est plus ecrite sous la ligne. */
    @Test fun `l'explication des points d'interet parait au toucher du i`() {
        ecran(trace, pois = true)
        val texte = ctx.getString(R.string.offline_config_pois_desc)
        compose.onNodeWithText(texte).assertDoesNotExist()
        // Le "i" du titre, puis celui des points d'interet, dans la carte du nom, en haut.
        compose.onAllNodesWithTag("info_tip")[1].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(texte).assertIsDisplayed()
    }

    /**
     * L'apercu dessine la trace ENTIERE et se cadre sur elle ; seule la zone tampon suit la portion. Sans
     * cela, la trace raccourcissait avec le curseur, et l'on ne voyait plus quelle partie on emportait.
     */
    @Test fun `l'apercu garde la trace entiere`() {
        val emprise = Bbox.of(6.0, 45.0, 6.01, 45.1)
        var cadre: Bbox? = null
        var dessinee: List<Pair<Double, Double>>? = null
        var tampon: List<Pair<Double, Double>>? = null
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = emprise, providerMinZoom = 8, providerMaxZoom = 16, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {},
                corridorPoints = trace, corridorName = "GR 9",
                overview = { cadre = it.bbox; dessinee = it.track; tampon = it.corridor },
            )
        }
        compose.waitForIdle()
        assertEquals(emprise, cadre)
        assertSame(trace, dessinee)
        assertEquals(trace, tampon)
    }

    /**
     * Ce que l'on regle ici le long d'une trace se lit derriere le "i" du titre, et non plus en toutes
     * lettres dessous : la ligne poussait la taille estimee hors de l'ecran.
     */
    @Test fun `l'explication du titre parait au toucher de son i`() {
        ecran(trace)
        val texte = ctx.getString(R.string.offline_config_track_hint)
        compose.onNodeWithText(texte).assertDoesNotExist()
        compose.onAllNodesWithTag("info_tip")[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithText(texte).assertIsDisplayed()
    }

    /**
     * Sur un telephone de la taille d'un S10e, la taille estimee se lit sans defiler : c'est elle qu'on
     * vient lire en reglant le zoom, la portion et la largeur.
     */
    @Config(qualifiers = "fr-w360dp-h760dp")
    @Test fun `la taille estimee se voit sans defiler`() {
        ecran(trace, pois = true)
        compose.onNodeWithText(ctx.getString(R.string.offline_config_label_size)).assertIsDisplayed()
    }

    private val weighedLevels = mutableListOf<IntRange>()

    private fun otakamScreen(result: com.otakam.app.basemap.offline.ZoneResult<com.otakam.app.basemap.offline.ZoneEstimate>,
                             onDownload: (com.otakam.app.map.offline.OfflineDownloadRequest) -> Unit = {}) =
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 0, providerMaxZoom = 14, dark = false,
                styleJson = null, onDismiss = {}, onDownload = onDownload,
                corridorPoints = trace, corridorName = "GR 9", overview = {},
                otakamEstimate = { _, _, zoomLevels -> weighedLevels += zoomLevels; result },
            )
        }

    /** Le fond Otakam : le poids dit par le serveur, avec les memes reglages que les autres cartes. */
    @Config(qualifiers = "fr-w360dp-h760dp")
    @Test fun `the Otakam map shows the server size, the zoom levels and the width`() {
        val requests = mutableListOf<com.otakam.app.map.offline.OfflineDownloadRequest>()
        otakamScreen(com.otakam.app.basemap.offline.ZoneResult.Done(
            com.otakam.app.basemap.offline.ZoneEstimate(tiles = 1200, bytes = 52_428_800, maxBytes = 2L shl 30),
        )) { requests += it }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        // Tous ses niveaux d'office, et non les six premiers : le detail des chemins est au dernier.
        compose.onNodeWithText("0 - 14").assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.offline_config_width_label), substring = true).assertExists()
        compose.onNodeWithText(com.otakam.app.map.offline.TileMath.formatSize(52_428_800)).assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.offline_action_download)).performClick()
        assertEquals(1_000.0, requests.single().corridor!!.radiusM, 0.0)
        assertEquals(0..14, requests.single().minZoom..requests.single().maxZoom)
    }

    /** Changer les niveaux fait repeser la zone par le serveur, et le telechargement les emporte. */
    @Config(qualifiers = "fr-w360dp-h760dp")
    @Test fun `the chosen zoom levels are weighed by the server and downloaded`() {
        val requests = mutableListOf<com.otakam.app.map.offline.OfflineDownloadRequest>()
        otakamScreen(com.otakam.app.basemap.offline.ZoneResult.Done(
            com.otakam.app.basemap.offline.ZoneEstimate(tiles = 1200, bytes = 52_428_800, maxBytes = 2L shl 30),
        )) { requests += it }
        compose.waitUntil(5_000) { weighedLevels.isNotEmpty() }
        assertEquals(0..14, weighedLevels.last())
        compose.onNodeWithTag("offline_zoom_value").performClick()
        compose.waitForIdle()
        val thumbs = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
            androidx.compose.ui.semantics.SemanticsActions.SetProgress))
        thumbs[1].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(12f) }
        compose.waitForIdle()
        compose.waitUntil("niveaux peses : $weighedLevels", 5_000) { weighedLevels.last() == 0..12 }
        assertTrue(compose.onAllNodesWithText("0 - 12").fetchSemanticsNodes().isNotEmpty())
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
        downloadButton().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals(0..12, requests.single().minZoom..requests.single().maxZoom)
    }

    @Config(qualifiers = "fr-w360dp-h760dp")
    @Test fun `an Otakam area over 2 GB cannot be downloaded`() {
        val requests = mutableListOf<com.otakam.app.map.offline.OfflineDownloadRequest>()
        otakamScreen(com.otakam.app.basemap.offline.ZoneResult.Done(
            com.otakam.app.basemap.offline.ZoneEstimate(tiles = 9_000_000, bytes = 3L shl 30, maxBytes = 2L shl 30),
        )) { requests += it }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithText(ctx.getString(R.string.offline_config_otakam_too_large)).assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.offline_action_download)).performClick()
        assertTrue(requests.isEmpty())
    }

    private fun ecranAvecLimite(remaining: Long?) = compose.setContent {
        OfflineDownloadConfigScreen(
            bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
            styleJson = null, onDismiss = {}, onDownload = {}, corridorPoints = null, corridorName = "Vallee",
            overview = {}, remainingBytes = { remaining },
        )
    }

    private fun downloadButton() = compose.onNode(
        androidx.compose.ui.test.hasText(ctx.getString(R.string.offline_action_download)) and
            androidx.compose.ui.test.hasClickAction(),
    )

    private fun hint() = compose.onNodeWithTag(OfflineQuotaHintTag, useUnmergedTree = true)

    private fun waitForHint() =
        compose.waitUntil(5_000) { compose.onAllNodesWithTag(OfflineQuotaHintTag).fetchSemanticsNodes().isNotEmpty() }

    private fun estimatedSize() = compose.onNodeWithText(ctx.getString(R.string.offline_config_label_size), useUnmergedTree = true)

    /** La couleur d'un texte, lue dans sa mise en page. */
    private fun textColor(node: androidx.compose.ui.test.SemanticsNodeInteraction): androidx.compose.ui.graphics.Color {
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single().layoutInput.style.color
    }

    /** Sans compte premium, une zone qui tient : ni texte de maximum ni rouge, et le bouton ouvert. */
    @Test fun `without premium, a zone that fits shows no maximum`() {
        ecranAvecLimite(700_000_000L)
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
        hint().assertDoesNotExist()
        assertTrue(compose.onAllNodesWithTag("offline_quota_gauge").fetchSemanticsNodes().isEmpty())
    }

    /** Rien de telecharge et une zone de plus de 4 Go : "Maximum 4 Go" en rouge, et le bouton ferme. */
    @Test fun `a zone over the limit says the maximum in red`() {
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(0.0, 40.0, 10.0, 50.0), providerMinZoom = 8, providerMaxZoom = 18, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {}, corridorPoints = null, corridorName = "Alpes",
                overview = {}, remainingBytes = { OfflineQuota.FREE_LIMIT_BYTES },
            )
        }
        waitForHint()
        hint().assertTextEquals(ctx.getString(R.string.offline_quota_maximum, "4 Go"))
        val error = textColor(hint())
        assertEquals("la taille estimee passe au rouge", error, textColor(estimatedSize()))
        downloadButton().assertIsNotEnabled()
    }

    /** Des cartes deja telechargees : le maximum dit ce qui reste, avec la limite totale. */
    @Test fun `a download past the limit is refused and says what is left`() {
        ecranAvecLimite(1_000L)
        waitForHint()
        hint().assertTextEquals(ctx.getString(R.string.offline_quota_maximum_total, "1 Ko", "4 Go"))
        downloadButton().assertIsNotEnabled()
    }

    /** Un compte premium : ni maximum ni limite. */
    @Test fun `a premium account has no limit`() {
        ecranAvecLimite(null)
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
        hint().assertDoesNotExist()
    }

    // ---------------- L'apercu du fond Otakam ----------------

    /** La bande pesee par le serveur est celle que montre l'apercu. */
    @Test fun `the Otakam preview shows the corridor that the server weighs`() {
        val estimated = mutableListOf<com.otakam.app.map.offline.OfflineCorridor?>()
        var preview: DownloadPreview? = null
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(5.9, 44.9, 6.1, 45.2), providerMinZoom = 0, providerMaxZoom = 14, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {}, corridorPoints = trace, corridorName = "GR 9",
                overview = { preview = it },
                otakamEstimate = { _, corridor, _ -> estimated += corridor; com.otakam.app.basemap.offline.ZoneResult.Failed(
                    com.otakam.app.basemap.offline.ZoneFailure.OFFLINE) },
            )
        }
        compose.waitUntil(5_000) { estimated.isNotEmpty() }
        val shown = preview!!
        assertEquals(estimated.last()!!.points, shown.corridor)
        assertEquals(estimated.last()!!.radiusM, shown.radiusM, 0.0)
        assertSame(trace, shown.track)
    }

    @Test fun `another map keeps the corridor preview`() {
        var preview: DownloadPreview? = null
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
                styleJson = null, onDismiss = {}, onDownload = {}, corridorPoints = trace, corridorName = "GR 9",
                overview = { preview = it },
            )
        }
        compose.waitForIdle()
        assertEquals(1_000.0, preview!!.radiusM, 0.0)
    }

    // ---------------- Le nom propose ----------------

    private val requests = mutableListOf<com.otakam.app.map.offline.OfflineDownloadRequest>()
    private val datedName = ctx.getString(R.string.offline_config_default_name, java.time.LocalDate.now().toString())

    private fun areaScreen(townAt: suspend (Double, Double) -> String?) = compose.setContent {
        OfflineDownloadConfigScreen(
            bbox = Bbox.of(6.0, 45.0, 6.2, 45.4), providerMinZoom = 8, providerMaxZoom = 10, dark = false,
            styleJson = null, onDismiss = {}, onDownload = { requests += it }, overview = {}, townAt = townAt,
        )
    }

    private fun nameField() = compose.onNode(androidx.compose.ui.test.hasSetTextAction())

    private fun download(): String {
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
        downloadButton().performClick()
        return requests.last().name
    }

    @Test fun `an area takes the name of the town at its center`() {
        val askedPoints = mutableListOf<Pair<Double, Double>>()
        areaScreen { lon, lat -> askedPoints += lon to lat; "Duingt" }
        compose.waitForIdle()
        assertEquals(6.1, askedPoints.single().first, 1e-9)
        assertEquals(45.2, askedPoints.single().second, 1e-9)
        assertEquals("Duingt", download())
    }

    /** Sans reseau, ou tant que la commune se fait attendre, la date nomme la carte et le bouton reste ouvert. */
    @Test fun `without a town, the date names the map`() {
        areaScreen { _, _ -> kotlinx.coroutines.awaitCancellation() }
        assertEquals(datedName, download())
    }

    @Test fun `a typed name is not replaced by the town`() {
        val town = kotlinx.coroutines.CompletableDeferred<String?>()
        areaScreen { _, _ -> town.await() }
        nameField().performTextReplacement("Vacances")
        town.complete("Duingt")
        compose.waitForIdle()
        assertEquals("Vacances", download())
    }

    /** Un champ vide n'eteint pas le bouton : la proposition vaut de nouveau. */
    @Test fun `an emptied field falls back to the suggested name`() {
        areaScreen { _, _ -> "Duingt" }
        nameField().performTextReplacement("")
        assertEquals("Duingt", download())
    }

    @Test fun `along a track, the track names the map`() {
        var asked = false
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 10, dark = false,
                styleJson = null, onDismiss = {}, onDownload = { requests += it }, overview = {},
                corridorPoints = trace, corridorName = "GR 9", townAt = { _, _ -> asked = true; "Duingt" },
            )
        }
        assertEquals("GR 9", download())
        assertEquals(false, asked)
    }
}
