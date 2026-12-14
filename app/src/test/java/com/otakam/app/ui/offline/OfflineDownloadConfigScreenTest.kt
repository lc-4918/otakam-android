package com.otakam.app.ui.offline

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.map.offline.Bbox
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

    @get:Rule val compose = createComposeRule()

    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()

    /** Une trace plein nord de 10 km. */
    private val trace = (0..10).map { i -> 6.0 to 45.0 + i * 1000.0 / 111_195.0 }

    private fun ecran(corridor: List<Pair<Double, Double>>?, pois: Boolean = false) = compose.setContent {
        OfflineDownloadConfigScreen(
            bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 8, providerMaxZoom = 16, dark = false,
            styleJson = null, onDismiss = {}, onDownload = {}, poiAvailable = pois,
            corridorPoints = corridor, corridorName = "GR 9", overview = { _, _, _, _ -> },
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
                overview = { _, _, _, _ ->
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
                overview = { _, _, _, _ ->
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
                overview = { b, t, c, _ -> cadre = b; dessinee = t; tampon = c },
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

    private fun otakamScreen(result: com.otakam.app.basemap.offline.ZoneResult<com.otakam.app.basemap.offline.ZoneEstimate>,
                             onDownload: (com.otakam.app.map.offline.OfflineDownloadRequest) -> Unit = {}) =
        compose.setContent {
            OfflineDownloadConfigScreen(
                bbox = Bbox.of(6.0, 45.0, 6.01, 45.1), providerMinZoom = 0, providerMaxZoom = 14, dark = false,
                styleJson = null, onDismiss = {}, onDownload = onDownload,
                corridorPoints = trace, corridorName = "GR 9", overview = { _, _, _, _ -> },
                otakamEstimate = { result },
            )
        }

    /** Le fond Otakam : le poids dit par le serveur, sans curseur de zoom ni largeur de couloir. */
    @Test fun `the Otakam map shows the server size without zoom or width`() {
        val requests = mutableListOf<com.otakam.app.map.offline.OfflineDownloadRequest>()
        otakamScreen(com.otakam.app.basemap.offline.ZoneResult.Done(
            com.otakam.app.basemap.offline.ZoneEstimate(tiles = 1200, bytes = 52_428_800, maxBytes = 2L shl 30),
        )) { requests += it }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithTag("offline_zoom").assertDoesNotExist()
        compose.onNodeWithTag("offline_width").assertDoesNotExist()
        compose.onNodeWithText(com.otakam.app.map.offline.TileMath.formatSize(52_428_800)).assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.offline_action_download)).performClick()
        assertEquals(1, requests.size)
    }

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
            overview = { _, _, _, _ -> }, remainingBytes = { remaining },
        )
    }

    private fun downloadButton() = compose.onNode(
        androidx.compose.ui.test.hasText(ctx.getString(R.string.offline_action_download)) and
            androidx.compose.ui.test.hasClickAction(),
    )

    private fun gauge() = compose.onNodeWithTag("offline_quota_gauge", useUnmergedTree = true)

    /** Sans compte premium, la jauge apparait passe 100 Mo telecharges, et le bouton reste ouvert. */
    @Test fun `without premium, the gauge shows past 100 MB`() {
        ecranAvecLimite(700_000_000L)
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("offline_quota_gauge").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(ctx.getString(R.string.offline_quota_value, "%.1f Mo".format(300.0), "%.1f Go".format(1.0)),
            useUnmergedTree = true).assertExists()
        // Ouvert une fois la taille calculee.
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
    }

    /** Sous 100 Mo telecharges, et la zone tient : pas de jauge. */
    @Test fun `under 100 MB used, no gauge`() {
        ecranAvecLimite(950_000_000L)
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
        gauge().assertDoesNotExist()
    }

    /** Un telechargement qui passerait la limite : la jauge le montre, et le bouton se ferme. */
    @Test fun `a download past the limit is refused`() {
        ecranAvecLimite(1_000L)
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("offline_quota_gauge").fetchSemanticsNodes().isNotEmpty() }
        downloadButton().assertIsNotEnabled()
    }

    /** Un compte premium : ni jauge ni limite. */
    @Test fun `a premium account has no limit`() {
        ecranAvecLimite(null)
        compose.waitUntil(5_000) { runCatching { downloadButton().assertIsEnabled() }.isSuccess }
        gauge().assertDoesNotExist()
    }
}
