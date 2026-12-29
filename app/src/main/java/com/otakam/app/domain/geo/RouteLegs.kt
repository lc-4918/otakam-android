package com.otakam.app.domain.geo

import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.domain.model.WaySegment
import kotlinx.serialization.Serializable

/** Une etape du parcours edite. [id] est celui de sa ligne : une etape deplacee le garde et change de coordonnees. */
@Serializable
data class RouteStop(val id: Long, val lon: Double, val lat: Double)

/**
 * Un trace dont les troncons sont des portions : la trace d'origine, ou le resultat d'un calcul du moteur.
 *
 * [ways] decrit les voies de tout le trace : le recalage pour la trace d'origine (cf. TraceMatch), le moteur
 * pour un calcul. Vide quand on ne les connait pas. [seconds] est nul quand la duree n'est pas connue.
 */
class LegSource(
    val points: List<TrackPoint>,
    val original: Boolean,
    val seconds: Double? = null,
    val ways: List<WaySegment> = emptyList(),
    val offline: Boolean = false,
) {
    init { require(points.size >= 2) { "Un trace a au moins deux points" } }

    private val vertexAlongM = DoubleArray(points.size).also { alongM ->
        for (index in 1 until points.size) alongM[index] = alongM[index - 1] + distanceM(points[index - 1], points[index])
    }

    val lengthM: Double get() = vertexAlongM.last()

    /** Le point situe a [alongM] metres du depart : un sommet s'il y en a un la, sinon un point interpole, sans heure. */
    fun pointAt(alongM: Double): TrackPoint {
        val next = vertexAlongM.indexOfFirst { it >= alongM - SAME_SPOT_M }
        if (next < 0) return points.last()
        if (next == 0 || vertexAlongM[next] <= alongM + SAME_SPOT_M) return points[next]
        val before = points[next - 1]
        val after = points[next]
        val ratio = (alongM - vertexAlongM[next - 1]) / (vertexAlongM[next] - vertexAlongM[next - 1])
        val elevation = if (before.ele != null && after.ele != null) before.ele + (after.ele - before.ele) * ratio else null
        return TrackPoint(before.lon + (after.lon - before.lon) * ratio, before.lat + (after.lat - before.lat) * ratio, elevation)
    }

    /** Les points de [startM] a [endM]. Les sommets sont rendus tels quels, seuls les deux bouts peuvent etre interpoles. */
    fun slice(startM: Double, endM: Double): List<TrackPoint> {
        val firstVertex = vertexAlongM.indexOfFirst { it >= startM - SAME_SPOT_M }
        val lastVertex = vertexAlongM.indexOfLast { it <= endM + SAME_SPOT_M }
        if (firstVertex < 0 || firstVertex > lastVertex) return listOf(pointAt(startM), pointAt(endM))
        return buildList {
            if (vertexAlongM[firstVertex] > startM + SAME_SPOT_M) add(pointAt(startM))
            addAll(points.subList(firstVertex, lastVertex + 1))
            if (vertexAlongM[lastVertex] < endM - SAME_SPOT_M) add(pointAt(endM))
        }
    }

    /**
     * Les voies de [startM] a [endM], dont les longueurs font exactement celle de la portion. Les longueurs du
     * moteur sont ramenees a celles du trace, comme dans RouteDetails.ranges. Une voie sans attributs quand on
     * ne sait rien : les voies des troncons suivants resteraient sinon decalees sur la carte.
     */
    fun waysBetween(startM: Double, endM: Double): List<WaySegment> {
        if (endM <= startM) return emptyList()
        val describedM = ways.sumOf { it.meters }
        if (describedM <= 0.0) return listOf(WaySegment(endM - startM, ""))
        val scale = lengthM / describedM
        var wayStartM = 0.0
        return ways.mapNotNull { way ->
            val wayEndM = wayStartM + way.meters * scale
            val sharedM = minOf(wayEndM, endM) - maxOf(wayStartM, startM)
            wayStartM = wayEndM
            if (sharedM > 0.0) way.copy(meters = sharedM) else null
        }
    }

    /** La part de la duree qui revient a la portion, d'apres sa longueur. */
    fun secondsBetween(startM: Double, endM: Double): Double? =
        seconds?.let { if (lengthM > 0.0) it * (endM - startM) / lengthM else 0.0 }

    companion object {
        /** Ecart sous lequel une position le long du trace est celle du sommet voisin. */
        private const val SAME_SPOT_M = 0.01
    }
}

