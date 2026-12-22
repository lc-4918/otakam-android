package com.otakam.app.ui.settings

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.ui.routes.TestOtakamApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyAncestor
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * La refonte du menu Reglages (2026-11-18) : l'alerte d'eloignement sur sa ligne, le calcul d'itineraire
 * a interrupteur et chevron, la bulle des fonds de plan, l'onglet Systeme regroupe, et l'accordeon des
 * preferences du calcul.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class SettingsRedesignUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()


    // Connecte en administrateur : le compte qui voit le plus d'onglets (Carte, Profil, Systeme).

    init { app.signInAsAdministrator() }

    private fun settings() = runBlocking { app.repository.settings.get() ?: SettingsEntity() }

    private fun present(res: Int) =
        compose.onAllNodesWithText(app.getString(res), substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun open(premium: Boolean = false, edit: (SettingsEntity) -> SettingsEntity) {
        app.setPremium(premium)
        runBlocking {
            app.repository.ensureSeed()
            // Les reglages fins suivent le mode expert, pour tous ; ces tests le lient au premium, comme avant.
            app.repository.settings.upsert(edit(settings().copy(expertMode = premium)))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("settings_logo", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollTo(text: String) {
        compose.onNodeWithTag("settings_list").performScrollToNode(hasText(text, substring = true))
        compose.waitForIdle()
    }

    private fun tab(res: Int) {
        compose.onAllNodesWithText(app.getString(res))[0].performClick()
        compose.waitForIdle()
    }

    // ---------- Onglet Carte ----------

    @Test fun `l'alerte eteinte s'allume d'un tap sur sa ligne, puis s'ouvre`() {
        open(premium = true) { it.copy(offTrackAlertEnabled = true, offTrackAlertActive = false) }
        val alert = app.getString(R.string.settings_section_off_track)
        scrollTo(alert)
        compose.onNodeWithText(alert).performScrollTo().performClick()
        compose.waitUntil(5_000) { settings().offTrackAlertActive }
        // Allumer ouvre ce qui se regle.
        compose.waitUntil(5_000) { present(R.string.settings_sw_off_track_vibrate) }
    }

    /** L'alerte est gratuite : hors premium, elle s'allume d'un tap, sans popup du premium. */
    @Test fun `hors premium, l'alerte s'allume sans popup du premium`() {
        open(premium = false) { it.copy(offTrackAlertEnabled = true, offTrackAlertActive = false) }
        val alert = app.getString(R.string.settings_section_off_track)
        scrollTo(alert)
        compose.onNodeWithText(alert).performScrollTo().performClick()
        compose.waitUntil(5_000) { settings().offTrackAlertActive }
        compose.waitUntil(5_000) { present(R.string.settings_sw_off_track_vibrate) }
        assertTrue(compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isEmpty())
    }

    /** Le tableau de bord et la recherche de lieu sont gratuits : hors premium, leur interrupteur change le reglage. */
    @Test fun `hors premium, le tableau de bord et la recherche de lieu s'allument sans popup`() {
        open(premium = false) { it.copy(offTrackAlertEnabled = false, geocodingEnabled = false) }
        val dashboard = app.getString(R.string.settings_sw_track_follow)
        scrollTo(dashboard)
        compose.onNodeWithText(dashboard).performScrollTo().performClick()
        compose.waitUntil(5_000) { settings().offTrackAlertEnabled }
        val geocoding = app.getString(R.string.settings_sw_geocoding)
        scrollTo(geocoding)
        compose.onNodeWithText(geocoding).performScrollTo().performClick()
        compose.waitUntil(5_000) { settings().geocodingEnabled }
        assertTrue(compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isEmpty())
    }

    /** Sans compte, la popup d'une fonction qui s'essaie (les points d'interet) propose l'essai de 7 jours. */
    @Test fun `hors premium, les points d'interet proposent l'essai de 7 jours`() {
        open(premium = false) { it.copy(poiEnabled = false) }
        val poi = app.getString(R.string.settings_sw_poi)
        scrollTo(poi)
        compose.onNodeWithText(poi, substring = true).performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isNotEmpty() }
        assertTrue("bouton de l'essai", compose.onAllNodesWithTag("premium_offer_trial").fetchSemanticsNodes().isNotEmpty())
        assertTrue("titre de l'essai", present(R.string.premium_trial_title))
        assertFalse(settings().poiEnabled)
    }

    /** La retouche des traces est gratuite (Luc, 2026-12-22) : son interrupteur change le reglage, sans popup. */
    @Test fun `hors premium, la retouche s'allume sans popup`() {
        open(premium = false) { it.copy(trackEditEnabled = false) }
        val trackEdit = app.getString(R.string.settings_sw_track_edit)
        scrollTo(trackEdit)
        compose.onNodeWithText(trackEdit, substring = true).performScrollTo().performClick()
        compose.waitUntil(5_000) { settings().trackEditEnabled }
        assertTrue(compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isEmpty())
    }

    /** "Decouvrir Otakam Premium", en bas de la zone doree, ouvre la presentation des fonctions, sans offre d'essai. */
    @Test fun `hors premium, Decouvrir Otakam Premium ouvre la presentation`() {
        open(premium = false) { it }
        val discover = app.getString(R.string.premium_showcase_discover)
        scrollTo(discover)
        compose.onNodeWithText(discover).performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodesWithTag("premium_showcase_PUBLISH", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithTag("premium_offer_trial").fetchSemanticsNodes().isEmpty())
    }

    @Test fun `en essai, les points d'interet s'allument`() {
        app.setTrialActive()
        runBlocking {
            app.repository.ensureSeed()
            app.repository.settings.upsert(settings().copy(poiEnabled = false))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("settings_logo", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        val poi = app.getString(R.string.settings_sw_poi)
        scrollTo(poi)
        compose.onNodeWithText(poi, substring = true).performScrollTo().performClick()
        compose.waitUntil(5_000) { settings().poiEnabled }
        assertTrue(compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isEmpty())
    }

    /** Hors premium, l'interrupteur des points d'interet garde sa valeur (le bouton reste sur la carte). */
    @Test fun `hors premium, eteindre les points d'interet ouvre la popup sans rien changer`() {
        open(premium = false) { it.copy(poiEnabled = true) }
        val poi = app.getString(R.string.settings_sw_poi)
        scrollTo(poi)
        compose.onNodeWithTag("settings_switch_$poi", useUnmergedTree = true).performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isNotEmpty() }
        assertTrue("toujours allume", settings().poiEnabled)
    }

    @Test fun `le calcul d'itineraire allume s'ouvre et se referme sans s'eteindre`() {
        open(premium = false) { it.copy(routePlannerEnabled = true) }
        val planner = app.getString(R.string.settings_sw_planner)
        scrollTo(planner)
        val discipline = app.getString(R.string.settings_section_default_discipline)
        fun disciplineShown() = compose.onAllNodesWithText(discipline).fetchSemanticsNodes().isNotEmpty()
        assertFalse(disciplineShown())
        compose.onNodeWithText(planner).performScrollTo().performClick()
        compose.waitUntil(5_000) { disciplineShown() }
        compose.onNodeWithText(planner).performScrollTo().performClick()
        compose.waitUntil(5_000) { !disciplineShown() }
        assertTrue("toujours allume", settings().routePlannerEnabled)
    }

    /** La discipline par defaut est une ligne a select, dont le menu offre les cinq disciplines du planificateur. */
    @Test fun `la discipline par defaut se choisit dans un select sur une ligne`() {
        open(premium = false) { it.copy(routePlannerEnabled = true, routingProfile = "foot") }
        val planner = app.getString(R.string.settings_sw_planner)
        scrollTo(planner)
        compose.onNodeWithText(planner).performScrollTo().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("settings_default_discipline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        val mountainBike = app.getString(R.string.profile_mtb)
        assertFalse("menu ferme a l'arrivee", compose.onAllNodesWithText(mountainBike).fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText(app.getString(R.string.settings_section_default_discipline)).performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText(mountainBike).fetchSemanticsNodes().isNotEmpty() }
        // Les cinq disciplines, sous leur libelle court comme dans le planificateur.
        listOf(R.string.profile_road_short, R.string.profile_hybrid_bike, R.string.profile_gravel, R.string.profile_mtb)
            .forEach { assertTrue(compose.onAllNodesWithText(app.getString(it)).fetchSemanticsNodes().isNotEmpty()) }
        compose.onNodeWithText(mountainBike).performClick()
        compose.waitUntil(5_000) { settings().routingProfile == "mtb" }
    }

    /**
     * Dans l'accordeon du calcul d'itineraire : la discipline, puis l'itineraire hors ligne, puis les
     * numeros des etapes (mode expert), et le texte sans zone qui nomme Otakam et non BRouter.
     */
    @Test fun `les numeros des etapes viennent sous l'itineraire hors ligne`() {
        open(premium = true) { it.copy(routePlannerEnabled = true) }
        val planner = app.getString(R.string.settings_sw_planner)
        scrollTo(planner)
        compose.onNodeWithText(planner).performScrollTo().performClick()
        val stepNumbers = app.getString(R.string.settings_sw_planner_step_numbers)
        compose.waitUntil(5_000) { compose.onAllNodesWithText(stepNumbers).fetchSemanticsNodes().isNotEmpty() }
        scrollTo(stepNumbers)
        fun top(text: String) = compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().first().boundsInRoot.top
        val discipline = top(app.getString(R.string.settings_section_default_discipline))
        val offline = top(app.getString(R.string.settings_section_offline_routing).uppercase())
        assertTrue("discipline avant hors ligne", discipline < offline)
        assertTrue("hors ligne avant les numeros", offline < top(stepNumbers))
        val hint = app.getString(R.string.routing_zones_hint)
        assertTrue(hint.contains("Otakam") && !hint.contains("BRouter"))
        assertTrue(present(R.string.routing_zones_hint))
    }

    @Test fun `en mode expert, la carte porte Affichage des boutons et Habillage de la carte`() {
        open(premium = true) { it }
        scrollTo(app.getString(R.string.settings_section_map_controls))
        assertTrue(app.getString(R.string.settings_section_map_controls) == "Affichage des boutons")
        assertTrue(app.getString(R.string.settings_section_map_dressing) == "Présentation")
        scrollTo(app.getString(R.string.settings_section_map_dressing))
        assertTrue(present(R.string.settings_sw_scale))
    }

    /** Le chevron se pose a gauche de l'interrupteur, qui garde sa place au bout de la ligne. */
    @Test fun `le chevron du calcul d'itineraire est a gauche de son interrupteur`() {
        open(premium = false) { it.copy(routePlannerEnabled = true) }
        scrollTo(app.getString(R.string.settings_sw_planner))
        val row = compose.onNodeWithText(app.getString(R.string.settings_sw_planner)).fetchSemanticsNode()
        val switch = compose.onNodeWithTag("settings_switch_${app.getString(R.string.settings_sw_planner)}", useUnmergedTree = true)
            .fetchSemanticsNode()
        val chevron = compose.onNodeWithTag("accordion_chevron_${app.getString(R.string.settings_sw_planner)}", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("interrupteur au bout", switch.boundsInRoot.right >= row.boundsInRoot.right - 40f)
        assertTrue("chevron avant l'interrupteur", chevron.boundsInRoot.right <= switch.boundsInRoot.left)
    }

    /** En mode expert, le tableau de bord a son chevron, et ses champs se deplient dessous. */
    @Test fun `en mode expert le tableau de bord deplie ses champs`() {
        open(premium = true) { it.copy(offTrackAlertEnabled = true) }
        val dashboard = app.getString(R.string.settings_sw_track_follow)
        val fields = app.getString(R.string.settings_section_dashboard_fields).uppercase()
        fun fieldsShown() = compose.onAllNodesWithText(fields).fetchSemanticsNodes().isNotEmpty()
        scrollTo(dashboard)
        assertFalse(fieldsShown())
        compose.onNodeWithText(dashboard).performScrollTo().performClick()
        compose.waitUntil(5_000) { fieldsShown() }
        assertTrue("toujours allume", settings().offTrackAlertEnabled)
    }

    @Test fun `la ligne Symbole n'a plus de bouton d'information`() {
        open(premium = false) { it }
        scrollTo(app.getString(R.string.settings_label_gps_marker_style))
        val hint = app.getString(R.string.settings_gps_marker_heading_hint)
        // Le "i" portait l'explication pour description (cf. InfoTip) : plus aucun noeud ne la porte.
        compose.onAllNodes(hasContentDescription(hint)).assertCountEquals(0)
    }

    /** Points d'interet : la distance a une trace se regle dans une bulle, le complement OSM vient dessous. */
    @Test fun `la distance a une trace s'ouvre en bulle, le complement OSM sous elle`() {
        open(premium = true) { it.copy(poiEnabled = true) }
        val poi = app.getString(R.string.settings_sw_poi)
        scrollTo(poi)
        // Fermee a l'arrivee, la ligne a son chevron : un tap dans sa marge l'ouvre.
        compose.onNodeWithTag("accordion_chevron_$poi", useUnmergedTree = true).assertExists()
        compose.onNodeWithText(poi, substring = true).performScrollTo().performTouchInput { click(Offset(4f, centerY)) }
        compose.waitForIdle()
        scrollTo(app.getString(R.string.settings_sw_poi_osm))
        val corridor = compose.onNodeWithText(app.getString(R.string.settings_label_poi_corridor), substring = true)
            .fetchSemanticsNode().boundsInRoot
        val osm = compose.onNodeWithText(app.getString(R.string.settings_sw_poi_osm), substring = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("le complement OSM sous la distance", osm.top >= corridor.bottom)
        compose.onAllNodesWithTag("poi_corridor_bubble").assertCountEquals(0)
        compose.onNodeWithTag("poi_corridor_value").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("poi_corridor_bubble").fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * Points d'interet : la ligne "Symbole" porte la taille des marqueurs au bout, reglee dans une bulle,
     * comme celle du GPS. L'ancienne ligne "Taille des marqueurs" n'existe plus.
     */
    @Test fun `la ligne Symbole des points d interet regle la taille dans une bulle`() {
        open(premium = true) { it }
        scrollTo(app.getString(R.string.poi_symbol_disc))
        compose.onAllNodesWithText(app.getString(R.string.settings_label_marker_size)).assertCountEquals(0)
        compose.onAllNodesWithTag("marker_size_bubble").assertCountEquals(0)
        compose.onNodeWithTag("marker_size_value").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("marker_size_bubble").fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * Le symbole des points d'interet : pastille par defaut, le marqueur se choisit dans le menu et
     * s'enregistre.
     */
    @Test fun `le symbole des points d interet est une pastille et passe en marqueur`() {
        open(premium = true) { it }
        assertTrue(settings().poiSymbol == "disc")
        scrollTo(app.getString(R.string.poi_symbol_disc))
        compose.onNodeWithTag("poi_symbol_value").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("poi_symbol_pin").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("poi_symbol_pin").performClick()
        compose.waitUntil(5_000) { settings().poiSymbol == "pin" }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(app.getString(R.string.poi_symbol_pin)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Infobulles des points d'interet : ouvre la section, et rend le libelle du curseur dans la bulle de la
     * ligne [tag].
     */
    private fun openPoiBubbleRow(tag: String) {
        open(premium = true) { it }
        val section = app.getString(R.string.settings_section_bubbles)
        scrollTo(section)
        compose.onNodeWithText(section, substring = true).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("${tag}_value").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("${tag}_bubble").fetchSemanticsNodes().isNotEmpty() }
    }

    /** La ligne s'appelle "Attributs" ; sa bulle dit "Taille de police", ce que le curseur regle. */
    @Test fun `la ligne Attributs ouvre une bulle Taille de police`() {
        openPoiBubbleRow("bubble_font")
        assertTrue(compose.onAllNodesWithText(app.getString(R.string.settings_bubble_attributes))
            .fetchSemanticsNodes().isNotEmpty())
        compose.onNode(hasText(app.getString(R.string.settings_font_size)) and
            hasAnyAncestor(hasTestTag("bubble_font_bubble"))).assertExists()
    }

    /** Le titre vient avant les attributs, comme dans l'infobulle. */
    @Test fun `la ligne Titre precede la ligne Attributs`() {
        openPoiBubbleRow("bubble_title_font")
        // Positions dans la liste, et non rectangles visibles : la ligne du bas peut deborder de l'ecran du test.
        val title = compose.onNodeWithTag("bubble_title_font_value").fetchSemanticsNode().positionInRoot.y
        val attributes = compose.onNodeWithTag("bubble_font_value").fetchSemanticsNode().positionInRoot.y
        assertTrue("Titre au-dessus d'Attributs : $title / $attributes", title < attributes)
    }

    /** La ligne garde son nom, "Titre" ; sa bulle dit elle aussi "Taille de police". */
    @Test fun `la ligne Titre ouvre une bulle Taille de police`() {
        openPoiBubbleRow("bubble_title_font")
        compose.onNode(hasText(app.getString(R.string.settings_font_size)) and
            hasAnyAncestor(hasTestTag("bubble_title_font_bubble"))).assertExists()
    }

    // ---------- Onglet Systeme ----------

    /** Les mises a jour se choisissent dans un select : Auto ou Manuel, et non plus deux puces. */
    @Test fun `les mises a jour se choisissent dans un select`() {
        open(premium = false) { it.copy(updateCheckMode = "auto") }
        tab(R.string.settings_tab_general)
        val manual = app.getString(R.string.update_mode_manual)
        // Deux noeuds portent "Mises a jour" : le titre du groupe, puis la ligne a select.
        val row = compose.onAllNodesWithText(app.getString(R.string.settings_label_updates), substring = true)[1]
        row.performScrollTo()
        compose.onAllNodesWithText(manual).assertCountEquals(0)
        row.performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText(manual).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(manual).performClick()
        compose.waitUntil(5_000) { settings().updateCheckMode == "manual" }
    }

    @Test fun `le systeme regroupe l'affichage et les interactions, sans titre du menu lateral`() {
        // En aplat : l'opacite n'a sa ligne que dans ce style (le relief, par defaut, la masque).
        open(premium = true) { it.copy(mapButtonStyle = "flat") }
        tab(R.string.settings_tab_general)
        assertTrue(present(R.string.settings_section_map_buttons))
        compose.onNodeWithTag("map_buttons_size").assertExists()
        compose.onNodeWithTag("map_buttons_opacity").assertExists()
        assertTrue(present(R.string.settings_label_side_menu_access))
        assertTrue(present(R.string.settings_label_basemap_access))
        assertTrue(present(R.string.settings_section_tap_tolerance))
        assertFalse("tolerance repliee", present(R.string.settings_label_waypoints))
        assertFalse("titre du menu lateral supprime", present(R.string.settings_label_side_title))
        assertFalse("plus de groupe Application", present(R.string.settings_group_application))
    }

    @Test fun `le cache se deplie, les mises a jour ont leur groupe et la reinitialisation sa carte`() {
        open(premium = false) { it }
        tab(R.string.settings_tab_general)
        val cache = app.getString(R.string.settings_section_cache)
        compose.onNodeWithText(cache).performScrollTo()
        assertFalse("cache replie", present(R.string.settings_clear_map_cache))
        compose.onNodeWithText(cache).performClick()
        compose.waitUntil(5_000) { present(R.string.settings_clear_map_cache) }
        compose.onNodeWithText(app.getString(R.string.action_reset_all_settings)).performScrollTo()
        assertTrue(compose.onAllNodesWithText(app.getString(R.string.settings_label_updates))
            .fetchSemanticsNodes().size >= 1)
    }

    @Test fun `la taille des boutons de la carte se regle dans une bulle`() {
        open(premium = true) { it }
        tab(R.string.settings_tab_general)
        compose.onNodeWithTag("map_buttons_size").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("map_buttons_size_bubble").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
