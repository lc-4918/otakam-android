package com.otakam.app.poi

import com.otakam.app.BuildConfig
import com.otakam.app.domain.model.PoiCategory
import com.otakam.app.map.offline.TileHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.time.LocalDate

/**
 * Un point d'intérêt posé sur la carte : où il est, ce qu'il est, et de quoi remplir son infobulle.
 *
 * [webUrl] est nullable et le reste jusqu'en haut : le nom de l'infobulle n'est cliquable que si le lieu
 * publie un site, faute de quoi le tap ne ferait rien - un bouton muet est pire que pas de bouton.
 */
data class Poi(
    val uuid: String,
    val label: String,
    val lat: Double,
    val lon: Double,
    val category: PoiCategory,
    val city: String? = null,
    val imageUrl: String? = null,
    val webUrl: String? = null,
    val bikeTheme: Boolean = false,
    /** Renseigne pour une photo de la couche Photos (cf. [PhotoIndex]), null pour un lieu. */
    val photo: PoiPhoto? = null,
    /** Le credit a ecrire sous [imageUrl], null quand la source n'en donne aucun. */
    val imageCredit: String? = null,
    /** L'organisme qui a saisi la fiche : DATAtourisme impose de le citer, avec [updatedOn]. */
    val producer: String? = null,
    /** Date de derniere mise a jour de la fiche, `AAAA-MM-JJ`. */
    val updatedOn: String? = null,
) {
    /** Ce lieu vient de DATAtourisme : ni OpenStreetMap, ni un lieu de baignade ou une photo embarques. */
    val isFromDatatourisme: Boolean
        get() = photo == null && !uuid.startsWith(SwimmingSpots.UUID_PREFIX) &&
            PoiSource.ofUuid(uuid) == PoiSource.DATATOURISME
}

/**
 * Les lieux de **DATAtourisme**, la base publique des points d'intérêt touristiques français (Licence Ouverte
 * Etalab 2.0), lus par le relais du serveur Otakam.
 *
 * Le relais (`com.otakam.web.poi` du dépôt otakam-web) porte la clé, choisit les champs demandés, lit toutes les
 * pages et rend la réponse de DATAtourisme telle quelle. Un champ de plus se demande donc là-bas.
 *
 * **Le label Accueil Vélo n'existe pas** dans cette API : le thésaurus `Label` est vide (0 valeur), et ni
 * `Theme` (758 valeurs) ni `Amenity` (312) n'en portent l'équivalent. Le rattachement à une véloroute
 * n'est pas exploitable non plus : les 212 thèmes `BikeRoute*` ne sont portés que par les tronçons
 * d'itinéraire eux-mêmes - zéro hébergement en France entière. Le seul signal vélo que portent les
 * services est le thème générique [BIKE_THEME] (790 hébergements, 7301 POIs au total), et c'est lui que
 * l'application propose sous le nom de "thème vélo".
 */
object Datatourisme {
    /** Le relais du serveur Otakam : il porte la clé et garde les réponses, l'application n'en embarque aucune. */
    private const val RELAY_PATH = "/api/v1/poi/datatourisme"

    /** Le seul thème vélo que portent les services eux-mêmes (cf. la note de découverte ci-dessus). */
    const val BIKE_THEME = "Bike"

    private const val CONNECT_TIMEOUT_MS = 15_000

    /** Une cellule dense absente du cache du relais lui coûte jusqu'à une dizaine de pages. */
    private const val READ_TIMEOUT_MS = 30_000

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * L'adresse des lieux de la cellule [cell] auprès du relais, restreinte aux catégories [categories].
     *
     * Rend null quand aucune catégorie n'est retenue : il n'y a alors rien à demander.
     */
    fun cellUrl(serverUrl: String, cell: PoiCell, categories: Set<PoiCategory>): String? {
        val classes = categories.flatMap { it.classes }.distinct().sorted()
        if (classes.isEmpty()) return null
        return serverUrl.trimEnd('/') + RELAY_PATH + "?cell=" + cell.key +
            "&classes=" + URLEncoder.encode(classes.joinToString(","), "UTF-8")
    }

