package com.otakam.app.ui.poi

import com.otakam.app.ui.tour.SnapshotChangesRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import com.otakam.app.poi.PoiPhoto
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.domain.model.PoiCategory
import com.otakam.app.poi.Poi
import com.otakam.app.ui.mappoint.MeasureState
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * L'infobulle d'un point d'interet, jouee pour de vrai.
 *
 * **Le premier test d'interface de l'application**, et il vise l'endroit ou les plantages sont arrives :
 * un composable qu'on ouvre sur une donnee venue d'un service, dont un champ manque toujours quelque part.
 * Les tests de domaine ne voient rien de cela - ils verifient ce que le service rend, pas ce que l'ecran
 * en fait.
 *
 * **Sur la JVM et non sur un appareil** (cf. TESTS.md) : Robolectric joue la composition entiere, et la
 * CI n'a pas d'emulateur. La contrepartie est connue - rien de ce qui touche MapLibre ne peut etre
 * compose ici, ses bibliotheques natives ne se chargeant pas sur la JVM.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class PoiBubbleUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()

    private val fontaine = Poi(
        uuid = "osm:node/1", label = "", lat = 45.2, lon = 5.7, category = PoiCategory.WATER,
    )
    private val camping = Poi(
        uuid = "dt:1", label = "Camping du Drac", lat = 45.2, lon = 5.7, category = PoiCategory.CAMPINGS,
        city = "Grenoble", webUrl = "https://exemple.fr",
    )

    private fun ouvre(
        poi: Poi,
        onOpenWeb: (String) -> Unit = {},
        onSetStart: () -> Unit = {},
        onSetEnd: () -> Unit = {},
        onAddStep: () -> Unit = {},
        onClose: () -> Unit = {},
        showPositionRow: Boolean = true,
        positionMeasure: MeasureState? = null,
        pointMeasure: MeasureState? = null,
        onDistanceFromPosition: () -> Unit = {},
        onDistanceFromPoint: () -> Unit = {},
        townAt: suspend (Double, Double) -> String? = { _, _ -> null },
    ) = compose.setContent {
        PoiBubble(
            poi, onOpenWeb, onSetStart, onSetEnd, onAddStep, onClose,
            profileLabel = "Gravel",
            showPositionRow = showPositionRow,
            positionMeasure = positionMeasure,
            pointMeasure = pointMeasure,
            onDistanceFromPosition = onDistanceFromPosition,
            onDistanceFromPoint = onDistanceFromPoint,
            townAt = townAt,
        )
    }

    @Test fun `le nom du lieu et sa categorie s'affichent`() {
        ouvre(camping)
        compose.onNodeWithText("Camping du Drac").assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.poi_one_campings)).assertIsDisplayed()
    }

    /**
     * Un lieu SANS NOM prend celui de sa categorie.
     *
     * C'est le cas courant depuis qu'OpenStreetMap complete la couche : une fontaine ou des toilettes n'y
     * portent presque jamais de nom, et l'infobulle s'ouvrait sur un titre vide.
     */
    @Test fun `un lieu sans nom porte le nom de sa categorie`() {
        ouvre(fontaine)
        // Une seule fois, en titre et au singulier : l'etiquette du dessous repetait les memes mots.
        compose.onAllNodesWithText(ctx.getString(R.string.poi_one_water)).assertCountEquals(1)
        compose.onAllNodesWithText(ctx.getString(R.string.poi_cat_water)).assertCountEquals(0)
        compose.onAllNodesWithContentDescription(ctx.getString(R.string.poi_google_maps)).assertCountEquals(1)
    }

    /** Les trois actions d'itineraire sont la, et chacune appelle la sienne. */
    @Test fun `les trois actions d'itineraire repondent`() {
        val appels = mutableListOf<String>()
        ouvre(camping,
            onSetStart = { appels += "depart" },
            onSetEnd = { appels += "arrivee" },
            onAddStep = { appels += "etape" })
        compose.onNodeWithText(ctx.getString(R.string.poi_set_start)).performClick()
        compose.onNodeWithText(ctx.getString(R.string.poi_set_end)).performClick()
        compose.onNodeWithText(ctx.getString(R.string.poi_add_step)).performClick()
        assertEquals(listOf("depart", "arrivee", "etape"), appels)
    }

    /** Le nom mene au site du lieu quand il en publie un. */
    @Test fun `le nom ouvre le site du lieu`() {
        var ouvert: String? = null
        ouvre(camping, onOpenWeb = { ouvert = it })
        compose.onNodeWithText("Camping du Drac").performClick()
        assertEquals("https://exemple.fr", ouvert)
    }

    /**
     * Le "G" mene a la fiche Google Maps du lieu : la recherche vise son NOM et sa commune.
     *
     * Les seules coordonnees ouvriraient une epingle posee au milieu de rien, la ou un nom tombe sur la
     * fiche - horaires, telephone, avis, photos -, tout ce que l'infobulle ne cherche pas a reproduire.
     */
    @Test fun `le G ouvre la fiche Google Maps du lieu`() {
        var ouvert: String? = null
        ouvre(camping, onOpenWeb = { ouvert = it })
        compose.onNodeWithContentDescription(ctx.getString(R.string.poi_google_maps)).performClick()
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=Camping+du+Drac%2C+Grenoble", ouvert)
    }

    /** Un restaurant d'OpenStreetMap n'a souvent pas de commune : elle est demandee au toucher du "G", sans quoi
     *  Google cherche le nom dans le monde entier. */
    @Test fun `le G cherche la commune qui manque`() {
        val opened = mutableListOf<String>()
        val asked = mutableListOf<Pair<Double, Double>>()
        ouvre(camping.copy(label = "Le Tunnel", city = null), onOpenWeb = { opened += it },
            townAt = { lon, lat -> asked += lon to lat; "Saillans" })
        compose.waitForIdle()
        assertTrue("rien n'est demande a l'ouverture de la bulle", asked.isEmpty())
        compose.onNodeWithTag("poi_google_maps").performClick()
        compose.waitUntil(5_000) { opened.isNotEmpty() }
        assertEquals(listOf(5.7 to 45.2), asked)
        assertEquals(listOf("https://www.google.com/maps/search/?api=1&query=Le+Tunnel%2C+Saillans"), opened)
    }

    /** Sans commune trouvee, l'endroit exact plutot que la fiche d'un homonyme. */
    @Test fun `sans commune, le G ouvre les coordonnees`() {
        val opened = mutableListOf<String>()
        ouvre(camping.copy(city = null), onOpenWeb = { opened += it }, townAt = { _, _ -> error("reseau") })
        compose.onNodeWithTag("poi_google_maps").performClick()
        compose.waitUntil(5_000) { opened.isNotEmpty() }
        assertEquals(listOf("https://www.google.com/maps/search/?api=1&query=45.200000%2C5.700000"), opened)
    }

    /** Un geocodeur muet ne retient pas l'ouverture, et un second toucher n'ouvre pas deux fois. */
    @Test fun `un geocodeur muet n'empeche pas d'ouvrir Google Maps`() {
        val opened = mutableListOf<String>()
        ouvre(camping.copy(city = null), onOpenWeb = { opened += it }, townAt = { _, _ -> awaitCancellation() })
        repeat(2) { compose.onNodeWithTag("poi_google_maps").performClick() }
        compose.waitUntil(10_000) { opened.isNotEmpty() }
        compose.waitForIdle()
        assertEquals(1, opened.size)
    }

    /** Un lieu sans nom retombe sur ses coordonnees : c'est encore l'endroit exact, simplement sans
     *  fiche - une fontaine n'en a pas. */
    @Test fun `un lieu sans nom mene a ses coordonnees`() {
        var ouvert: String? = null
        ouvre(fontaine, onOpenWeb = { ouvert = it })
        compose.onNodeWithContentDescription(ctx.getString(R.string.poi_google_maps)).performClick()
        assertEquals("https://www.google.com/maps/search/?api=1&query=45.200000%2C5.700000", ouvert)
    }

    /** Sans site, le nom ne mene nulle part : un tap dessus ne doit rien declencher, ni planter. */
    @Test fun `sans site, le nom ne declenche rien`() {
        var ouvert: String? = null
        ouvre(camping.copy(webUrl = null), onOpenWeb = { ouvert = it })
        compose.onNodeWithText("Camping du Drac").performClick()
        assertTrue(ouvert == null)
    }

    @Test fun `la croix referme l'infobulle`() {
        var ferme = false
        ouvre(camping, onClose = { ferme = true })
        compose.onNodeWithContentDescriptionRes(R.string.action_close).performClick()
        assertTrue(ferme)
    }

    // ---------- Les deux mesures de distance ----------

    /**
     * **Elles manquaient ici**, et c'est le signalement qui les y amene : un point d'interet est un endroit
     * sur la carte au meme titre qu'un point designe du doigt, et l'on se pose devant lui exactement la
     * meme question - a quelle distance est-il, et par ou. Il fallait refermer la bulle et refaire un appui
     * long a cote du marqueur pour l'obtenir.
     */
    @Test fun `les deux mesures de distance repondent`() {
        val appels = mutableListOf<String>()
        ouvre(camping,
            onDistanceFromPosition = { appels += "position" },
            onDistanceFromPoint = { appels += "point" })
        compose.onNodeWithText(ctx.getString(R.string.geocode_distance_from_position)).performClick()
        compose.onNodeWithText(ctx.getString(R.string.geocode_distance_from_point)).performClick()
        assertEquals(listOf("position", "point"), appels)
    }

    /**
     * La localisation eteinte dans le telephone, la ligne disparait : une mesure depuis une position
     * inconnue ne partirait jamais, et proposer un geste qu'on ne peut pas honorer ne vaut rien.
     *
     * "Depuis un point", elle, reste : elle ne demande que la carte.
     */
    @Test fun `sans capteur, la mesure depuis la position ne s'affiche pas`() {
        ouvre(camping, showPositionRow = false)
        compose.onAllNodesWithText(ctx.getString(R.string.geocode_distance_from_position))
            .assertCountEquals(0)
        compose.onNodeWithText(ctx.getString(R.string.geocode_distance_from_point)).assertIsDisplayed()
    }

    /** Une mesure aboutie affiche sa distance et sa duree sous son libelle. */
    @Test fun `une mesure aboutie affiche son resultat`() {
        ouvre(camping, positionMeasure = MeasureState.Done(12_300.0, 3_600.0))
        compose.onNodeWithText(ctx.getString(R.string.geocode_distance_from_position)).assertIsDisplayed()
        compose.onAllNodesWithText("12,3 km", substring = true).assertCountEquals(1)
    }

    /** Aucun itineraire : le dire, plutot que de laisser la ligne muette apres un tap. */
    @Test fun `une mesure sans itineraire le dit`() {
        ouvre(camping, pointMeasure = MeasureState.Failed)
        compose.onNodeWithText(ctx.getString(R.string.geocode_no_route)).assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onNodeWithContentDescriptionRes(res: Int) =
        onNode(androidx.compose.ui.test.hasContentDescription(ctx.getString(res)))

    /**
     * Le G de la fiche Google se pose contre le bord droit de la bulle, meme a cote d'une categorie courte :
     * la pastille et un vide se partageaient la ligne a parts egales, et le G tombait au milieu.
     */
    @Test fun `le G se pose contre le bord droit`() {
        ouvre(fontaine)
        compose.waitForIdle()
        val densite = ctx.resources.displayMetrics.density
        val g = compose.onNodeWithTag("poi_google_maps").fetchSemanticsNode().boundsInRoot
        val bord = com.otakam.app.ui.points.InfoBubbleWidth.value - 16f
        assertTrue("le G touche le bord droit : ${g.right / densite} pour $bord", g.right / densite >= bord - 1f)
    }

    @Test fun `a DATAtourisme place shows its producer, date and photo credit`() {
        ouvre(camping.copy(imageUrl = "https://exemple.fr/a.jpg", imageCredit = "Jean", producer = "OT Grenoble", updatedOn = "2026-12-21"))
        compose.onNodeWithText("Photo : Jean").assertIsDisplayed()
        compose.onNodeWithText(ctx.getString(R.string.poi_source_dated, "OT Grenoble, DATAtourisme", localizedDate("2026-12-21"))).assertIsDisplayed()
    }

    /** Une fiche gardee avant la mise a jour n'a ni producteur ni date : la source reste citee. */
    @Test fun `an old cached place still names its source`() {
        ouvre(camping)
        compose.onNodeWithText("Source : DATAtourisme").assertIsDisplayed()
    }

    @Test fun `an OpenStreetMap or bundled place does not claim DATAtourisme`() {
        assertTrue(camping.isFromDatatourisme)
        assertEquals(false, fontaine.isFromDatatourisme)
        assertEquals(false, com.otakam.app.poi.SwimmingSpots.parse(sequenceOf("Lac\t42.0\t-2.0")).single().isFromDatatourisme)
        ouvre(fontaine)
        compose.onAllNodesWithText("DATAtourisme", substring = true).assertCountEquals(0)
    }

    @Test fun `une photo montre son credit et s'agrandit`() {
        ouvre(camping.copy(imageUrl = "https://exemple.fr/a.jpg", photo = PoiPhoto("a.jpg", 8, "Jean", "CC BY-SA 4.0")))
        compose.onNodeWithText("Jean, CC BY-SA 4.0").assertIsDisplayed()
        compose.onAllNodesWithText(ctx.getString(poiCategoryNameRes(PoiCategory.CAMPINGS))).assertCountEquals(0)
        compose.onNodeWithContentDescription(ctx.getString(R.string.action_expand_image))
            // Robolectric ne rend pas le toucher a un bouton decoupe en rond.
            .performSemanticsAction(SemanticsActions.OnClick)
        // La croix de la bulle, et celle du plein ecran.
        compose.onAllNodesWithContentDescription(ctx.getString(R.string.action_close)).assertCountEquals(2)
    }
}
