package com.otakam.app.data.seed

import com.otakam.app.map.MapAttribution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Integrite du catalogue de fonds livre avec l'app : une faute ici ne se voit qu'a l'execution,
 *  sur une installation neuve, sous forme de carte grise. */
class ProvidersTest {
    private val all = Providers.defaults()

    /** Les licences demandent une mention sur la carte : aucune carte livree ne doit en manquer. */
    @Test fun `every shipped map names its sources`() {
        all.forEach { provider ->
            val credits = MapAttribution.credits(listOf(provider))
            assertTrue("${provider.id} : aucune source", credits.isNotEmpty())
            credits.flatMap(MapAttribution::segments).forEach { segment ->
                assertTrue("${provider.id} : balise visible dans ${segment.text}", '<' !in segment.text && '{' !in segment.text)
            }
        }
    }

    @Test fun `maps drawn from OpenStreetMap link to its copyright page`() {
        listOf("otakam", "osm", "openfreemap", "freemap_outdoor").forEach { id ->
            val urls = MapAttribution.credits(all.filter { it.id == id }).flatMap(MapAttribution::segments).map { it.url }
            assertTrue(id, "https://www.openstreetmap.org/copyright" in urls)
        }
    }

    @Test fun `les identifiants sont uniques`() {
        val ids = all.map { it.id }
        assertEquals("ids dupliques : " + ids.groupBy { it }.filterValues { it.size > 1 }.keys,
            ids.size, ids.toSet().size)
    }

    @Test fun `les ordres de tri sont uniques et contigus`() {
        val orders = all.map { it.sortOrder }.sorted()
        assertEquals(orders.size, orders.toSet().size)
        assertEquals((0 until all.size).toList(), orders)
    }

    @Test fun `les types sont ceux que StyleBuilder sait traiter`() {
        val connus = setOf("XYZ", "WMS", "WMTS", "VECTOR", "MBTILES", "PMTILES", "DEM")
        all.forEach { assertTrue("${it.id} : type ${it.type}", it.type in connus) }
    }

    @Test fun `les groupes sont ceux que le gestionnaire affiche`() {
        val connus = setOf("Monde", "Pays", "Overlays", "Local", "Relief")
        all.forEach { assertTrue("${it.id} : groupe ${it.groupName}", it.groupName in connus) }
    }

    /** Android bloque le trafic en clair : un fond en http resterait gris sans message. */
    @Test fun `toutes les URL sont en https`() {
        all.forEach { assertTrue("${it.id} : ${it.urlTemplate}", it.urlTemplate.startsWith("https://")) }
    }

    /** Un gabarit doit etre developpable par TileUrl, sinon la tuile est demandee telle quelle. */
    @Test fun `chaque fond tuile porte un gabarit exploitable`() {
        all.filter { it.type in setOf("XYZ", "WMS", "WMTS") }.forEach { p ->
            val xyz = p.urlTemplate.contains("{z}") && p.urlTemplate.contains("{x}") && p.urlTemplate.contains("{y}")
            val bbox = p.urlTemplate.contains("{bbox-epsg-3857}")
            assertTrue("${p.id} : ni {z}/{x}/{y} ni {bbox-epsg-3857}", xyz || bbox)
        }
    }

    @Test fun `un fond a jeton s declare ses sous-domaines`() {
        all.filter { it.urlTemplate.contains("{s}") }.forEach {
            assertTrue("${it.id} : {s} sans subdomains", !it.subdomains.isNullOrBlank())
        }
    }

    @Test fun `un fond a jeton KEY declare un champ de cle`() {
        all.filter { it.urlTemplate.contains("{KEY}") }.forEach {
            assertTrue("${it.id} : {KEY} sans apiKey", it.apiKey != null)
        }
    }

    @Test fun `les zooms sont coherents`() {
        all.forEach {
            assertTrue("${it.id} : minZoom ${it.minZoom}", it.minZoom in 0..22)
            assertTrue("${it.id} : maxZoom ${it.maxZoom}", it.maxZoom in 0..22)
            assertTrue("${it.id} : min > max", it.minZoom <= it.maxZoom)
        }
    }

    @Test fun `le fond par defaut existe bien dans le catalogue`() {
        // SettingsEntity.defaultBasemapId vaut "osm" : sans ce fond, l'app demarrerait sans carte.
        assertTrue(all.any { it.id == "osm" })
    }

