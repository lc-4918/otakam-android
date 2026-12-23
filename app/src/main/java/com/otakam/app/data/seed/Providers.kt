package com.otakam.app.data.seed

import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.map.CommunityBasemap

/**
 * Cle de l'API DATAtourisme, en clair et assume, comme les cles de fonds de carte de ce fichier.
 *
 * Ici et non dans le client : c'est le seul endroit du depot ou vivent les cles en clair, et les regrouper
 * vaut mieux que d'en semer une par service. Le depot etant public, elles sont lisibles. C'est un choix,
 * pas un oubli : ce sont des cles personnelles à quota, revocables, et rien de ce qu'elles ouvrent n'est
 * privé. Une cle cachee derriere local.properties avec un defaut de secours committe ne cacherait rien du
 * tout, elle donnerait seulement l'illusion de le faire.
 */
const val DATATOURISME_API_KEY = "e9db2b7f-a884-4c5d-9d84-eb7b1cc0bbe8"

/**
 * Fonds de carte par défaut. Repris de tefeciste/2024 js/map.js + OSM (défaut),
 * OpenFreeMap, overlays Waymarked Trails et DEM pour le relief.
 * Tous éditables ensuite (URL + clé) dans les réglages.
 * {KEY} est remplacé par apiKey ; {s} est étendu selon subdomains.
 *
 * Les fonds d'un pays portent le nom de leur couche d'origine, sans le pays devant : le drapeau le dit
 * déjà, et le repeter volait la moitie de la ligne du gestionnaire ("France - IGN Scan").
 *
 * Seuls quelques-uns sont cochés d'entrée (Otakam, Sentinel-2, OSM, Plan IGN, photos aériennes IGN, IGN MTN, relief) : le Basemap Control
 * ne montre que les fonds activés, une liste de trente entrées y serait illisible. Les autres restent
 * semés, donc activables d'un toggle dans les réglages, sans avoir à ressaisir leur URL. Ce choix pilote
 * aussi la remise à zéro des réglages (cf. SettingsViewModel.resetAllSettings).
 * L'AF3V fait exception à la règle "décoché = invisible" : il est la couche de premier plan du composite
 * semé par [Composites], et un composite affiche ses deux couches sans regarder leur "enabled"
 * (cf. MainViewModel.buildStyle).
 */
object Providers {
    const val SENTINEL2_ID = "s2cloudless"
    const val SENTINEL2_NAME = "Satellite"
    const val SENTINEL2_URL = "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/g/{z}/{y}/{x}.jpg"
    const val SENTINEL2_ATTRIBUTION = "EOxCloudless https://cloudless.eox.at by EOX IT Services GmbH " +
        "(Contains modified Copernicus Sentinel data 2016 & 2017), CC BY 4.0"
    const val IGN_ORTHO_ID = "ign_ortho"
    const val IGN_ORTHO_URL = "https://data.geopf.fr/wmts?LAYER=ORTHOIMAGERY.ORTHOPHOTOS&EXCEPTIONS=text/xml" +
        "&FORMAT=image/jpeg&SERVICE=WMTS&VERSION=1.0.0&REQUEST=GetTile&STYLE=normal&TILEMATRIXSET=PM" +
        "&TILEMATRIX={z}&TILECOL={x}&TILEROW={y}"
    const val IGN_ORTHO_ATTRIBUTION = "IGN, BD ORTHO, Licence Ouverte Etalab"


    /** La mention de la carte livree [id], ou null si l'application ne la livre pas. */
    fun attributionOf(id: String): String? = defaults().firstOrNull { it.id == id }?.attribution

    /** La legende de la carte livree [id], ou null si elle n'en a pas ou si l'application ne la livre pas. */
    fun legendAssetOf(id: String): String? = defaults().firstOrNull { it.id == id }?.legendAsset

