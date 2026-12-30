package com.otakam.app.data.seed

import com.otakam.app.map.MapAttribution

/**
 * Les mentions de source des cartes livrees, dans la forme que lit [MapAttribution]. La formulation est celle que
 * demande chaque fournisseur quand il en publie une (lues le 2026-12-23), son nom sinon. Les licences, source par
 * source : docs/roadmap/play-store/droits-des-donnees.md.
 */
internal object Attributions {
    private fun link(url: String, label: String) = "<a href=\"$url\">$label</a>"
    private fun sources(vararg credits: String) = credits.joinToString(MapAttribution.SEPARATOR)

    val OPENSTREETMAP = link("https://www.openstreetmap.org/copyright", "© OpenStreetMap contributors")
    private val OPENMAPTILES = link("https://www.openmaptiles.org/", "© OpenMapTiles")
    private val CC_BY = link("https://creativecommons.org/licenses/by/4.0/", "CC BY 4.0")
    private const val ETALAB = "Licence Ouverte Etalab"

    /** Le relief ombre. La liste des organismes, exigee par plusieurs d'entre eux, est derriere le second lien. */
    val TERRAIN = "Relief " + link("https://registry.opendata.aws/terrain-tiles/", "Terrain Tiles") + " (" +
        link("https://github.com/tilezen/joerd/blob/master/docs/attribution.md", "sources") + ")"
    private val CONTOURS = link("https://spacedata.copernicus.eu/collections/copernicus-digital-elevation-model",
        "© Copernicus DEM GLO-30") + " (ESA)"

    val OTAKAM = sources(OPENMAPTILES, OPENSTREETMAP, TERRAIN, CONTOURS)
    val OPENFREEMAP = sources(link("https://openfreemap.org", "OpenFreeMap"), OPENMAPTILES, OPENSTREETMAP)

    /** La mention demandee par Freemap Slovakia (courriel du 2026-12-24). Le lien "sources" nomme les donnees d'altitude regionales. */
    val FREEMAP = sources(OPENSTREETMAP, link("https://www.freemap.sk/", "© Freemap Slovakia") + ", " +
        link("https://creativecommons.org/licenses/by-sa/4.0/", "CC BY-SA 4.0") +
        " (" + link("https://outdoor.tiles.freemap.sk/licenses", "sources") + ")")

    /** L'ancienne carte de Freemap, retiree : sa licence d'origine. */
    val FREEMAP_LEGACY = sources(link("https://www.freemap.sk/", "© Freemap Slovakia") + ", " +
        link("https://creativecommons.org/licenses/by-sa/2.0/", "CC BY-SA 2.0"), OPENSTREETMAP)
    val WAYMARKED_TRAILS = sources(link("https://waymarkedtrails.org", "© Waymarked Trails") + ", " +
        link("https://creativecommons.org/licenses/by-sa/3.0/de/", "CC BY-SA 3.0 DE"), OPENSTREETMAP)
    val AF3V = link("https://www.af3v.org/", "© AF3V")
    val PLAN_IGN = link("https://geoservices.ign.fr/planign", "IGN, Plan IGN") + ", $ETALAB"
    val SPAIN = "© Instituto Geográfico Nacional, $CC_BY " + link("https://www.ign.es/", "ign.es")
    val HUNGARY = link("https://turistautak.hu/", "© turistautak.hu") + ", ODbL"
    val AUSTRIA = "Datenquelle: " + link("https://basemap.at/", "basemap.at") + ", $CC_BY"
    val NORWAY = link("https://www.kartverket.no/", "©Kartverket") + ", $CC_BY"
    val CROATIA = link("https://dgu.gov.hr/", "© Državna geodetska uprava") + ", " +
        link("https://data.gov.hr/otvorena-dozvola", "Otvorena dozvola")
    val SWITZERLAND = link("https://www.swisstopo.admin.ch/", "© Office fédéral de topographie swisstopo")
    val GERMANY = link("https://www.bkg.bund.de/", "© GeoBasis-DE / BKG") + " (${MapAttribution.YEAR_TOKEN}) $CC_BY"
    val SLOVENIA = link("https://www.e-prostor.gov.si/",
        "Surveying and Mapping Authority of the Republic of Slovenia") + ", DTK 50, ${MapAttribution.YEAR_TOKEN}, $CC_BY"
    val CZECHIA = link("https://geoportal.cuzk.gov.cz/", "© ČÚZK") + ", $CC_BY"
    val POLAND = link("https://www.geoportal.gov.pl/", "© Główny Urząd Geodezji i Kartografii")
}