    /** Un seul fond DEM : tout le code le cherche par son type, pas par son id (cf. buildStyle). Il est
     *  liste d'entree, contrairement aux autres fonds decoches : son "enabled" ne dit que sa presence dans
     *  le gestionnaire, et l'ombrage lui-meme s'allume d'un tap (settings.hillshadeOn, faux par defaut). */
    @Test fun `un seul fond de relief, liste des l'entree`() {
        val dem = all.filter { it.type == "DEM" }
        assertEquals(1, dem.size)
        assertTrue("le relief doit figurer dans le gestionnaire", dem.first().enabled)
    }

    /** Le drapeau dit deja le pays : le repeter dans le nom volait la moitie de la ligne du gestionnaire.
     *  Un nom ajoute plus tard avec son pays devant passerait inapercu sans ce test. */
    @Test fun `aucun fond pays ne repete son pays dans son nom`() {
        val pays = listOf("France", "Espagne", "Hongrie", "Slovaquie", "Autriche", "Norvège", "Belgique",
            "Suède", "Croatie", "Suisse", "Allemagne", "Finlande", "Slovénie", "Tchéquie", "Royaume-Uni",
            "Pologne", "Portugal")
        all.filter { it.groupName == "Pays" }.forEach { p ->
            pays.forEach { assertTrue("${p.id} : \"$it\" dans \"${p.name}\"", it !in p.name) }
        }
    }

    @Test fun `les surcouches sont declarees transparentes`() {
        all.filter { it.groupName == "Overlays" }.forEach {
            assertTrue("${it.id} : surcouche non transparente", it.transparent)
        }
    }

    /** Le fond AF3V inaugure le mecanisme de legende (cf. migration 18-19). */
    @Test fun `le fond af3v porte sa legende et ses trois couches`() {
        val af3v = Providers.retired().first { it.id == "af3v" }
        assertEquals("legends/af3v.png", af3v.legendAsset)
        assertTrue(af3v.urlTemplate.contains("LAYERS=voie_cyclable,segment_cyclable,poi_travaux"))
        assertTrue(af3v.transparent)
        assertEquals(20, af3v.maxZoom)
    }

    /** Sans accord ecrit de leur fournisseur, ou abandonnees par lui (Freemap), ces cartes ne sont plus livrees. */
    @Test fun `the retired maps are no longer shipped`() {
        val retiredIds = Providers.retired().map { it.id }
        assertEquals(setOf("af3v", "way_mtb", "way_cycle", "hu", "sk"), retiredIds.toSet())
        assertTrue(all.none { it.id in retiredIds })
        assertTrue(all.none { provider -> listOf("af3v.org", "waymarkedtrails", "turistautak", "//tiles.freemap.sk").any { it in provider.urlTemplate } })
    }

    /** Ce que Freemap Slovakia demande (courriel du 2026-12-24) : licence, page des sources, et rien au-dela du zoom 18. */
    @Test fun `Freemap Outdoor follows the written agreement`() {
        val freemap = all.single { it.id == "freemap_outdoor" }
        assertEquals(18, freemap.maxZoom)
        val segments = MapAttribution.credits(listOf(freemap)).flatMap(MapAttribution::segments)
        assertTrue(segments.any { "CC BY-SA 4.0" in it.text })
        assertTrue("https://outdoor.tiles.freemap.sk/licenses" in segments.map { it.url })
    }

    /** Une ancienne liste de cartes restauree les remet avec leur source. */
    @Test fun `the retired maps keep their attribution and legend`() {
        Providers.retired().forEach { assertEquals(it.id, it.attribution, Providers.attributionOf(it.id)) }
        assertEquals("legends/af3v.png", Providers.legendAssetOf("af3v"))
    }

    /** Le Basemap Control ne liste que les fonds actifs : la liste ci-dessous est ce que voit un nouvel
     *  utilisateur. Un "enabled = false" oublie sur un fond ajoute la rallongerait sans qu'on le remarque. */
    @Test fun `seuls sept fonds sont actifs d entree`() {
        assertEquals(
            // Le fond Otakam en tete, gratuit, puis le satellite du monde. Le relief se pose entre les fonds mondiaux
            // et les fonds nationaux, d'ou sa place ici.
            listOf("otakam", "osm", "s2cloudless", "dem_terrarium", "plan_ign", "ign_ortho", "ign_es"),
            all.filter { it.enabled }.map { it.id },
        )
    }

    /** Une carte vectorielle en ligne du monde, transparente, a cocher (choix de Luc, 2026-12-22). */
    @Test fun `la carte Communaute est une carte vectorielle du monde, transparente et decochee`() {
        val community = all.single { it.id == "community" }
        assertEquals("Monde", community.groupName)
        assertEquals("VECTOR", community.type)
        assertTrue(community.transparent)
        assertTrue(!community.enabled)
        assertTrue(com.otakam.app.map.offline.BulkDownloadPolicy.forbids(community))
    }
}