    fun defaults(): List<ProviderEntity> {
        var o = 0
        fun n() = o++
        return listOf(
            // --- Monde ---
            // Le fond d'Otakam, en tete et par defaut : gratuit pour tous (cf. basemap/BasemapAccess).
            ProviderEntity(OtakamBasemap.PROVIDER_ID, "Otakam", "Monde", "VECTOR", OtakamBasemap.STYLE_URL,
                attribution = Attributions.OTAKAM, sortOrder = n()),
            ProviderEntity("osm", "OpenStreetMap", "Monde", "XYZ",
                "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
                maxZoom = 19, attribution = Attributions.OPENSTREETMAP, sortOrder = n()),
            // L'image satellite du monde entier, nommee Satellite et rangee sous OpenStreetMap (choix de Luc), sans
            // cle : Sentinel-2 sans nuages d'EOX, 10 m par pixel. Seule la couche 2016 est libre (CC BY 4.0) pour une application, sur leurs serveurs publics et avec un trafic
            // raisonnable : 2018 et apres sont en licence non commerciale, 2017 n'est pas couvert par leur page de
            // licence (verifie le 2026-12-14). Affichage seul : pas de telechargement hors ligne (cf.
            // BulkDownloadPolicy). Agrandie au-dela du 15.
            ProviderEntity(SENTINEL2_ID, SENTINEL2_NAME, "Monde", "XYZ", SENTINEL2_URL,
                maxZoom = 15, attribution = SENTINEL2_ATTRIBUTION, sortOrder = n()),
            // OSM Cycle et Outdoors (Thunderforest) retires le 2026-11-29 : livres sans cle, ils ne
            // s'affichaient pas (cf. migration 85 -> 86).
            ProviderEntity("openfreemap", "OpenFreeMap Liberty", "Monde", "VECTOR",
                "https://tiles.openfreemap.org/styles/liberty", enabled = false, attribution = Attributions.OPENFREEMAP, sortOrder = n()),
            // MapTiler Outdoor retire le 2026-11-29, meme raison (cf. migration 85 -> 86).
            ProviderEntity("freemap_outdoor", "Freemap Outdoor", "Monde", "XYZ",
                "https://outdoor.tiles.freemap.sk/{z}/{x}/{y}", enabled = false, attribution = Attributions.FREEMAP, sortOrder = n()),
            // Les traces publiees sur otakam.com, transparente comme l'AF3V (choix de Luc, 2026-12-22).
            ProviderEntity(CommunityBasemap.PROVIDER_ID, CommunityBasemap.NAME, "Monde", "VECTOR", CommunityBasemap.TRACKS_URL,
                attribution = CommunityBasemap.ATTRIBUTION, transparent = true, enabled = false, sortOrder = n()),

            // --- Overlays (transparents) ---
            ProviderEntity("way_mtb", "Waymarked Trails VTT", "Overlays", "XYZ",
                "https://tile.waymarkedtrails.org/mtb/{z}/{x}/{y}.png",
                transparent = true, maxZoom = 18, enabled = false, attribution = Attributions.WAYMARKED_TRAILS, sortOrder = n()),
            ProviderEntity("way_cycle", "Waymarked Trails Cycle", "Overlays", "XYZ",
                "https://tile.waymarkedtrails.org/cycling/{z}/{x}/{y}.png",
                transparent = true, maxZoom = 18, enabled = false, attribution = Attributions.WAYMARKED_TRAILS, sortOrder = n()),
            // Trois couches en une requete : le serveur les compose et renvoie une seule image. Elles se
            // relaient par seuil d'echelle, que QGIS deduit de BBOX et WIDTH : voie_cyclable (synthetique)
            // ne rend qu'au-dela du 1:2 000 000, soit jusqu'au zoom 8 ; segment_cyclable (detaille) et
            // poi_travaux prennent le relais en deca, a partir du zoom 9. Demander la seule voie_cyclable,
            // comme le fait l'URL publique de l'AF3V, donnerait donc un fond vide des qu'on zoome.
            // STYLES vide = style par defaut de chaque couche (WMS exige sinon autant d'entrees que LAYERS).
            // Parmi les cartes Pays, avec le drapeau de la France (choix de Luc, 2026-12-14) : l'AF3V ne couvre que la
            // France. Elle reste une couche transparente, rangee ici dans l'ordre des pages de cartes.
            ProviderEntity("af3v", "Af3v Voies cyclables", "Pays", "WMS",
                "https://sig.af3v.org/index.php/lizmap/service/?repository=rep1&project=veloroutes" +
                    "&LAYERS=voie_cyclable,segment_cyclable,poi_travaux&STYLES=&VERSION=1.3.0" +
                    "&EXCEPTIONS=application/vnd.ogc.se_inimage&FORMAT=image/png&DPI=96&TRANSPARENT=TRUE" +
                    "&SERVICE=WMS&REQUEST=GetMap&CRS=EPSG:3857&WIDTH=256&HEIGHT=256&BBOX={bbox-epsg-3857}",
                transparent = true, minZoom = 0, maxZoom = 20, legendAsset = "legends/af3v.png",
                enabled = false, attribution = Attributions.AF3V, sortOrder = n()),

            // --- Relief (DEM -> hillshade) ---
            // Coche, contrairement aux autres fonds decoches : son "enabled" ne dit que sa presence dans le
            // gestionnaire, l'ombrage lui-meme s'allume d'un tap (cf. SettingsEntity.hillshadeOn). Decoche,
            // le relief serait introuvable pour qui ne pense pas a le chercher dans les reglages.
            //
            // Declare entre les fonds mondiaux et les fonds nationaux, et pose la dans le gestionnaire :
            // il couvre le monde comme les premiers, sans etre un fond de plan de plus. Viennent ensuite
            // les .mbtiles (cf. [MbtilesSortOrder]) puis les composites (cf. [CompositeSortOrder]), semes
            // au-dela de tout ce que ce fichier numerote.
            ProviderEntity("dem_terrarium", "Relief (DEM)", "Relief", "DEM",
                "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png",
                tileSize = 256, maxZoom = 15, attribution = Attributions.TERRAIN, sortOrder = n()),

            // --- Pays ---
            // Public et sans cle, en licence ouverte (Etalab). Le service s'arrete au zoom 19.
            ProviderEntity("plan_ign", "Plan IGN", "Pays", "WMTS",
                "https://data.geopf.fr/wmts?LAYER=GEOGRAPHICALGRIDSYSTEMS.PLANIGNV2&EXCEPTIONS=text/xml&FORMAT=image/png&SERVICE=WMTS&VERSION=1.0.0&REQUEST=GetTile&STYLE=normal&TILEMATRIXSET=PM&TILEMATRIX={z}&TILECOL={x}&TILEROW={y}",
                maxZoom = 19, attribution = Attributions.PLAN_IGN, sortOrder = n()),
            // Les photographies aeriennes de l'IGN (BD ORTHO, 20 cm), publiques et sans cle, en licence ouverte.
            ProviderEntity(IGN_ORTHO_ID, "Photos aériennes IGN", "Pays", "WMTS", IGN_ORTHO_URL,
                maxZoom = 19, attribution = IGN_ORTHO_ATTRIBUTION, sortOrder = n()),
            ProviderEntity("ign_es", "MTN Raster", "Pays", "WMS",
                "https://www.ign.es/wms-inspire/mapa-raster?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap&LAYERS=mtn_rasterizado&STYLES=&FORMAT=image/png&TRANSPARENT=true&CRS=EPSG:3857&WIDTH=256&HEIGHT=256&BBOX={bbox-epsg-3857}",
                maxZoom = 20, attribution = Attributions.SPAIN, sortOrder = n()),
            ProviderEntity("hu", "Turistautak", "Pays", "XYZ",
                "https://terkep.turistautak.hu/tiles/turistautak-domborzattal/{z}/{x}/{y}.png",
                maxZoom = 17, enabled = false, attribution = Attributions.HUNGARY, sortOrder = n()),
            ProviderEntity("sk", "Freemap", "Pays", "XYZ",
                "https://tiles.freemap.sk/T/{z}/{x}/{y}.png", maxZoom = 20, enabled = false, attribution = Attributions.FREEMAP, sortOrder = n()),
            ProviderEntity("at", "geolandbasemap", "Pays", "XYZ",
                "https://mapsneu.wien.gv.at/basemap/geolandbasemap/normal/google3857/{z}/{y}/{x}.png",
                subdomains = "1,2,3,4", maxZoom = 19, enabled = false, attribution = Attributions.AUSTRIA, sortOrder = n()),
            ProviderEntity("no", "Toporaster", "Pays", "XYZ",
                //"https://opencache.statkart.no/gatekeeper/gk/gk.open_gmaps?layers=toporaster3&zoom={z}&x={x}&y={y}",
                "https://cache.kartverket.no/v1/wmts/1.0.0/toporaster/default/webmercator/{z}/{y}/{x}.png",
                maxZoom = 17, enabled = false, attribution = Attributions.NORWAY, sortOrder = n()),
            ProviderEntity("be", "Topo", "Pays", "XYZ",
                "https://cartoweb.wmts.ngi.be/1.0.0/topo/default/3857/{z}/{y}/{x}.png", maxZoom = 18,
                enabled = false, attribution = Attributions.BELGIUM, sortOrder = n()),
            // Suede (Topowebb de Lantmateriet) retiree le 2026-11-29 : cache public mort (404), service ouvert
            // derriere un compte et ferme le 2026-12-31, seule suite payante (cf. migration 85 -> 86).
            ProviderEntity("hr", "TK25", "Pays", "WMS",
                "https://geoportal.dgu.hr/services/tk/wms?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap&LAYERS=TK25&STYLES=&FORMAT=image/jpeg&CRS=EPSG:3857&WIDTH=256&HEIGHT=256&BBOX={bbox-epsg-3857}",
                maxZoom = 18, enabled = false, attribution = Attributions.CROATIA, sortOrder = n()),
            ProviderEntity("ch", "Pixelkarte-farbe", "Pays", "WMTS",
                "https://wmts.geo.admin.ch/1.0.0/ch.swisstopo.pixelkarte-farbe/default/current/3857/{z}/{x}/{y}.jpeg", maxZoom = 20,
                enabled = false, attribution = Attributions.SWITZERLAND, sortOrder = n()),
            // GLOBAL_WEBMERCATOR et non DE_EPSG_3857_ADV : la matrice ADV n'a que 14 niveaux, à des échelles
            // qui ne suivent pas la numérotation de zoom XYZ, d'où des tuiles blanches à toute autre échelle
            // que la sienne. Variante en gris disponible : de_basemapde_web_raster_grau.
            ProviderEntity("de", "Raster farbe", "Pays", "WMTS",
                "https://sgx.geodatenzentrum.de/wmts_basemapde/tile/1.0.0/de_basemapde_web_raster_farbe/default/GLOBAL_WEBMERCATOR/{z}/{y}/{x}.png",
                maxZoom = 19, enabled = false, attribution = Attributions.GERMANY, sortOrder = n()),
            // Jeu de matrices WGS84_Pseudo-Mercator (niveaux 0 à 18) et non ETRS-TM35FIN : ce dernier est
            // en EPSG:3067, projection que MapLibre ne sait pas afficher. La clé est obligatoire, le service
            // répond 401 sans elle. Autres couches au même endroit : taustakartta (fond atténué),
            // selkokartta (simplifiée), ortokuva (orthophoto, en .jpg).
            // En WMS et non en WMTS : le WMTS de GURS (gwc-si-gurs-dts) ne publie ses matrices qu'en
            // EPSG:3794 (D96/TM slovène), que MapLibre ne sait pas afficher. Le WMS, lui, annonce
            // EPSG:3857 et reprojette à la volée. maxZoom 16 : au-delà, cette carte au 1:50 000 n'a plus
            // de détail à donner, autant laisser MapLibre agrandir la dernière tuile.
            ProviderEntity("si", "DTK50", "Pays", "WMS",
                "https://ipi.eprostor.gov.si/wms-si-gurs-dts/wms?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap&LAYERS=SI.GURS.DK:DTK50&STYLES=&FORMAT=image/png&CRS=EPSG:3857&WIDTH=256&HEIGHT=256&BBOX={bbox-epsg-3857}",
                maxZoom = 16, enabled = false, attribution = Attributions.SLOVENIA, sortOrder = n()),
            // Cache de tuiles ArcGIS deja en 3857 (LOD 0 a 19, origine web mercator standard, 256 px) : rien
            // a reprojeter, contrairement aux services ZTM/ZTM25 et ZTM/ZTM50 dont le cache est en EPSG:5514
            // (S-JTSK Krovak) et qui ne sortent du 3857 que via leur facade WMS, plus lente et qui renvoie
            // une image blanche environ une fois sur sept. ZTM_WM couvre toute la serie ZTM, l'echelle
            // suivant le zoom ; a zoom egal il rend exactement la meme image que ZTM50 en WMS.
            ProviderEntity("cz", "ZTM", "Pays", "XYZ",
                "https://ags.cuzk.cz/arcgis1/rest/services/ZTM_WM/MapServer/tile/{z}/{y}/{x}",
                maxZoom = 19, enabled = false, attribution = Attributions.CZECHIA, sortOrder = n()),
            // Outdoor est le seul style topographique d'OS publie en 3857. Le style Leisure, celui qui
            // porte le Landranger 1:50 000 et l'Explorer 1:25 000, n'existe qu'en Leisure_27700 : matrice
            // British National Grid, que MapLibre ne sait pas afficher, et sans facade WMS pour reprojeter.
            // minZoom 7 : la matrice 3857 d'OS commence la, en dessous le service repond 400.
            // maxZoom 16 : au-dela les tuiles sont en donnees Premium et le plan gratuit repond 403.
            // Ce WMS ne declare que les CRS polonais et le 4326 dans son GetCapabilities, mais son moteur
            // ArcGIS accepte et reprojette quand meme le 3857 : verifie sur le Palais de la Culture, qui
            // tombe bien au centre d'une bbox centree dessus. Les WMTS du geoportail (TOPO, BDOT10k) sont
            // eux inutilisables ici, leurs matrices n'existent qu'en EPSG:2180 (et 4326 pour TOPO).
            // maxZoom 15 : au-dela le raster 1:10 000 est deja tres agrandi et n'ajoute plus rien.
            ProviderEntity("pl", "Raster", "Pays", "WMS",
                "https://mapy.geoportal.gov.pl/wss/service/img/guest/TOPO/MapServer/WMSServer?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap&LAYERS=Raster&STYLES=&FORMAT=image/png&CRS=EPSG:3857&WIDTH=256&HEIGHT=256&BBOX={bbox-epsg-3857}",
                maxZoom = 15, enabled = false, attribution = Attributions.POLAND, sortOrder = n()),
        )
    }
}
