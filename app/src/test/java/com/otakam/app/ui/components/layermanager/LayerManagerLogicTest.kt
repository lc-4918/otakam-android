package com.otakam.app.ui.components.layermanager

import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce que decide le gestionnaire de couches sans rien dessiner. */
class LayerManagerLogicTest {

    private val osm = ProviderEntity("osm", "OpenStreetMap", "Monde", "XYZ", "https://tile/{z}/{x}/{y}.png", sortOrder = 2)
    private val scan25 = ProviderEntity("plan_ign", "Scan 25", "Pays", "WMTS", "https://ign", sortOrder = 1)
    private val waymarked = ProviderEntity("wm", "Waymarked", "Overlays", "XYZ", "https://wm", transparent = true, sortOrder = 3)
    private val relief = ProviderEntity("dem", "Relief", "Relief", "DEM", "https://dem", sortOrder = 0)
    private val offline = ProviderEntity("mb_1", "Vallee", "Local", "MBTILES", "vallee.mbtiles", sortOrder = 1000, builtin = false)
    private val disabled = ProviderEntity("off", "Eteinte", "Monde", "XYZ", "https://off", enabled = false, sortOrder = 0)
    private val composite = CompositeEntity(id = 7, name = "Relief + Scan", backgroundProviderId = "plan_ign",
        foregroundProviderId = "dem", sortOrder = 2)
    private val providers = listOf(osm, scan25, waymarked, relief, offline, disabled)

    @Test fun `la page principale montre les cartes activees, sans le relief, a rang de cochage egal dans l'ordre range`() {
        val keys = mainPageItems(providers, listOf(composite, composite.copy(id = 8, enabled = false))).map { it.key }
        assertEquals(listOf("provider:plan_ign", "provider:osm", "composite:7", "provider:wm", "provider:mb_1"), keys)
    }

    @Test fun `la page principale suit l'ordre de cochage, Otakam compris`() {
        // Otakam glisse en 3e place garde cette place : il n'est plus fixe en tete.
        val otakam = ProviderEntity("otakam", "Otakam", "Monde", "VECTOR", "https://otakam", sortOrder = 0, checkedOrder = 3)
        val keys = mainPageItems(
            listOf(osm.copy(checkedOrder = 4), scan25.copy(checkedOrder = 1), otakam, offline.copy(checkedOrder = 2)),
            listOf(composite.copy(checkedOrder = 5)),
        ).map { it.key }
        assertEquals(listOf("provider:plan_ign", "provider:mb_1", "provider:otakam", "provider:osm", "composite:7"), keys)
    }

    @Test fun `apres l'installation, Otakam est en tete`() {
        // Le semis : rang de cochage 0 partout, Otakam premier des pages de cartes.
        val seeded = com.otakam.app.data.seed.Providers.defaults()
        val first = mainPageItems(seeded, emptyList()).first().key
        assertEquals("provider:otakam", first)
    }

    @Test fun `sans Otakam actif, la premiere carte cochee est en tete`() {
        val otakam = ProviderEntity("otakam", "Otakam", "Monde", "VECTOR", "https://otakam", enabled = false)
        val keys = mainPageItems(listOf(otakam, osm.copy(checkedOrder = 2), scan25.copy(checkedOrder = 5)), emptyList())
            .map { it.key }
        assertEquals(listOf("provider:osm", "provider:plan_ign"), keys)
    }

    @Test fun `une carte prend un rang de cochage quand on l'active, pas quand on la modifie`() {
        assertTrue(becomesChecked(wasEnabled = false, isEnabled = true))
        assertTrue(becomesChecked(wasEnabled = null, isEnabled = true))
        assertFalse(becomesChecked(wasEnabled = true, isEnabled = true))
        assertFalse(becomesChecked(wasEnabled = false, isEnabled = false))
        assertFalse(becomesChecked(wasEnabled = true, isEnabled = false))
    }

    @Test fun `a rang egal, un fond passe avant un composite`() {
        val keys = mainPageItems(listOf(osm), listOf(composite)).map { it.key }
        assertEquals(listOf("provider:osm", "composite:7"), keys)
    }

    @Test fun `les cartes en ligne se partagent entre Monde et Pays, relief parmi le Monde`() {
        val world = catalogItems(CatalogTab.ONLINE, OnlineScope.WORLD, providers, listOf(composite)).map { it.key }
        val country = catalogItems(CatalogTab.ONLINE, OnlineScope.COUNTRY, providers, listOf(composite)).map { it.key }
        assertEquals(listOf("provider:dem", "provider:off", "provider:osm", "provider:wm"), world)
        assertEquals(listOf("provider:plan_ign"), country)
    }

    @Test fun `les pages hors ligne et composites montrent aussi les cartes desactivees`() {
        assertEquals(listOf("provider:mb_1"),
            catalogItems(CatalogTab.OFFLINE, OnlineScope.WORLD, providers, emptyList()).map { it.key })
        val inactive = composite.copy(enabled = false)
        assertEquals(listOf("composite:7"),
            catalogItems(CatalogTab.COMPOSITES, OnlineScope.WORLD, providers, listOf(inactive)).map { it.key })
    }

