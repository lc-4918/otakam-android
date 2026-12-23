package com.otakam.app.elevation

import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.map.offline.TileHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.min

/** Ou chercher les altitudes. Un champ vide vaut le defaut de son client : l'application n'ecrit pas les
 *  URL par defaut en base, qui y resteraient perimees le jour ou le defaut du code change. */
data class ElevationServices(
    val ignUrl: String = "",
    val worldUrl: String = "",
) {
    val ign: String get() = ignUrl.ifBlank { IgnElevation.DEFAULT_URL }
    val world: String get() = worldUrl.ifBlank { TerrainTiles.DEFAULT_URL }
}

/** Reponse d'un service, reduite a ce dont le calcul a besoin. [status] vaut 0 quand la requete n'a pas
 *  abouti du tout - pas de reseau, delai depasse -, ce qui ne se traite pas comme un refus du service. */
class ElevationResponse(val status: Int, val bytes: ByteArray?) {
    constructor(status: Int, text: String) : this(status, text.toByteArray())

    val body: String? get() = bytes?.toString(Charsets.UTF_8)
}

/** De quoi interroger un service. Un parametre plutot qu'un appel direct a [TileHttp] : c'est le seul
 *  point par lequel le remplissage touche au reseau, et le detourner permet de le verifier sans. */
typealias ElevationFetcher = suspend (String) -> ElevationResponse

/**
 * Altitudes manquantes d'une couche importee, completees d'apres des modeles de terrain.
 *
 * Un fichier sans Z - releve depuis un fond de carte, trace dessine a la main, export d'un outil qui n'en
 * garde pas - donne une trace sans profil altimetrique et des waypoints sans altitude. On va donc chercher
 * le Z la ou il existe : a l'IGN sur la France (cf. [IgnElevation]), dans les tuiles de relief ailleurs (cf.
 * [TerrainTiles]). Aucune frontiere n'est codee ici : on demande d'abord a l'IGN, qui dit lui-meme ou il ne
 * sait pas.
 *
 * **Une trace se complete entierement ou pas du tout.** Un profil dont il manque quelques points n'est pas
 * un profil incomplet : les points sans Z valent zero dans le calcul (cf. `TrackMath.compute`), le trace
 * plonge au niveau de la mer et le D+ devient absurde. C'est la meme regle que pour les altitudes rendues
 * par le moteur d'itineraire, ou un trou fait rejeter toute la table du segment. Les waypoints, eux, sont
 * independants les uns des autres : chacun se complete ou non pour son propre compte.
 *
 * Rien n'est signale a l'utilisateur en cas d'echec : la couche s'importe comme avant, sans Z. Le
 * remplissage est un supplement, il n'a pas a faire echouer un import qui reussissait sans lui.
 */
object ElevationFiller {

    /** Propriete d'un waypoint qui porte son altitude - celle-la meme que remplit un GPX qui en a une. */
    const val ELE_PROP = "ele"

    /**
     * Paquets qu'on s'autorise a envoyer a l'IGN, soit douze mille points.
     *
     * Le service ne rend que les points demandes : son cout suit donc le NOMBRE DE POINTS, la ou celui des
     * tuiles mondiales suit la SURFACE couverte. Au-dela de ce plafond, une trace tres dense coute moins
     * cher en tuiles qu'en paquets - et la passe mondiale s'en charge, au prix d'un modele a 30 m environ la
     * ou l'IGN est au metre. On y perd en finesse, non en profil.
     */
    private const val MAX_IGN_BATCHES = 60

    /** Points et traces completes. Les listes rendues sont celles d'origine quand il n'y avait rien a
     *  completer, ou que rien n'a pu l'etre. */
    data class Filled(val points: List<PointFeature>, val lines: List<List<TrackPoint>>)

    /** Le vrai acces reseau, sur le dispatcher des entrees-sorties. */
    val httpFetcher: ElevationFetcher = { url ->
        withContext(Dispatchers.IO) {
            val r = TileHttp.fetch(url)
            ElevationResponse(r.status, r.body)
        }
    }

    /**
     * Y a-t-il quelque chose a completer ? Pose avant [fill] par l'import, qui annonce le calcul a
     * l'utilisateur : un fichier deja pourvu de ses altitudes ne doit pas faire clignoter un libelle pour
     * un travail qui n'aura pas lieu.
     */
    fun hasHoles(points: List<PointFeature>, lines: List<List<TrackPoint>>): Boolean =
        points.any { needsElevation(it) } || lines.any { line -> line.any { it.ele == null } }

    suspend fun fill(
        points: List<PointFeature>,
        lines: List<List<TrackPoint>>,
        services: ElevationServices,
        fetch: ElevationFetcher = httpFetcher,
        decodeTile: (ByteArray) -> TerrainTiles.Heights? = TerrainTiles::decode,
    ): Filled {
        // Les trous, dans un seul tableau : les waypoints d'abord, puis les points de trace dans l'ordre
        // des traces.
        val wptHoles = ArrayList<Int>()
        val lineHoles = ArrayList<IntArray>()
        val coords = ArrayList<LonLat>()
        points.forEachIndexed { i, p ->
            if (needsElevation(p)) { wptHoles.add(i); coords.add(LonLat(p.lon, p.lat)) }
        }
        lines.forEachIndexed { li, line ->
            line.forEachIndexed { pi, p ->
                if (p.ele == null) { lineHoles.add(intArrayOf(li, pi)); coords.add(LonLat(p.lon, p.lat)) }
            }
        }
        if (coords.isEmpty()) return Filled(points, lines)

        val z = arrayOfNulls<Double>(coords.size)
        // La passe mondiale ne s'ouvre que si le reseau a repondu a la premiere : sans lui, elle ne ferait
        // qu'aligner les memes echecs.
        if (!francePass(coords, z, services, fetch)) worldPass(coords, z, services, fetch, decodeTile)
        if (z.all { it == null }) return Filled(points, lines)

        return Filled(
            applyToPoints(points, wptHoles, z),
            applyToLines(lines, lineHoles, z, wptHoles.size),
        )
    }