    /**
     * Lit les points d'intérêt d'une réponse, en ne gardant que ceux qu'on sait placer et nommer.
     *
     * [retenues] tranche l'ambiguïté d'un lieu qui porte plusieurs classes : un hôtel-restaurant est
     * `Hotel` ET `Restaurant`, et doit s'afficher sous la catégorie que l'utilisateur a demandée.
     *
     * Un POI sans coordonnées, sans nom ou sans catégorie connue est écarté silencieusement : le service
     * rend un catalogue vivant, et un enregistrement incomplet ne doit pas priver la carte des autres.
     */
    fun parse(
        body: String, retenues: Set<PoiCategory> = PoiCategory.entries.toSet(), today: LocalDate = LocalDate.now(),
    ): List<Poi> =
        runCatching {
            val racine = json.parseToJsonElement(body).jsonObject
            racine["objects"]?.jsonArray.orEmpty().mapNotNull { poiOf(it, retenues, today) }
        }.getOrDefault(emptyList())

    private fun poiOf(e: JsonElement, retenues: Set<PoiCategory>, today: LocalDate): Poi? = runCatching {
        val o = e.jsonObject
        val geo = o["isLocatedAt"]?.premier()?.get("geo")?.premier()
        val lat = geo?.get("latitude")?.nombre() ?: return null
        val lon = geo["longitude"]?.nombre() ?: return null
        val classes = o["type"]?.jsonArray.orEmpty().mapNotNull { it.texte() }
        // La categorie est celle du lieu, pas celle qu'on a demandee : un hotel-restaurant est un hotel,
        // et il ne s'affiche pas si les hotels sont masques (cf. PoiCategory.of).
        val categorie = PoiCategory.visibleDans(PoiCategory.of(classes), retenues) ?: return null
        val nom = o["label"]?.jsonObject?.get("@fr")?.texte()
            ?: o["label"]?.jsonObject?.values?.firstOrNull()?.texte() ?: return null
        val themes = o["hasTheme"]?.jsonArray.orEmpty().mapNotNull { it.jsonObject["key"]?.texte() }
        val producer = legalName(o["hasBeenCreatedBy"]) ?: legalName(o["hasBeenPublishedBy"])
        val representation = o["hasMainRepresentation"]?.premier()
        val annotation = representation?.get("hasAnnotation")?.premier()
        // Chemins releves sur des reponses reelles, et non deduits du modele semantique : l'image est trois
        // niveaux plus bas que son champ, sans le prefixe "ebucore:" que le modele laisse attendre.
        val imageUrl = representation?.get("hasRelatedResource")?.premier()?.get("locator")?.texteOuPremier()
            ?.takeIf { isPhotoAllowed(annotation, today) }
        Poi(
            uuid = o["uuid"]?.texte() ?: return null,
            label = nom,
            lat = lat,
            lon = lon,
            category = categorie,
            // `address` arrive tantot en objet, tantot en TABLEAU d'un objet, d'ou le meme lecteur
            // tolerant que partout ailleurs : lu en dur, il levait, et l'exception emportait le POI
            // entier - la carte restait vide sans que rien ne le dise.
            city = o["isLocatedAt"]?.premier()?.get("address")?.premier()
                ?.get("addressLocality")?.texte(),
            imageUrl = imageUrl,
            imageCredit = if (imageUrl == null) null else photoCredit(annotation, producer),
            producer = producer,
            updatedOn = o["lastUpdate"]?.texte()?.take(ISO_DATE_LENGTH),
            webUrl = o["hasContact"]?.premier()?.get("homepage")?.texteOuPremier(),
            bikeTheme = BIKE_THEME in themes,
        )
    }.getOrNull()

    private fun legalName(organization: JsonElement?): String? =
        organization?.premier()?.get("legalName")?.texteOuPremier()?.trim()?.ifEmpty { null }

