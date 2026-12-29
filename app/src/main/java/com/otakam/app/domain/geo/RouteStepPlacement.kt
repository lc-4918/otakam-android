package com.otakam.app.domain.geo

import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.TrackPoint
import kotlin.math.cos
import kotlin.math.hypot

/** La position des etapes d'un itineraire le long de son trace. Sans dependance Android. */
object RouteStepPlacement {

    /** Ecart sous lequel deux passages du trace sont a egale distance d'une etape : le premier l'emporte. */
    private const val SAME_DISTANCE_M = 0.01

    /** L'endroit retenu pour une etape : le troncon, et la part de sa longueur parcourue, de 0 a 1. */
    private class Spot(val segment: Int, val ratio: Double)

    /**
     * [steps] avec leur position le long de [line], jamais decroissante.
     *
     * La premiere est au depart et la derniere a l'arrivee. Entre les deux, chercher pour chacune le point le
     * plus proche ne suffit pas : sur une boucle ou un aller-retour, deux etapes pourraient s'inverser. On
     * choisit donc ensemble les troncons, dans l'ordre du parcours, dont la somme des ecarts est la plus
     * petite.
     *
     * Vide quand il n'y a rien a placer : moins de deux etapes, ou un trace de moins de deux points.
     */
    fun place(line: List<TrackPoint>, steps: List<RouteStep>): List<RouteStep> {
        if (steps.size < 2 || line.size < 2) return emptyList()
        val vertexAlongM = DoubleArray(line.size)
        for (index in 1 until line.size) {
            val previous = line[index - 1]
            val current = line[index]
            vertexAlongM[index] = vertexAlongM[index - 1] +
                TrackMath.haversine(previous.lon, previous.lat, current.lon, current.lat)
        }
        val totalM = vertexAlongM.last()
        val middle = steps.subList(1, steps.size - 1)
        val placed = chooseSpots(line, middle).mapIndexed { index, spot ->
            val segmentStartM = vertexAlongM[spot.segment]
            val segmentLengthM = vertexAlongM[spot.segment + 1] - segmentStartM
            middle[index].copy(alongM = segmentStartM + spot.ratio * segmentLengthM)
        }
        return listOf(steps.first().copy(alongM = 0.0)) + placed + steps.last().copy(alongM = totalM)
    }

    /** Les memes etapes sur le trace parcouru dans l'autre sens, long de [totalM]. */
    fun reverse(steps: List<RouteStep>, totalM: Double): List<RouteStep> =
        steps.asReversed().map { it.copy(alongM = (totalM - it.alongM).coerceIn(0.0, totalM)) }

    /**
     * L'endroit de [line] retenu pour chaque etape, dans l'ordre du parcours (programmation dynamique).
     *
     * Pour chaque etape et chaque troncon, le meilleur chemin arrive soit d'un troncon precedent, soit du meme
     * troncon : l'etape ne peut alors pas etre avant celle qui la precede.
     */
    private fun chooseSpots(line: List<TrackPoint>, steps: List<RouteStep>): List<Spot> {
        if (steps.isEmpty()) return emptyList()
        val segmentCount = line.size - 1
        val ratios = Array(steps.size) { DoubleArray(segmentCount) }
        val previousSegments = Array(steps.size) { IntArray(segmentCount) }
        var previousCosts = DoubleArray(segmentCount)
        steps.forEachIndexed { stepIndex, step ->
            val costs = DoubleArray(segmentCount)
            var bestEarlier = -1
            for (segment in 0 until segmentCount) {
                val ownRatio = nearestRatio(line, segment, step)
                val sameSegmentRatio = if (stepIndex == 0) ownRatio else maxOf(ownRatio, ratios[stepIndex - 1][segment])
                val sameSegmentCost = previousCosts[segment] + awayM(line, segment, sameSegmentRatio, step)
                val earlierCost = if (bestEarlier < 0) Double.MAX_VALUE
                else previousCosts[bestEarlier] + awayM(line, segment, ownRatio, step)
                val fromEarlier = earlierCost <= sameSegmentCost + SAME_DISTANCE_M
                costs[segment] = if (fromEarlier) earlierCost else sameSegmentCost
                ratios[stepIndex][segment] = if (fromEarlier) ownRatio else sameSegmentRatio
                previousSegments[stepIndex][segment] = if (fromEarlier) bestEarlier else segment
                if (bestEarlier < 0 || previousCosts[segment] < previousCosts[bestEarlier] - SAME_DISTANCE_M) {
                    bestEarlier = segment
                }
            }
            previousCosts = costs
        }
        var segment = 0
        for (candidate in 1 until segmentCount) {
            if (previousCosts[candidate] < previousCosts[segment] - SAME_DISTANCE_M) segment = candidate
        }
        val spots = ArrayList<Spot>(steps.size)
        for (stepIndex in steps.indices.reversed()) {
            spots.add(Spot(segment, ratios[stepIndex][segment]))
            segment = previousSegments[stepIndex][segment]
        }
        return spots.asReversed()
    }

    private const val METERS_PER_LAT = 110_540.0

    private fun metersPerLon(lat: Double) = 111_320.0 * cos(Math.toRadians(lat))

    /** Ou tombe [step] sur le troncon [segment], dans le plan local (cf. TrackEdit.locate). */
    private fun nearestRatio(line: List<TrackPoint>, segment: Int, step: RouteStep): Double {
        val start = line[segment]
        val end = line[segment + 1]
        val metersPerLon = metersPerLon(step.lat)
        val segmentX = (end.lon - start.lon) * metersPerLon
        val segmentY = (end.lat - start.lat) * METERS_PER_LAT
        val squaredLength = segmentX * segmentX + segmentY * segmentY
        if (squaredLength <= 0.0) return 0.0
        val stepX = (step.lon - start.lon) * metersPerLon
        val stepY = (step.lat - start.lat) * METERS_PER_LAT
        return ((stepX * segmentX + stepY * segmentY) / squaredLength).coerceIn(0.0, 1.0)
    }

    /** L'ecart entre [step] et le point du troncon [segment] situe a [ratio] de sa longueur, en metres. */
    private fun awayM(line: List<TrackPoint>, segment: Int, ratio: Double, step: RouteStep): Double {
        val start = line[segment]
        val end = line[segment + 1]
        val lon = start.lon + (end.lon - start.lon) * ratio
        val lat = start.lat + (end.lat - start.lat) * ratio
        return hypot((step.lon - lon) * metersPerLon(step.lat), (step.lat - lat) * METERS_PER_LAT)
    }
}