    @Test fun `un composite retient l'identifiant de fond de sa carte`() {
        assertEquals(com.otakam.app.map.compositeBasemapId(7), LayerItem.Composite(composite).basemapId)
        assertEquals("osm", LayerItem.Provider(osm).basemapId)
    }

    @Test fun `chaque carte a sa phrase`() {
        assertEquals(MapDescription.OnlineWorld, describe(LayerItem.Provider(osm)))
        assertEquals(MapDescription.OnlineCountry, describe(LayerItem.Provider(scan25)))
        assertEquals(MapDescription.OnlineTransparent, describe(LayerItem.Provider(waymarked)))
        assertEquals(MapDescription.Offline(1234L), describe(LayerItem.Provider(offline), 1234L))
        assertEquals(MapDescription.Offline(null), describe(LayerItem.Provider(offline)))
        assertEquals(MapDescription.Composite(2), describe(LayerItem.Composite(composite)))
    }

    @Test fun `tabs share the row equally while the longest label fits`() {
        val labels = listOf(60, 80, 90)
        assertEquals(listOf(100, 100, 100), tabSlotWidths(availablePx = 300, labelWidthsPx = labels, itemPaddingPx = 10))
        assertEquals(emptyList<Int>(), tabSlotWidths(0, emptyList(), 10))
    }

    /** L'espagnol : "Sin conexion" depasse le tiers de la rangee, les deux autres lui laissent la place. */
    @Test fun `a long label takes room from the shorter ones`() {
        val slots = tabSlotWidths(availablePx = 240, labelWidthsPx = listOf(50, 90, 50), itemPaddingPx = 10)!!
        assertEquals(listOf(66, 106, 66), slots)
        assertTrue(slots.sum() <= 240)
    }

    @Test fun `labels wider than the row do not fit`() {
        assertEquals(null, tabSlotWidths(availablePx = 219, labelWidthsPx = listOf(50, 90, 50), itemPaddingPx = 10))
    }