/** Le troncon entre deux etapes : la portion de [source] qui va de [startM] a [endM]. */
data class RouteLeg(val source: LegSource, val startM: Double, val endM: Double) {
    val points: List<TrackPoint> get() = source.slice(startM, endM)

    /** [next] continue ce troncon sur le meme trace : les deux n'en font qu'un. */
    fun continuesInto(next: RouteLeg): Boolean = source === next.source && endM == next.startM
}

/** Le parcours d'un seul tenant, pret pour TrackMath.compute. [seconds] est nul si la duree d'un troncon est inconnue. */
class AssembledRoute(
    val points: List<TrackPoint>,
    val seconds: Double?,
    /** Vide quand aucun troncon n'a de voies connues. */
    val ways: List<WaySegment>,
    val offline: Boolean,
)

/**
 * Une trace en cours d'edition, decoupee en troncons entre ses etapes.
 *
 * Changer les etapes ne recalcule que les troncons qui les touchent (cf. [plan]). Les autres gardent leurs points
 * tels quels. Une portion et non une copie des points : couper un troncon puis reunir ses deux moities rend
 * exactement le trace d'avant.
 *
 * Aucun reglage n'entre ici : changer l'adresse du moteur, les preferences ou le lissage ne redemande rien.
 * Seule la discipline refait tout le parcours, sur demande (cf. [planAll]).
 *
 * Immuable : tant qu'un calcul n'a pas abouti, le parcours d'avant reste entier. Sans dependance Android.
 */
class RouteLegs private constructor(val stops: List<RouteStop>, val legs: List<RouteLeg>) {

    /** Ce qu'il faut demander au moteur : un trajet entre deux points, pour le troncon de rang [legIndex]. */
    data class Request(
        val legIndex: Int,
        val fromLon: Double, val fromLat: Double,
        val toLon: Double, val toLat: Double,
    )

    /** Les troncons repris pour de nouvelles etapes, et ceux qui restent a calculer. */
    class Plan internal constructor(private val stops: List<RouteStop>, private val kept: List<RouteLeg?>) {

        /**
         * Les calculs a faire, dans l'ordre du parcours. Un troncon calcule part du bout de son voisin garde et
         * non de l'etape, qui peut etre a cote du trace : le parcours aurait sinon un trou.
         */
        val requests: List<Request> = kept.indices.filter { kept[it] == null }.map { legIndex ->
            val start = kept.getOrNull(legIndex - 1)?.let { it.source.pointAt(it.endM) }
            val end = kept.getOrNull(legIndex + 1)?.let { it.source.pointAt(it.startM) }
            val from = stops[legIndex]
            val to = stops[legIndex + 1]
            Request(legIndex, start?.lon ?: from.lon, start?.lat ?: from.lat, end?.lon ?: to.lon, end?.lat ?: to.lat)
        }

        /** Le parcours complete par [computed], un trace par demande et dans le meme ordre (cf. [requests]). */
        fun complete(computed: List<LegSource>): RouteLegs {
            require(computed.size == requests.size) { "Un trace par troncon a calculer" }
            val computedByLeg = requests.map { it.legIndex }.zip(computed).toMap()
            return RouteLegs(stops, kept.mapIndexed { legIndex, leg ->
                leg ?: computedByLeg.getValue(legIndex).let { RouteLeg(it, 0.0, it.lengthM) }
            })
        }
    }

