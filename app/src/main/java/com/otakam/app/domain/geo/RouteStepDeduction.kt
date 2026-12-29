package com.otakam.app.domain.geo

import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Les etapes proposees pour une trace qui n'en a pas garde : importee, ou enregistree.
 *
 * Ce sont des poignees pour la modifier, pas une description : le trace d'origine est garde tel quel (cf.
 * RouteLegs.open). Elles sont toutes posees sur le trace. Sans dependance Android.
 */
object RouteStepDeduction {

    /** Etapes intermediaires au plus, choix de Luc du 2026-12-29 : le panneau en accepte 25, il en reste a ajouter. */
    const val MAX_MIDDLE_STEPS = 10

    /** Distance au trace sous laquelle un point nomme est sur le parcours. */
    const val NEAR_ROUTE_M = 50.0

    /** Deux passages dont les distances a un point different de moins que cela se valent : le premier l'emporte. */
    private const val SAME_PASSAGE_M = 15.0

    private const val SMALLEST_INTERVAL_M = 100.0
    private const val METERS_PER_LAT = 110_540.0

    private class NamedSpot(val name: String, val alongM: Double)

    /**
     * Le depart, au plus [MAX_MIDDLE_STEPS] etapes intermediaires, et l'arrivee de [line], dans l'ordre du parcours.
     *
     * Les points nommes de [points] proches du trace passent d'abord. Des etapes a intervalle rond completent les
     * vides. Une etape sans nom a une liste [RouteStep.lines] vide (cf. geocode/RouteStepNaming).
     *
     * Vide quand le trace a moins de deux points. Une trace en plusieurs morceaux n'a pas d'etapes : a l'appelant
     * de ne pas en demander.
     */
    fun deduce(line: List<TrackPoint>, points: List<PointFeature>): List<RouteStep> {
        if (line.size < 2) return emptyList()
        val track = LegSource(line, original = true)
        val totalM = track.lengthM
        val named = points.mapNotNull { point -> nameOf(point)?.let { point to it } }
        val startName = nameNear(named, line.first())
        val endName = nameNear(named, line.last())

        // Groupes au meme endroit, les points nommes laissent des etapes pour le reste du parcours.
        val evenGapM = totalM / (MAX_MIDDLE_STEPS + 1)
        val spots = spread(namedSpots(line, named), emptyList(), totalM, MAX_MIDDLE_STEPS, evenGapM / 2)
        val marks = regularMarks(totalM)
        val intervalM = marks.firstOrNull()?.alongM ?: totalM
        // Un repere trop pres d'un point nomme ne sert a rien. Trop nombreux, les plus isoles restent.
        val freeMarks = marks.filter { mark -> spots.none { abs(it.alongM - mark.alongM) < intervalM / 2 } }
        val fillers = spread(freeMarks, spots.map { it.alongM }, totalM, MAX_MIDDLE_STEPS - spots.size, 0.0)
        val middle = (spots + fillers).sortedBy { it.alongM }

        return (listOf(NamedSpot(startName, 0.0)) + middle + NamedSpot(endName, totalM)).map { spot ->
            val place = track.pointAt(spot.alongM)
            RouteStep(listOf(spot.name).filter { it.isNotEmpty() }, place.lon, place.lat, alongM = spot.alongM)
        }
    }

    /**
     * Le nom d'un point, ou null. La propriete "name" d'abord : le premier texte d'un point GPX est souvent son
     * altitude. Les points crees dans l'application n'ont pas de propriete imposee : leur premier texte sert de titre.
     */
    internal fun nameOf(point: PointFeature): String? {
        val texts = point.props.mapNotNull { (key, value) ->
            (value as? PropValue.Text)?.value?.trim()?.lineSequence()?.first()?.trim()
                ?.takeIf { it.isNotEmpty() }?.let { key.lowercase() to it }
        }
        return texts.firstOrNull { (key, _) -> key == "name" }?.second
            ?: texts.firstOrNull { (key, text) -> key !in TECHNICAL_KEYS && text.toDoubleOrNull() == null }?.second
    }

    private val TECHNICAL_KEYS = setOf("ele", "sym", "type", "time")

    /** Le nom du point nomme le plus proche de [end], un bout du trace. Vide s'il n'y en a pas a [NEAR_ROUTE_M]. */
    private fun nameNear(named: List<Pair<PointFeature, String>>, end: TrackPoint): String = named
        .map { (point, name) -> name to TrackMath.haversine(point.lon, point.lat, end.lon, end.lat) }
        .filter { (_, awayM) -> awayM <= NEAR_ROUTE_M }
        .minByOrNull { (_, awayM) -> awayM }?.first.orEmpty()

