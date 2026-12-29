package com.otakam.app.domain.geo

import com.otakam.app.domain.model.TrackPoint

/**
 * L'altitude d'un parcours fait de morceaux d'origine et de morceaux calcules.
 *
 * Les deux ne viennent pas de la meme mesure : l'altitude d'un GPS et celle du modele de terrain du moteur
 * different couramment de dix metres et plus. Mises bout a bout, elles feraient une marche a chaque jonction, donc
 * un denivele et une pente qui n'existent pas. Les morceaux calcules sont donc decales pour rejoindre leurs voisins.
 * Les morceaux d'origine ne changent jamais.
 */
internal object LegElevation {

    class Piece(val points: List<TrackPoint>, val original: Boolean)

    fun align(pieces: List<Piece>): List<List<TrackPoint>> {
        val originals = pieces.filter { it.original }
        if (originals.isEmpty() || originals.size == pieces.size) return pieces.map { it.points }
        // La trace d'origine n'a pas d'altitude : le profil n'en montrerait que des bouts, et zero entre eux.
        if (originals.all { piece -> piece.points.all { it.ele == null } }) {
            return pieces.map { piece -> piece.points.map { it.copy(ele = null) } }
        }
        val aligned = pieces.map { it.points }.toMutableList()
        var index = 0
        while (index < pieces.size) {
            if (pieces[index].original) { index++; continue }
            // Des morceaux calcules qui se suivent viennent de la meme mesure : un seul decalage pour tous.
            val runStart = index
            while (index < pieces.size && !pieces[index].original) index++
            val run = pieces.subList(runStart, index).flatMap { it.points }
            val before = pieces.getOrNull(runStart - 1)?.points?.last()?.ele
            val after = pieces.getOrNull(index)?.points?.first()?.ele
            val joined = join(run, before, after)
            var taken = 0
            for (pieceIndex in runStart until index) {
                val size = pieces[pieceIndex].points.size
                aligned[pieceIndex] = joined.subList(taken, taken + size)
                taken += size
            }
        }
        return aligned
    }

    /**
     * [run] decale pour partir de [before] et arriver a [after]. Le decalage passe de l'un a l'autre au fil de la
     * distance. Un seul bout connu : le meme decalage partout, le denivele du morceau ne change alors pas.
     */
    private fun join(run: List<TrackPoint>, before: Double?, after: Double?): List<TrackPoint> {
        if (before == null && after == null) return run
        val alongM = DoubleArray(run.size)
        for (index in 1 until run.size) {
            alongM[index] = alongM[index - 1] +
                TrackMath.haversine(run[index - 1].lon, run[index - 1].lat, run[index].lon, run[index].lat)
        }
        val totalM = alongM.last()
        val elevations = filled(run.map { it.ele }, alongM, before, after)
        val startShift = before?.minus(elevations.first())
        val endShift = after?.minus(elevations.last())
        return run.mapIndexed { index, point ->
            val ratio = if (totalM > 0.0) alongM[index] / totalM else 0.0
            val from = startShift ?: endShift ?: 0.0
            val to = endShift ?: startShift ?: 0.0
            point.copy(ele = elevations[index] + from + (to - from) * ratio)
        }
    }

    /**
     * Les altitudes, les manquantes interpolees entre leurs voisines connues : le calcul de trace lirait zero (cf.
     * TrackMath.compute). Sans aucune altitude, une ligne droite entre les deux morceaux voisins.
     */
    private fun filled(elevations: List<Double?>, alongM: DoubleArray, before: Double?, after: Double?): List<Double> {
        val known = elevations.indices.filter { elevations[it] != null }
        if (known.isEmpty()) {
            val from = before ?: after ?: 0.0
            val to = after ?: before ?: 0.0
            val totalM = alongM.last()
            return alongM.map { if (totalM > 0.0) from + (to - from) * it / totalM else from }
        }
        val result = DoubleArray(elevations.size)
        var nextKnown = 0
        for (index in elevations.indices) {
            while (nextKnown < known.size && known[nextKnown] < index) nextKnown++
            val right = known.getOrNull(nextKnown)
            val left = if (right == index) index else known.getOrNull(nextKnown - 1)
            val leftElevation = left?.let { elevations[it] }
            val rightElevation = right?.let { elevations[it] }
            result[index] = when {
                leftElevation == null -> rightElevation ?: 0.0
                rightElevation == null -> leftElevation
                alongM[right] <= alongM[left] -> leftElevation
                else -> leftElevation + (rightElevation - leftElevation) *
                    (alongM[index] - alongM[left]) / (alongM[right] - alongM[left])
            }
        }
        return result.asList()
    }
}