    /**
     * Les troncons a garder et a calculer pour passer par [newStops], au moins deux.
     *
     * - Deux etapes qui se suivaient deja gardent leur troncon.
     * - Une etape retiree reunit ses deux troncons, s'ils sont la suite l'un de l'autre sur le meme trace.
     * - Une etape ajoutee ou deposee sur le trace, a [ON_ROUTE_M] pres, coupe le troncon ou elle tombe.
     * - Tout le reste se calcule.
     */
    fun plan(newStops: List<RouteStop>): Plan {
        require(newStops.size >= 2) { "Un parcours a au moins deux etapes" }
        val oldRanks = stops.withIndex().associate { (rank, stop) -> stop to rank }
        val remaining = newStops.toSet()
        val planned = arrayOfNulls<RouteLeg>(newStops.size - 1)
        var from = 0
        while (from < newStops.lastIndex) {
            // Jusqu'a la prochaine etape deja connue : entre les deux, il n'y a que des etapes neuves ou deplacees.
            var to = from + 1
            while (to < newStops.lastIndex && newStops[to] !in oldRanks) to++
            val span = spanBetween(oldRanks[newStops[from]], oldRanks[newStops[to]], remaining)
            if (span != null) {
                cut(span, newStops.subList(from, to + 1)).forEachIndexed { offset, leg -> planned[from + offset] = leg }
            }
            from = to
        }
        return Plan(newStops, planned.toList())
    }

    /** Tous les troncons a calculer : la discipline a change. */
    fun planAll(newStops: List<RouteStop> = stops): Plan {
        require(newStops.size >= 2) { "Un parcours a au moins deux etapes" }
        return Plan(newStops, List(newStops.size - 1) { null })
    }

    /** Le meme parcours, les voies de la trace d'origine connues : le recalage repond apres l'ouverture. */
    fun withOriginalWays(ways: List<WaySegment>): RouteLegs {
        val original = legs.firstOrNull { it.source.original }?.source ?: return this
        val described = LegSource(original.points, original = true, seconds = original.seconds, ways = ways)
        return RouteLegs(stops, legs.map { if (it.source === original) it.copy(source = described) else it })
    }

    /** Un troncon au moins vient d'un calcul : le trace n'est plus celui d'origine. */
    val hasComputedLeg: Boolean get() = legs.any { !it.source.original }

    /** Une portion de la trace d'origine est encore la, et ses voies ne sont pas connues (cf. [withOriginalWays]). */
    val originalWaysMissing: Boolean get() = legs.any { it.source.original && it.source.ways.isEmpty() }

    /**
     * [wantedStops], ceux du parcours repris quand ils sont au meme endroit. Designer une nouvelle arrivee fait de
     * l'ancienne une etape neuve au meme point : sans cela, le troncon qui y mene se recalculerait pour rien.
     */
    fun reuseStops(wantedStops: List<RouteStop>): List<RouteStop> {
        val unclaimed = stops.toMutableList()
        val claimed = wantedStops.map { stop -> stop.takeIf { unclaimed.remove(it) } }
        return wantedStops.mapIndexed { index, wanted ->
            claimed[index] ?: unclaimed.firstOrNull { it.lon == wanted.lon && it.lat == wanted.lat }
                ?.also { unclaimed.remove(it) } ?: wanted
        }
    }

    /** La place de chaque etape le long du parcours assemble, en metres depuis le depart (cf. RouteStep.alongM). */
    fun stopPositionsM(): List<Double> {
        var reachedM = 0.0
        return listOf(0.0) + legs.mapIndexed { index, leg ->
            val previous = legs.getOrNull(index - 1)
            if (previous != null && !previous.continuesInto(leg)) {
                val gapM = distanceM(previous.source.pointAt(previous.endM), leg.source.pointAt(leg.startM))
                if (gapM > SAME_POINT_M) reachedM += gapM
            }
            reachedM += leg.endM - leg.startM
            reachedM
        }
    }