    /** Les points proches du trace et leur position, dans l'ordre du parcours. */
    private fun namedSpots(line: List<TrackPoint>, named: List<Pair<PointFeature, String>>): List<NamedSpot> {
        if (named.isEmpty()) return emptyList()
        val vertexAlongM = DoubleArray(line.size)
        for (index in 1 until line.size) {
            val previous = line[index - 1]
            val current = line[index]
            vertexAlongM[index] = vertexAlongM[index - 1] +
                TrackMath.haversine(previous.lon, previous.lat, current.lon, current.lat)
        }
        return named.mapNotNull { (point, name) -> passageM(line, vertexAlongM, point)?.let { NamedSpot(name, it) } }
            .sortedBy { it.alongM }
    }

    /**
     * Ou le trace passe pres de [point], en metres depuis le depart, ou null s'il n'y passe pas.
     *
     * Un aller-retour y passe deux fois, a quelques metres pres selon le GPS : c'est le premier passage qui compte,
     * sauf si un autre est nettement plus proche.
     */
    private fun passageM(line: List<TrackPoint>, vertexAlongM: DoubleArray, point: PointFeature): Double? {
        class Passage(var awayM: Double, var alongM: Double)

        val metersPerLon = 111_320.0 * cos(Math.toRadians(point.lat))
        val passages = ArrayList<Passage>()
        var current: Passage? = null
        for (segment in 0 until line.size - 1) {
            val startX = (line[segment].lon - point.lon) * metersPerLon
            val startY = (line[segment].lat - point.lat) * METERS_PER_LAT
            val segmentX = (line[segment + 1].lon - point.lon) * metersPerLon - startX
            val segmentY = (line[segment + 1].lat - point.lat) * METERS_PER_LAT - startY
            val squaredLength = segmentX * segmentX + segmentY * segmentY
            val ratio = if (squaredLength <= 0.0) 0.0
            else (-(startX * segmentX + startY * segmentY) / squaredLength).coerceIn(0.0, 1.0)
            val awayM = hypot(startX + ratio * segmentX, startY + ratio * segmentY)
            if (awayM > NEAR_ROUTE_M) { current = null; continue }
            val alongM = vertexAlongM[segment] + ratio * (vertexAlongM[segment + 1] - vertexAlongM[segment])
            val passage = current ?: Passage(awayM, alongM).also { passages += it; current = it }
            if (awayM < passage.awayM) { passage.awayM = awayM; passage.alongM = alongM }
        }
        val nearestM = passages.minOfOrNull { it.awayM } ?: return null
        return passages.first { it.awayM <= nearestM + SAME_PASSAGE_M }.alongM
    }

    /**
     * [spots], au plus [atMost] : chaque fois le plus eloigne de ceux deja pris, de [takenM] et des deux bouts. Trop
     * nombreux, ils se repartissent ainsi sur tout le parcours. Aucun a moins de [smallestGapM] d'un autre.
     */
    private fun spread(
        spots: List<NamedSpot>, takenM: List<Double>, totalM: Double, atMost: Int, smallestGapM: Double,
    ): List<NamedSpot> {
        val chosen = ArrayList<NamedSpot>()
        val gapsM = DoubleArray(spots.size) { index ->
            (takenM + listOf(0.0, totalM)).minOf { abs(it - spots[index].alongM) }
        }
        while (chosen.size < atMost) {
            val farthest = gapsM.indices.maxByOrNull { gapsM[it] } ?: break
            if (gapsM[farthest] <= 0.0 || gapsM[farthest] < smallestGapM) break
            chosen += spots[farthest]
            for (index in gapsM.indices) {
                gapsM[index] = minOf(gapsM[index], abs(spots[index].alongM - spots[farthest].alongM))
            }
        }
        return chosen
    }

    /**
     * Des positions tous les 100, 200, 500 m, 1, 2, 5 km et ainsi de suite : le plus petit intervalle qui en donne au
     * plus [MAX_MIDDLE_STEPS] sur tout le trace. La derniere est au moins a un quart d'intervalle de l'arrivee.
     */
    private fun regularMarks(totalM: Double): List<NamedSpot> {
        var decadeM = SMALLEST_INTERVAL_M
        while (true) {
            for (factor in listOf(1, 2, 5)) {
                val intervalM = decadeM * factor
                val count = ((totalM - intervalM / 4) / intervalM).toInt()
                if (count <= MAX_MIDDLE_STEPS) return (1..count).map { NamedSpot("", it * intervalM) }
            }
            decadeM *= 10
        }
    }
}
