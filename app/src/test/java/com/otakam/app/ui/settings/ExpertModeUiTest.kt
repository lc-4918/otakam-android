package com.otakam.app.ui.settings

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.BuildConfig
import com.otakam.app.R
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.ui.routes.TestOtakamApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Le mode expert des reglages : ses options restent cachees, sept appuis sur le titre les montrent - une
 * alerte le dit -, et sept autres les cachent de nouveau. Le reglage est enregistre en base.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr", application = TestOtakamApp::class)
class ExpertModeUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()


    // Administrateur connecte : c'est le compte qui voyait l'onglet Parcours, desormais parti dans
    // l'administration du site (cf. MobileAdminSettings). Il ne doit plus le voir.

    init { app.signInAsAdministrator() }

    private fun present(res: Int) = presentLiteral(app.getString(res))

    /** Pour un libelle retire des ressources avec son reglage : on verifie qu'il n'est plus a l'ecran. */
    private fun presentLiteral(text: String) =
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun avatars() =
        compose.onAllNodesWithTag("settings_logo", useUnmergedTree = true).fetchSemanticsNodes()

    /**
     * Amene a l'ecran la ligne portant ce texte, et attend qu'elle y soit.
     *
     * **Necessaire depuis que le contenu des onglets est une liste paresseuse** : ce qui est hors de
     * l'ecran n'est pas compose, donc n'existe pas pour un test. Chercher un reglage sans y avoir defile
     * ne rend plus rien - ce qui est le prix, et le principe, de la liste.
     */
    private fun defileVers(texte: String) {
        compose.waitUntil(5_000) { avatars().isNotEmpty() }
        compose.onNodeWithTag("settings_list").performScrollToNode(hasText(texte, substring = true))
        compose.waitForIdle()
    }

    /** Un appui sur l'avatar, une fois l'ecran compose : meme attente, meme raison (cf. [defileVers]). */
    private fun unAppui() {
        compose.waitUntil(5_000) { avatars().isNotEmpty() }
        compose.onNodeWithTag("settings_logo", useUnmergedTree = true).performClick()
    }

    /**
     * Le mode expert est pour tous (Luc, 2026-12-21) : hors premium, l'interrupteur "Mode expert" de l'onglet
     * Systeme montre les reglages fins, sans relancer l'ecran ; le titre n'allume toujours rien.
     */
    @Test fun `l'interrupteur Mode expert montre les reglages fins, sans premium ni geste cache`() {
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(false)
            app.repository.settings.upsert(s)
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        // Le recentrage a l'allumage est un reglage avance : on se place sur le repere de position, toujours
        // visible.
        val expert = R.string.settings_sw_gps_recenter
        defileVers(app.getString(R.string.settings_label_gps_marker_style))
        assertTrue("cache hors premium", !present(expert))

        // Le titre n'allume plus rien.
        compose.waitUntil(5_000) { avatars().isNotEmpty() }
        repeat(7) { compose.onNodeWithTag("settings_title", useUnmergedTree = true).performClick() }
        compose.waitForIdle()
        assertTrue("le titre ne bascule plus rien", !present(expert))

        // L'interrupteur de l'onglet Systeme, eteint par defaut, allume le mode expert.
        onglet(R.string.settings_tab_general)
        assertFalse("eteint par defaut", runBlocking { app.repository.settings.get()!!.expertMode })
        compose.onNodeWithTag("settings_expert_mode").performScrollTo().performClick()
        compose.waitUntil(5_000) { runBlocking { app.repository.settings.get()!!.expertMode } }
        assertFalse("le premium n'y est pour rien", app.premiumStatus.value.trialFeaturesOpen)
        onglet(R.string.settings_tab_map)
        defileVers(app.getString(R.string.settings_sw_gps_recenter))
        compose.waitUntil(5_000) { present(expert) }
    }

    /** Ecran des reglages avec le tableau de bord allume (ses champs ne s'affichent que dans ce cas). */
    private fun carteAvecTableauDeBord(expert: Boolean) {
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(expert)
            app.repository.settings.upsert(s.copy(expertMode = expert, offTrackAlertEnabled = true))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
    }

    /** Onglet Carte, hors mode expert : points d'interet et profil altimetrique caches, champs du tableau de bord replies. */
    @Test fun `la carte cache ses groupes experts hors mode expert`() {
        carteAvecTableauDeBord(expert = false)
        // Le repere de position est la derniere carte hors mode expert : en y defilant, on est en bout de liste.
        defileVers(app.getString(R.string.settings_label_gps_marker_style))
        fun presentText(texte: String) =
            compose.onAllNodesWithText(texte, substring = true).fetchSemanticsNodes().isNotEmpty()
        assertFalse("champs affiches", presentText(app.getString(R.string.settings_section_dashboard_fields).uppercase()))
        assertFalse("points d'interet", present(R.string.settings_label_bubble_position))
        assertFalse("profil altimetrique", present(R.string.settings_group_elevation_profile))
    }

    /** Les champs du tableau de bord se reglent sans le mode expert (Luc, 2026-12-22). */
    @Test fun `hors mode expert, le tableau de bord deplie ses champs`() {
        carteAvecTableauDeBord(expert = false)
        val dashboard = app.getString(R.string.settings_sw_track_follow)
        val fieldsHeading = app.getString(R.string.settings_section_dashboard_fields).uppercase()
        defileVers(dashboard)
        assertFalse("replie a l'arrivee", presentLiteral(fieldsHeading))
        compose.onNodeWithText(dashboard).performScrollTo().performClick()
        compose.waitUntil(5_000) { presentLiteral(fieldsHeading) }
        assertTrue("reste allume", runBlocking { app.repository.settings.get()!!.offTrackAlertEnabled })
    }

    /** La distance verticale entre les libelles de deux lignes. */
    private fun distanceBetweenLabels(upperLabel: Int, lowerLabel: Int): Float {
        fun labelCenter(label: Int) = compose.onNodeWithText(app.getString(label), substring = true, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.center.y
        return labelCenter(lowerLabel) - labelCenter(upperLabel)
    }

    /**
     * Hors mode expert, centrage, symbole et alerte ont chacun leur carte, comme les boutons au-dessus ; en
     * mode expert, ils partagent celle du groupe GPS. Deux ecarts de carte separent donc les deux modes.
     */
    @Test fun `hors mode expert, centrage, symbole et alerte sont des cartes separees`() {
        carteAvecTableauDeBord(expert = false)
        defileVers(app.getString(R.string.settings_section_off_track))
        val separateCards = distanceBetweenLabels(R.string.settings_sw_auto_center_button, R.string.settings_section_off_track)
        runBlocking { app.repository.settings.upsert(app.repository.settings.get()!!.copy(expertMode = true)) }
        defileVers(app.getString(R.string.settings_sw_gps_recenter))
        defileVers(app.getString(R.string.settings_section_off_track))
        val singleCard = distanceBetweenLabels(R.string.settings_sw_auto_center_button, R.string.settings_section_off_track)
        // Deux ecarts de carte remplacent deux filets d'un dp.
        val expectedDifference = with(compose.density) { ((MapCardGap - 1.dp) * 2).toPx() }
        assertEquals(expectedDifference, separateCards - singleCard, 2f)
    }

    @Test fun `la carte montre ses groupes experts en mode expert`() {
        carteAvecTableauDeBord(expert = true)
        // Les champs se deplient sous le tableau de bord, ligne a chevron.
        defileVers(app.getString(R.string.settings_sw_track_follow))
        compose.onNodeWithText(app.getString(R.string.settings_sw_track_follow)).performScrollTo().performClick()
        compose.waitForIdle()
        defileVers(app.getString(R.string.settings_section_dashboard_fields).uppercase())
        defileVers(app.getString(R.string.settings_group_pois))
        defileVers(app.getString(R.string.settings_group_elevation_profile))
        assertTrue("profil altimetrique", present(R.string.settings_group_elevation_profile))
    }

    /**
     * Hors mode expert, l'onglet Carte n'a plus ni groupe ni rubrique : une carte par bouton de la carte,
     * dont celle de l'enregistrement, qui ecrit son reglage.
     */
    @Test fun `la carte simple n'a ni groupe ni rubrique, et porte l'interrupteur d'enregistrement`() {
        carteAvecTableauDeBord(expert = false)
        assertFalse("pas de groupe Boutons et gestes", present(R.string.settings_section_map_controls))
        defileVers(app.getString(R.string.settings_sw_recording))
        compose.onNodeWithText(app.getString(R.string.settings_sw_recording)).performClick()
        compose.waitUntil(5_000) { runBlocking { app.repository.settings.get()?.recordingButtonEnabled == false } }
        defileVers(app.getString(R.string.settings_label_gps_marker_style))
        assertFalse("pas de rubrique du repere",
            compose.onAllNodesWithText(app.getString(R.string.settings_group_gps))
                .fetchSemanticsNodes().isNotEmpty())
    }

    /**
     * L'alerte d'eloignement est dans la carte du repere de position : elle se voit tableau de bord eteint,
     * et son accordeon s'ouvre d'un tap.
     */
    @Test fun `en premium, l'alerte d'eloignement s'ouvre sans allumer le tableau de bord`() {
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(true)
            app.repository.settings.upsert(s.copy(expertMode = true, offTrackAlertEnabled = false))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        defileVers(app.getString(R.string.settings_section_off_track))
        assertFalse("replie", present(R.string.settings_sw_off_track_vibrate))
        compose.onNodeWithText(app.getString(R.string.settings_section_off_track)).performScrollTo().performClick()
        compose.waitUntil(5_000) { present(R.string.settings_sw_off_track_vibrate) }
        assertFalse("le tableau de bord reste eteint", runBlocking { app.repository.settings.get()!!.offTrackAlertEnabled })
    }

    /** Les points d'interet allumes : leur ligne a chevron, fermee a l'arrivee, s'ouvre d'un tap. */
    private fun ouvrirPointsInteret() {
        defileVers(app.getString(R.string.settings_sw_poi))
        compose.onNodeWithText(app.getString(R.string.settings_sw_poi), substring = true)
            .performScrollTo().performTouchInput { click(Offset(4f, centerY)) }
        compose.waitForIdle()
    }

    /** Ouvre l'onglet portant ce libelle, une fois l'ecran compose. */
    private fun onglet(res: Int) {
        compose.waitUntil(5_000) { avatars().isNotEmpty() }
        compose.onAllNodesWithText(app.getString(res))[0].performClick()
        compose.waitForIdle()
    }

    /** Ecran des reglages, mode expert allume ou eteint en base. */
    private fun reglagesEnMode(expert: Boolean) {
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(expert)
            app.repository.settings.upsert(s.copy(expertMode = expert, poiEnabled = true))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
    }

    /** Systeme : unites, dossiers, sauvegarde et personnalisation, caches hors mode expert. */
    @Test fun `systeme cache ses reglages experts`() {
        reglagesEnMode(expert = false)
        compose.waitUntil(5_000) { avatars().isNotEmpty() }
        onglet(R.string.settings_tab_general)
        assertFalse("unites", present(R.string.settings_label_units))
        assertFalse("dossiers", present(R.string.settings_section_import_folder))
        assertFalse("sauvegarde", present(R.string.settings_backup_create))
    }

    /** GPS, en mode expert : une rubrique de deux lignes, le recentrage et le symbole, et rien d'autre. */
    @Test fun `la rubrique GPS porte le recentrage et le symbole`() {
        reglagesEnMode(expert = true)
        defileVers(app.getString(R.string.settings_sw_gps_recenter))
        assertTrue(present(R.string.settings_group_gps))
        assertTrue(present(R.string.settings_label_gps_marker_style))
    }

    @Test fun `systeme montre ses reglages experts en mode expert`() {
        reglagesEnMode(expert = true)
        onglet(R.string.settings_tab_general)
        assertTrue("unites", present(R.string.settings_label_units))
        assertTrue("dossiers", present(R.string.settings_section_folders))
        assertTrue("sauvegarde", present(R.string.settings_section_backup))
        assertFalse("titre du menu lateral, supprime", present(R.string.settings_label_side_title))
    }

    /** Le profil altimetrique, en mode expert : la grille, puis des lignes qui se deplient. */
    @Test fun `le profil altimetrique porte la grille, le style du graphique et le calcul`() {
        reglagesEnMode(expert = true)
        defileVers(app.getString(R.string.settings_section_profile_calc))
        assertTrue(present(R.string.settings_profile_grid))
        assertTrue(present(R.string.settings_section_font_sizes))
        assertTrue(present(R.string.settings_section_profile_calc))
    }

    /** L'altimetrie manquante se complete toujours a l'import, mais ne se regle plus dans l'application. */
    @Test fun `l'altimetrie manquante n'est plus dans les reglages`() {
        reglagesEnMode(expert = true)
        defileVers(app.getString(R.string.settings_section_profile_calc))
        assertFalse(presentLiteral("Altimétrie manquante"))
        assertFalse(presentLiteral("Compléter à l'import"))
    }

    /** Le couloir des traces, et en mode expert le complement OpenStreetMap, sous l'interrupteur des points d'interet. */
    @Test fun `les points d'interet deplient leurs reglages dans l'onglet Carte`() {
        reglagesEnMode(expert = false)
        // Hors premium, l'interrupteur parait eteint et ne se deplie pas.
        app.setPremium(true)
        compose.waitForIdle()
        ouvrirPointsInteret()
        defileVers(app.getString(R.string.settings_label_poi_corridor))
        assertTrue("couloir", present(R.string.settings_label_poi_corridor))
        assertFalse("complement OSM hors mode expert", present(R.string.settings_sw_poi_osm))
    }

    @Test fun `le complement OpenStreetMap se deplie sous les points d'interet en mode expert`() {
        reglagesEnMode(expert = true)
        ouvrirPointsInteret()
        defileVers(app.getString(R.string.settings_sw_poi_osm))
        assertTrue(present(R.string.settings_sw_poi_osm))
    }

    /** L'ordre des boutons : itineraire, enregistrement, tableau de bord, points d'interet, recherche, mesure, retouche.
     *  L'alerte d'eloignement n'en est plus : elle est descendue sous le symbole du repere. */
    @Test fun `les interrupteurs de la carte suivent l'ordre voulu`() {
        reglagesEnMode(expert = false)
        fun top(res: Int) = compose.onAllNodesWithText(app.getString(res), substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().first().positionInRoot.y
        // Les boutons gratuits d'abord.
        defileVers(app.getString(R.string.settings_sw_planner))
        val gratuits = listOf(
            R.string.settings_sw_planner, R.string.settings_sw_recording, R.string.settings_sw_track_follow,
            R.string.settings_sw_geocoding, R.string.settings_sw_measure, R.string.settings_sw_track_edit,
        ).map { top(it) }
        assertTrue("gratuits $gratuits", gratuits.zipWithNext().all { (a, b) -> a < b })
    }

    /** Les points d'interet sont dans la zone Premium, sous sa puce, sans la retouche (gratuite), hors premium comme en essai. */
    private fun fonctionsDansLaZone(trial: Boolean) {
        reglagesEnMode(expert = false)
        if (trial) {
            app.setTrialActive()
            compose.waitForIdle()
        }
        defileVers(app.getString(R.string.settings_sw_poi))
        fun top(res: Int) = compose.onAllNodesWithText(app.getString(res), substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().first().positionInRoot.y
        val puce = compose.onAllNodesWithTag("premium_chip", useUnmergedTree = true).fetchSemanticsNodes()
            .maxOf { it.positionInRoot.y }
        val pointsInteret = top(R.string.settings_sw_poi)
        assertTrue("puce $puce, points d'interet $pointsInteret", puce < pointsInteret)
        fun inPremiumZone(res: Int) = compose.onAllNodes(
            hasText(app.getString(res), substring = true) and hasAnyAncestor(hasTestTag("premium_zone")), useUnmergedTree = true,
        ).fetchSemanticsNodes().isNotEmpty()
        assertTrue("points d'interet dans la zone", inPremiumZone(R.string.settings_sw_poi))
        assertFalse("retouche hors de la zone", inPremiumZone(R.string.settings_sw_track_edit))
    }

    @Test fun `hors premium, les fonctions premium sont dans la zone Premium`() = fonctionsDansLaZone(trial = false)

    @Test fun `en essai, les fonctions premium restent dans la zone Premium`() = fonctionsDansLaZone(trial = true)

    /**
     * Un compte premium n'a ni zone ni contour : les interrupteurs reprennent leur ordre d'avant le premium,
     * et l'alerte d'eloignement sa place dans la carte du repere de position (Luc, 2026-12-15).
     */
    @Test fun `en premium, plus de contour et l'ordre d'avant revient`() {
        reglagesEnMode(expert = true)
        assertTrue(
            "ni zone ni puce",
            compose.onAllNodesWithTag("premium_zone", useUnmergedTree = true).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodesWithTag("premium_chip", useUnmergedTree = true).fetchSemanticsNodes().isEmpty(),
        )
        fun top(res: Int) = compose.onAllNodesWithText(app.getString(res), substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().first().positionInRoot.y
        defileVers(app.getString(R.string.settings_sw_track_edit))
        val ordre = listOf(
            R.string.settings_sw_recording, R.string.settings_sw_track_follow, R.string.settings_sw_poi,
            R.string.settings_sw_geocoding, R.string.settings_sw_measure, R.string.settings_sw_track_edit,
        ).map { top(it) }
        assertTrue("ordre $ordre", ordre.zipWithNext().all { (a, b) -> a < b })
        defileVers(app.getString(R.string.settings_section_off_track))
        assertTrue("alerte sous le repere", top(R.string.settings_section_off_track) > top(R.string.settings_sw_gps_recenter))
    }

    /** Systeme : le groupe Bibliotheque regle les statistiques des traces du menu lateral, distance et D+ par defaut. */
    @Test fun `le groupe Bibliotheque regle les statistiques de trace du menu lateral`() {
        reglagesEnMode(expert = false)
        onglet(R.string.settings_tab_general)
        assertTrue(present(R.string.settings_group_library))
        compose.onNodeWithText(app.getString(R.string.settings_section_drawer_track_stats)).performScrollTo().performClick()
        compose.waitUntil(5_000) { present(R.string.info_name_descent) }
        compose.onNodeWithText(app.getString(R.string.info_name_descent)).performScrollTo().performClick()
        compose.waitUntil(5_000) {
            runBlocking { app.repository.settings.get()?.drawerTrackInfos } == "dist,asc,desc"
        }
    }

    /**
     * L'onglet Parcours a quitte l'application : ses reglages (preferences de trace, moteur, services,
     * gestionnaire de couches) se fixent dans l'administration du site. Pas d'onglet, meme pour
     * l'administrateur connecte en mode expert.
     */
    @Test fun `l'onglet Parcours n'existe plus, meme pour l'administrateur en mode expert`() {
        reglagesEnMode(expert = true)
        compose.waitUntil(5_000) { present(R.string.settings_tab_map) }
        assertFalse("onglet Parcours", compose.onAllNodesWithText("Parcours").fetchSemanticsNodes().isNotEmpty())
        assertFalse("preferences du calcul", presentLiteral("Préférences du calcul"))
    }

    /** Systeme, hors mode expert : pas de groupe Enregistrement. */
    @Test fun `le groupe Enregistrement est cache hors mode expert`() {
        reglagesEnMode(expert = false)
        onglet(R.string.settings_tab_general)
        assertFalse(present(R.string.settings_group_recording))
    }

    /** Systeme, en mode expert : un groupe Enregistrement et son interrupteur de reprise, allume (meme segment) par defaut. */
    @Test fun `le groupe Enregistrement regle la reprise apres une pause`() {
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(true)
            app.repository.settings.upsert(s.copy(expertMode = true, recordingResumeMode = "same_segment"))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        onglet(R.string.settings_tab_general)
        assertTrue(present(R.string.settings_group_recording))
        compose.onNodeWithText(app.getString(R.string.recording_resume_same_segment), substring = true)
            .performScrollTo().performClick()
        compose.waitUntil(5_000) { runBlocking { app.repository.settings.get()?.recordingResumeMode == "new_segment" } }
    }

    private fun presentTitle(res: Int) =
        compose.onAllNodesWithText(app.getString(res).uppercase(), substring = true).fetchSemanticsNodes().isNotEmpty()

    /**
     * Les cartes se gerent dans le gestionnaire de couches : l'onglet Carte n'a plus ni leurs lignes ni
     * leurs gestes (importer, telecharger, creer un composite).
     */
    @Test fun `l'onglet Carte n'a plus de lignes de cartes`() {
        reglagesEnMode(expert = false)
        val online = runBlocking { app.repository.providers.all().first() }.first { it.type != "MBTILES" }
        compose.waitUntil(5_000) { present(R.string.settings_label_gps_marker_style) || present(R.string.settings_sw_planner) }
        assertFalse(compose.onAllNodesWithText(online.name).fetchSemanticsNodes().isNotEmpty())
        assertFalse(present(R.string.action_import))
        assertFalse(present(R.string.offline_action_download))
        assertFalse(present(R.string.layer_action_create_composite))
    }

    /** La largeur et l'opacite du panneau se reglent dans son en-tete : plus dans le groupe Presentation. */
    @Test fun `en mode expert, le groupe Presentation n'a plus le gestionnaire de couches`() {
        reglagesEnMode(expert = true)
        compose.waitUntil(5_000) { present(R.string.settings_tab_map) }
        defileVers(app.getString(R.string.settings_sw_scale))
        assertFalse(presentLiteral("Largeur du panneau"))
        assertFalse(presentLiteral("Opacité du panneau"))
    }

    /** La discipline par defaut et l'itineraire hors ligne se deplient sous le calcul d'itineraire. */
    @Test fun `le calcul d'itineraire deplie la discipline et les zones hors ligne`() {
        reglagesEnMode(expert = false)
        defileVers(app.getString(R.string.settings_sw_planner))
        assertFalse("replie a l'arrivee", present(R.string.routing_zones_add))
        compose.onNodeWithText(app.getString(R.string.settings_sw_planner)).performScrollTo().performClick()
        compose.waitUntil(5_000) { present(R.string.settings_section_default_discipline) }
        defileVers(app.getString(R.string.routing_zones_add))
        assertTrue(present(R.string.settings_section_default_discipline))
        assertTrue(presentTitle(R.string.settings_section_offline_routing))
    }

    /**
     * L'itineraire hors ligne est gratuit depuis le 2026-12-21 (Luc) : hors premium, son bloc n'a plus de
     * contour dore, et "Ajouter une zone" ouvre le catalogue des zones au lieu de l'offre premium.
     */
    @Test fun `hors premium, l'itineraire hors ligne est ouvert, sans contour`() {
        reglagesEnMode(expert = false)
        defileVers(app.getString(R.string.settings_sw_planner))
        compose.onNodeWithText(app.getString(R.string.settings_sw_planner)).performClick()
        compose.waitUntil(5_000) { present(R.string.settings_section_default_discipline) }
        defileVers(app.getString(R.string.routing_zones_add))
        val zoneAdd = compose.onNodeWithText(app.getString(R.string.routing_zones_add)).fetchSemanticsNode().boundsInRoot
        val goldZones = compose.onAllNodesWithTag("premium_zone", useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("aucune zone premium autour des zones", goldZones.none { it.boundsInRoot.contains(zoneAdd.center) })
        compose.onNodeWithText(app.getString(R.string.routing_zones_add)).performClick()
        compose.waitUntil(5_000) { present(R.string.routing_zones_available) }
        assertTrue(compose.onAllNodesWithTag("premium_offer").fetchSemanticsNodes().isEmpty())
    }

    /** L'affichage de la carte (echelle, rotation, fonds) n'apparait qu'en mode expert. */
    @Test fun `l'affichage de la carte ne s'ouvre qu'en mode expert`() {
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(false)
            app.repository.settings.upsert(s)
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        defileVers(app.getString(R.string.settings_sw_track_follow))
        assertFalse("cachee hors mode expert", present(R.string.settings_sw_scale))

        runBlocking { app.repository.settings.upsert(app.repository.settings.get()!!.copy(expertMode = true)) }
        defileVers(app.getString(R.string.settings_sw_scale))
        assertTrue("affichee en mode expert", present(R.string.settings_sw_scale))
    }

    /**
     * Le titre du groupe courant se pose sous les onglets des que son titre est passe en haut, et se
     * retire quand on remonte. Sans lui, on regle des curseurs sans savoir a quoi ils se rapportent.
     */
    @Test fun `le groupe courant reste affiche en defilant`() {
        // Les groupes ne sont plus que dans le mode expert (cf. mapTab).
        runBlocking {
            app.repository.ensureSeed()
            val s = app.repository.settings.get() ?: SettingsEntity()
            app.setPremium(true)
            app.repository.settings.upsert(s.copy(expertMode = true))
        }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        compose.waitUntil(5_000) { avatars().isNotEmpty() }
        compose.onAllNodesWithTag("settings_group_bar").assertCountEquals(0)

        // On descend jusqu'a la rubrique GPS, dans le groupe Boutons et gestes : son titre est alors passe
        // au-dessus du bord.
        defileVers(app.getString(R.string.settings_sw_gps_recenter))
        compose.onAllNodesWithTag("settings_group_bar").assertCountEquals(1)
    }

    /** Un tap sur l'avatar ouvre son menu, dans l'ordre voulu par Luc (2026-12-22). */
    @Test fun `l'avatar porte un menu`() {
        runBlocking { app.repository.ensureSeed() }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        compose.onAllNodesWithTag("menu_about").assertCountEquals(0)

        unAppui()
        compose.waitForIdle()
        val tops = listOf("menu_guided_tours", "menu_help", "menu_feedback", "menu_about")
            .map { compose.onNodeWithTag(it).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted().distinct(), tops)
    }

    /** "A propos" dit la version installee, et son bouton ouvre le formulaire Bug ou suggestion. */
    @Test fun `a propos dit la version et ouvre le formulaire`() {
        runBlocking { app.repository.ensureSeed() }
        compose.setContent { MaterialTheme { SettingsScreen(onBack = {}) } }
        compose.waitForIdle()
        unAppui()
        compose.onNodeWithTag("menu_about").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(app.getString(R.string.about_version, BuildConfig.VERSION_NAME)).assertIsDisplayed()
        compose.onNodeWithTag("about_privacy").performClick()
        compose.waitForIdle()
        val opened = org.robolectric.Shadows.shadowOf(app).nextStartedActivity
        assertEquals(android.content.Intent.ACTION_VIEW, opened.action)
        assertTrue("${opened.data}", opened.dataString!!.matches(Regex("https://otakam\\.com/[a-z]{2}/privacy")))
        compose.onNodeWithTag("about_feedback").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("feedback_dialog").assertExists()
        compose.onNodeWithTag("about_feedback").assertDoesNotExist()
    }
}