    /** De quoi reprendre l'edition apres la mort du processus (cf. [restore]). */
    fun saved(): SavedRouteLegs {
        val sources = legs.map { it.source }.distinct()
        return SavedRouteLegs(
            stops = stops,
            sources = sources.map { source ->
                SavedLegSource(
                    lon = source.points.map { it.lon }, lat = source.points.map { it.lat },
                    ele = source.points.map { it.ele }, timeMs = source.points.map { it.timeMs },
                    original = source.original, seconds = source.seconds, ways = source.ways, offline = source.offline,
                )
            },
            legs = legs.map { SavedLeg(sources.indexOf(it.source), it.startM, it.endM) },
        )
    }

    /**
     * Le troncon qui va de l'etape de rang [fromRank] a celle de rang [toRank], ou null s'il n'y en a pas d'un
     * seul tenant. Une etape intermediaire encore dans la liste ([remaining]) a ete deplacee dans l'ordre : le
     * trace qui y passait ferait alors un detour.
     */
    private fun spanBetween(fromRank: Int?, toRank: Int?, remaining: Set<RouteStop>): RouteLeg? {
        if (fromRank == null || toRank == null || toRank <= fromRank) return null
        if ((fromRank + 1 until toRank).any { stops[it] in remaining }) return null
        val span = legs.subList(fromRank, toRank)
        if (span.zipWithNext().any { (leg, next) -> !leg.continuesInto(next) }) return null
        return span.first().copy(endM = span.last().endM)
    }

    /** [span] coupe aux etapes [spanStops], ses deux bouts compris. Null pour un troncon dont un bout est a cote. */
    private fun cut(span: RouteLeg, spanStops: List<RouteStop>): List<RouteLeg?> {
        if (spanStops.size == 2) return listOf(span)
        val placed = RouteStepPlacement.place(span.points, spanStops.map { RouteStep(emptyList(), it.lon, it.lat) })
        if (placed.isEmpty()) return List(spanStops.size - 1) { null }
        val positionsM = placed.mapIndexed { index, step ->
            when (index) {
                0 -> span.startM
                placed.lastIndex -> span.endM
                else -> (span.startM + step.alongM).coerceIn(span.startM, span.endM).takeIf {
                    val spot = span.source.pointAt(it)
                    TrackMath.haversine(spot.lon, spot.lat, step.lon, step.lat) <= ON_ROUTE_M
                }
            }
        }
        return positionsM.zipWithNext { startM, endM ->
            if (startM == null || endM == null) null else RouteLeg(span.source, startM, endM)
        }
    }

    /**
     * Le parcours bout a bout. Sans troncon calcule, ce sont les points d'origine, heures comprises. Avec, les
     * heures tombent : elles ne diraient plus rien du parcours.
     */
    fun assemble(): AssembledRoute {
        val pieces = legs.fold(mutableListOf<RouteLeg>()) { merged, leg ->
            val previous = merged.lastOrNull()
            if (previous != null && previous.continuesInto(leg)) merged[merged.lastIndex] = previous.copy(endM = leg.endM)
            else merged += leg
            merged
        }
        val lines = LegElevation.align(pieces.map { LegElevation.Piece(it.points, it.source.original) })
        val points = ArrayList<TrackPoint>(lines.sumOf { it.size })
        val ways = ArrayList<WaySegment>()
        lines.forEachIndexed { index, line ->
            val previous = points.lastOrNull()
            val gapM = if (previous == null) 0.0 else distanceM(previous, line.first())
            when {
                previous == null || gapM > SAME_POINT_M -> points += line
                // Le meme point des deux cotes : celui de la trace d'origine reste.
                pieces[index].source.original -> { points.removeAt(points.lastIndex); points += line }
                else -> points += line.subList(1, line.size)
            }
            if (gapM > SAME_POINT_M) ways += WaySegment(gapM, "")
            ways += pieces[index].source.waysBetween(pieces[index].startM, pieces[index].endM)
        }
        val durations = pieces.map { it.source.secondsBetween(it.startM, it.endM) }
        return AssembledRoute(
            points = if (pieces.size == 1 && pieces.single().source.original) points else points.map { it.copy(timeMs = null) },
            seconds = if (durations.any { it == null }) null else durations.sumOf { it ?: 0.0 },
            ways = if (pieces.all { it.source.ways.isEmpty() }) emptyList() else ways,
            offline = pieces.any { it.source.offline },
        )
    }