    /** Un waypoint sans altitude : la propriete absente, ou vide. Un waypoint qui en porte deja une n'est
     *  pas retouche, y compris quand elle vient d'un GPS moins exact que le modele de terrain - c'est la
     *  mesure du fichier importe, elle appartient a l'utilisateur. */
    private fun needsElevation(p: PointFeature): Boolean {
        val v = p.props[ELE_PROP] ?: return true
        return v is PropValue.Text && v.value.isBlank()
    }

    /**
     * Passe francaise : l'IGN, par paquets de deux cents points. Rend vrai si le RESEAU a manque, auquel
     * cas il n'y a rien a esperer de la passe suivante non plus.
     *
     * Le service ne connaissant pas ses propres frontieres autrement qu'en repondant "pas de donnee", un
     * fichier entierement etranger lui couterait autant de requetes inutiles qu'a une trace francaise. D'ou
     * l'abandon des le premier paquet quand il revient entierement vide : une trace commencant hors de
     * France passe directement au modele mondial.
     *
     * Elle est sautee sans une seule requete au-dela de [MAX_IGN_BATCHES] paquets : la passe mondiale y est
     * moins chere, son cout ne suivant pas le nombre de points.
     */
    private suspend fun francePass(
        coords: List<LonLat>, z: Array<Double?>, services: ElevationServices, fetch: ElevationFetcher,
    ): Boolean {
        if (coords.size > MAX_IGN_BATCHES * IgnElevation.MAX_POINTS) return false
        var i = 0
        while (i < coords.size) {
            val end = min(i + IgnElevation.MAX_POINTS, coords.size)
            val batch = coords.subList(i, end)
            val r = fetch(IgnElevation.url(services.ign, batch))
            if (r.status == 0) return true
            val found = r.body?.let { IgnElevation.parse(it, batch.size) } ?: return false
            for (k in found.indices) z[i + k] = found[k]
            if (i == 0 && found.all { it == null }) return false
            i = end
        }
        return false
    }

    /**
     * Passe mondiale : les tuiles de relief, pour les seuls points que l'IGN n'a pas servis (cf. [TerrainTiles]). Une
     * requete par tuile, quel que soit le nombre de points qu'elle porte. Une tuile refusee ou illisible laisse ses
     * points sans altitude. S'arrete si le reseau manque en cours de route.
     *
     * Une trace qui demande trop de tuiles n'est PAS completee a moitie : on renonce avant la premiere requete,
     * pour un profil que la regle du tout ou rien refuserait au bout.
     */
    private suspend fun worldPass(
        coords: List<LonLat>, z: Array<Double?>, services: ElevationServices, fetch: ElevationFetcher,
        decodeTile: (ByteArray) -> TerrainTiles.Heights?,
    ) {
        val missing = z.indices.filter { z[it] == null }
        val points = missing.map { coords[it] }
        val plan = TerrainTiles.plan(points) ?: return
        for ((tile, ranks) in plan) {
            val response = fetch(TerrainTiles.url(services.world, tile))
            if (response.status == 0) return
            val heights = response.bytes?.let(decodeTile) ?: continue
            for (rank in ranks) z[missing[rank]] = TerrainTiles.elevationAt(points[rank], tile, heights)
        }
    }

    /** Les waypoints, chacun complete pour son compte. */
    private fun applyToPoints(
        points: List<PointFeature>, holes: List<Int>, z: Array<Double?>,
    ): List<PointFeature> {
        if (holes.isEmpty()) return points
        val out = points.toMutableList()
        holes.forEachIndexed { k, idx ->
            val ele = z[k] ?: return@forEachIndexed
            val props = LinkedHashMap(out[idx].props)
            props[ELE_PROP] = PropValue.Text(String.format(Locale.US, "%.1f", ele))
            out[idx] = out[idx].copy(props = props)
        }
        return out
    }

    /** Les traces, chacune completee entierement ou laissee telle quelle (cf. la regle du tout ou rien). */
    private fun applyToLines(
        lines: List<List<TrackPoint>>, holes: List<IntArray>, z: Array<Double?>, offset: Int,
    ): List<List<TrackPoint>> {
        if (holes.isEmpty()) return lines
        // Altitudes trouvees, rangees par trace puis par point, et la liste des traces incompletes.
        val byLine = HashMap<Int, HashMap<Int, Double>>()
        val broken = HashSet<Int>()
        holes.forEachIndexed { k, hole ->
            val li = hole[0]
            val ele = z[offset + k]
            if (ele == null) broken.add(li) else byLine.getOrPut(li) { HashMap() }[hole[1]] = ele
        }
        return lines.mapIndexed { li, line ->
            val found = byLine[li]
            if (found == null || li in broken) line
            else line.mapIndexed { pi, p -> if (p.ele != null) p else p.copy(ele = found[pi]) }
        }
    }
}