    @Test fun `deplacer un element dans une liste`() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), list.moved(0, 2))
        assertEquals(listOf("d", "a", "b", "c"), list.moved(3, 0))
        assertEquals(list, list.moved(1, 1))
        assertEquals(list, list.moved(5, 0))
    }

    @Test fun `le bouton du relief ne parait que si un fond de relief est active`() {
        assertTrue(reliefAvailable(listOf(osm, relief)))
        assertFalse(reliefAvailable(listOf(osm, relief.copy(enabled = false))))
        assertFalse(reliefAvailable(listOf(osm)))
    }

    @Test fun `l'etat de deux couches superposees`() {
        assertEquals(ThumbnailState.LOADING, combinedThumbnailState(ThumbnailState.LOADING, ThumbnailState.IMAGE))
        assertEquals(ThumbnailState.IMAGE, combinedThumbnailState(ThumbnailState.MISSING, ThumbnailState.IMAGE))
        assertEquals(ThumbnailState.MISSING, combinedThumbnailState(ThumbnailState.MISSING, ThumbnailState.MISSING))
    }

    @Test fun `le fichier d'une carte hors ligne`() {
        val dir = java.io.File("/cartes")
        assertEquals(java.io.File("/cartes/vallee.mbtiles"), mbtilesFileOf(offline, dir))
        assertEquals(java.io.File("/ailleurs/a.mbtiles"), mbtilesFileOf(offline.copy(urlTemplate = "mbtiles:///ailleurs/a.mbtiles"), dir))
    }

    @Test fun `la carte en grand dessine le fond, ou les deux couches d'un composite`() {
        assertEquals(ExpandedMapPlan(osm, null, 1f, null), expandedMapPlan(LayerItem.Provider(osm), providers))
        val plan = expandedMapPlan(LayerItem.Composite(composite.copy(foregroundProviderId = "wm", foregroundOpacity = 0.4f)), providers)!!
        assertEquals(scan25, plan.base)
        assertEquals(waymarked, plan.overlay)
        assertEquals(0.4f, plan.overlayOpacity)
    }

    @Test fun `un composite au relief en premier plan le pose en ombrage`() {
        val plan = expandedMapPlan(LayerItem.Composite(composite), providers)!!
        assertEquals(scan25, plan.base)
        assertEquals(null, plan.overlay)
        assertEquals(relief, plan.dem)
    }

    @Test fun `le relief seul ne s'ouvre pas en grand`() {
        assertEquals(null, expandedMapPlan(LayerItem.Provider(relief), providers))
    }

    @Test fun `l'AF3V restauree est sur la page Pays, avec la France, apres les fonds de l'IGN`() {
        val shipped = com.otakam.app.data.seed.Providers.defaults()
        val seeded = shipped + com.otakam.app.data.seed.Providers.retired().map { it.copy(sortOrder = shipped.size) }
        val af3v = seeded.first { it.id == "af3v" }
        assertEquals("fr", com.otakam.app.map.flagCodeFor(af3v))
        assertTrue(isCountryMap(af3v))
        val countryKeys = catalogItems(CatalogTab.ONLINE, OnlineScope.COUNTRY, seeded, emptyList()).map { it.key }
        assertEquals(listOf("provider:plan_ign", "provider:ign_ortho", "provider:af3v"), countryKeys.take(3))
        val worldKeys = catalogItems(CatalogTab.ONLINE, OnlineScope.WORLD, seeded, emptyList()).map { it.key }
        assertFalse("provider:af3v" in worldKeys)
    }

    @Test fun `la page Pays suit l'ordre choisi, France, Espagne, Belgique, Suisse puis par proximite`() {
        val shuffled = com.otakam.app.data.seed.Providers.defaults().shuffled(java.util.Random(7))
        val codes = catalogItems(CatalogTab.ONLINE, OnlineScope.COUNTRY, shuffled, emptyList())
            .map { com.otakam.app.map.flagCodeFor((it as LayerItem.Provider).provider) }
        // La France a deux cartes, qui se suivent : Plan IGN et photos aeriennes.
        assertEquals(listOf("fr", "fr", "es", "ch", "de"), codes.take(5))
        assertEquals(CountryPageOrder.filter { it in codes }, codes.distinct())
    }

    @Test fun `les cartes retirees ne font plus partie des cartes livrees`() {
        val ids = com.otakam.app.data.seed.Providers.defaults().map { it.id }
        com.otakam.app.data.db.MigrationSql.RETIRED_BASEMAP_IDS.forEach { assertFalse(it, it in ids) }
    }

    // ---------------- Largeur du panneau ----------------

    @Test fun `la page principale et les pages de cartes ont chacune leur largeur`() {
        assertEquals(50, layerPanelWidthPct(catalogOpen = false, mainWidthPct = 50, catalogWidthPct = 74))
        assertEquals(74, layerPanelWidthPct(catalogOpen = true, mainWidthPct = 50, catalogWidthPct = 74))
    }

    @Test fun `une largeur hors bornes est ramenee entre 40 et 100 %`() {
        assertEquals(40, layerPanelWidthPct(catalogOpen = false, mainWidthPct = 10, catalogWidthPct = 74))
        assertEquals(100, layerPanelWidthPct(catalogOpen = true, mainWidthPct = 50, catalogWidthPct = 140))
    }

    @Test fun `les largeurs par defaut sont 50 et 74 %, l'opacite 100 %`() {
        assertEquals(50, LayerPanelBounds.DefaultMainWidthPct)
        assertEquals(74, LayerPanelBounds.DefaultCatalogWidthPct)
        assertEquals(100, LayerPanelBounds.DefaultOpacityPct)
    }

    @Test fun `le nombre de colonnes est celui de GridCells Adaptive`() {
        // 78 dp a 3 px/dp = 234 px, ecart de 24 px : une tuile tant que deux n'entrent pas.
        assertEquals(1, adaptiveColumnCount(width = 480, minSize = 234, spacing = 24))
        assertEquals(2, adaptiveColumnCount(width = 492, minSize = 234, spacing = 24))
        assertEquals(2, adaptiveColumnCount(width = 737, minSize = 234, spacing = 24))
        assertEquals(3, adaptiveColumnCount(width = 750, minSize = 234, spacing = 24))
        assertEquals("jamais moins d'une colonne", 1, adaptiveColumnCount(width = 10, minSize = 234, spacing = 24))
    }

    @Test fun `les cellules se partagent la largeur, le reste sur les premieres`() {
        assertEquals(listOf(239, 239), equalCellSizes(availableSize = 502, count = 2, spacing = 24))
        assertEquals(listOf(240, 239), equalCellSizes(availableSize = 503, count = 2, spacing = 24))
        assertEquals(listOf(500), equalCellSizes(availableSize = 500, count = 1, spacing = 24))
    }

    @Test fun `la mosaique des cartes prend d'emblee les colonnes de sa largeur finale`() {
        val density = androidx.compose.ui.unit.Density(3f)
        // Panneau a 50 % d'un ecran de 1080 px (480 px utiles) : une colonne en Adaptive, deux a la largeur
        // finale de 74 % (739 px utiles).
        val columns = ColumnsAtFinalWidth(GridTileMinSize) { 739 }
        val sizes = with(columns) { density.calculateCrossAxisCellSizes(480, 24) }
        assertEquals(listOf(228, 228), sizes)
        // Sans largeur finale connue, comme Adaptive.
        val unknown = ColumnsAtFinalWidth(GridTileMinSize) { 0 }
        assertEquals(listOf(480), with(unknown) { density.calculateCrossAxisCellSizes(480, 24) })
    }

    @Test fun `les cartes ne glissent vers leur place que pendant un rangement au doigt`() {
        assertTrue(reorderPlacementSpec(dragging = true) != null)
        assertEquals("panneau qui se resserre : les tuiles suivent leur place sans retard", null,
            reorderPlacementSpec(dragging = false))
    }
}