    companion object {
        /**
         * Distance au trace sous laquelle une etape est dessus. La precision d'un doigt sur la carte, pas plus :
         * au-dela, on designe peut-etre le chemin d'a cote.
         */
        const val ON_ROUTE_M = 15.0

        /** Deux points plus proches que cela n'en font qu'un, a la jonction de deux troncons. */
        private const val SAME_POINT_M = 0.05

        /** Le parcours garde par [saved], ou null si ce qu'on relit ne se tient pas. */
        fun restore(saved: SavedRouteLegs): RouteLegs? {
            if (saved.stops.size < 2 || saved.legs.size != saved.stops.size - 1) return null
            val sources = saved.sources.map { source ->
                val pointCount = source.lon.size
                if (pointCount < 2 || listOf(source.lat.size, source.ele.size, source.timeMs.size).any { it != pointCount }) return null
                LegSource(
                    points = source.lon.indices.map { TrackPoint(source.lon[it], source.lat[it], source.ele[it], source.timeMs[it]) },
                    original = source.original, seconds = source.seconds, ways = source.ways, offline = source.offline,
                )
            }
            return RouteLegs(saved.stops, saved.legs.map { leg ->
                RouteLeg(sources.getOrNull(leg.source) ?: return null, leg.startM, leg.endM)
            })
        }

        /**
         * La trace [original] a l'ouverture, sans aucun calcul. [positionsM] donne la place de chaque etape le long
         * du trace, dans l'ordre (cf. RouteStep.alongM). La premiere est au depart et la derniere a l'arrivee.
         */
        fun open(original: LegSource, stops: List<RouteStop>, positionsM: List<Double>): RouteLegs {
            require(stops.size >= 2 && stops.size == positionsM.size) { "Une position par etape, au moins deux etapes" }
            var reachedM = 0.0
            val bounds = positionsM.mapIndexed { index, positionM ->
                reachedM = when (index) {
                    0 -> 0.0
                    positionsM.lastIndex -> original.lengthM
                    else -> positionM.coerceIn(reachedM, original.lengthM)
                }
                reachedM
            }
            return RouteLegs(stops, bounds.zipWithNext { startM, endM -> RouteLeg(original, startM, endM) })
        }
    }
}

/** Un [LegSource] sur le disque : ses points en colonnes, bien plus courtes que des objets. */
@Serializable
data class SavedLegSource(
    val lon: List<Double>, val lat: List<Double>, val ele: List<Double?>, val timeMs: List<Long?>,
    val original: Boolean, val seconds: Double? = null, val ways: List<WaySegment> = emptyList(), val offline: Boolean = false,
)

/** Un [RouteLeg] sur le disque ; [source] est le rang de son trace dans [SavedRouteLegs.sources]. */
@Serializable
data class SavedLeg(val source: Int, val startM: Double, val endM: Double)

/** Un [RouteLegs] sur le disque (cf. RouteLegs.saved). */
@Serializable
data class SavedRouteLegs(val stops: List<RouteStop>, val sources: List<SavedLegSource>, val legs: List<SavedLeg>)

private fun distanceM(from: TrackPoint, to: TrackPoint) = TrackMath.haversine(from.lon, from.lat, to.lon, to.lat)