    /**
     * Une photo se montre-t-elle : sa licence propre ne doit pas interdire l'usage commercial, et ses droits
     * doivent courir a la date [today].
     *
     * Releve le 2026-12-23 sur 898 photos : la moitie porte `isCoveredBy` = "By-NC-ND 4.0", les autres
     * n'ont aucune licence propre et suivent donc la Licence Ouverte du jeu de donnees.
     */
    private fun isPhotoAllowed(annotation: JsonObject?, today: LocalDate): Boolean {
        val license = annotation?.get("isCoveredBy")?.texteOuPremier().orEmpty()
        if (NON_COMMERCIAL.containsMatchIn(license)) return false
        val day = today.toString()
        val start = annotation?.get("rightsStartDate")?.texteOuPremier()?.take(ISO_DATE_LENGTH)
        val end = annotation?.get("rightsEndDate")?.texteOuPremier()?.take(ISO_DATE_LENGTH)
        return (start == null || start <= day) && (end == null || end >= day)
    }

    /** Le credit de la photo, suivi de sa licence si elle en a une. Un credit absent ou vide de sens
     *  ("©", "DR") laisse la place au producteur de la fiche. */
    private fun photoCredit(annotation: JsonObject?, producer: String?): String? {
        val credits = annotation?.get("credits")
        val names = runCatching { credits?.jsonArray?.mapNotNull { it.texte() } }.getOrNull()
            ?: listOfNotNull(credits?.texte())
        val author = names.map { it.trim() }.filterNot { MEANINGLESS_CREDIT.matches(it) }
            .joinToString(", ").ifEmpty { producer }
        val license = annotation?.get("isCoveredBy")?.texteOuPremier()?.trim()?.ifEmpty { null }
        return listOfNotNull(author, license).joinToString(", ").ifEmpty { null }
    }

    private const val ISO_DATE_LENGTH = 10
    private val NON_COMMERCIAL = Regex("""(^|[^a-z])nc([^a-z]|$)|non[ -]?commercial|pas d.utilisation commerciale""", RegexOption.IGNORE_CASE)
    private val MEANINGLESS_CREDIT = Regex("""[\s©(]*(c\)|dr|d\.r\.?)?[\s)]*""", RegexOption.IGNORE_CASE)

    /** Le modèle sémantique rend tantôt un objet, tantôt un tableau d'un seul objet : les deux se lisent
     *  pareil ici, faute de quoi la moitié des champs serait perdue selon l'humeur de la source. */
    private fun JsonElement.premier(): JsonObject? = runCatching {
        if (this is kotlinx.serialization.json.JsonArray) this.firstOrNull()?.jsonObject else jsonObject
    }.getOrNull()

    private fun JsonElement.texte(): String? = runCatching { jsonPrimitive.content }.getOrNull()
    private fun JsonElement.nombre(): Double? = runCatching { jsonPrimitive.content.toDouble() }.getOrNull()
    private fun JsonElement.texteOuPremier(): String? =
        texte() ?: runCatching { jsonArray.firstOrNull()?.texte() }.getOrNull()

    /**
     * Ce qu'un chargement a rendu. [failed] distingue le service muet de la zone déserte : une panne prise pour
     * "il n'y a rien ici" ferait retenir la cellule comme chargée.
     */
    data class Catalog(val pois: List<Poi>, val failed: Boolean = false)

    /** Charge tous les lieux de la cellule : le relais lit lui-même toutes les pages de DATAtourisme. */
    suspend fun catalog(
        cell: PoiCell, categories: Set<PoiCategory>, serverUrl: String = BuildConfig.OTAKAM_SERVER_URL,
    ): Catalog = withContext(Dispatchers.IO) {
        val url = cellUrl(serverUrl, cell, categories) ?: return@withContext Catalog(emptyList())
        val version = BuildConfig.VERSION_NAME.substringBefore('-')
        val response = TileHttp.fetch(url, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS, mapOf("X-Otakam-App-Version" to version))
        catalogOf(response.body?.toString(Charsets.UTF_8), categories)
    }

    /** Un corps nul est une panne ou un refus : on ne sait pas ce qu'il y a dans la cellule. */
    internal fun catalogOf(body: String?, categories: Set<PoiCategory>): Catalog =
        if (body == null || !hasPlaceList(body)) Catalog(emptyList(), failed = true) else Catalog(parse(body, categories))

    /** La page d'accueil d'un wifi d'hôtel répond 200 elle aussi : sans liste de lieux, ce n'est pas une réponse. */
    private fun hasPlaceList(body: String): Boolean =
        runCatching { json.parseToJsonElement(body).jsonObject["objects"]?.jsonArray != null }.getOrDefault(false)
}
