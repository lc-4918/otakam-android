package com.otakam.app.ui.planner

import com.otakam.app.domain.geo.LegSource
import com.otakam.app.domain.geo.RouteLegs
import com.otakam.app.domain.geo.RouteStepDeduction
import com.otakam.app.domain.geo.RouteStop
import com.otakam.app.domain.geo.TrackMath
import com.otakam.app.domain.model.ComputedTrack
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.domain.model.WaySegment

/** Ou en est la recherche des voies de la trace d'origine, qui n'a lieu que si l'on ouvre les details. */
enum class OriginalWaysState { UNASKED, SEARCHING, KNOWN, UNAVAILABLE }

/**
 * Une trace de la bibliotheque dont le planificateur modifie les etapes.
 *
 * [legs] est le parcours affiche, calcule pour la discipline [legsProfile]. Les etapes du panneau peuvent etre en
 * avance sur lui le temps d'un calcul (cf. RoutePlannerState.editSettled).
 */
data class EditedTrack(
    val layerId: Long,
    val name: String,
    /** La trace avait des heures de passage : elles tombent des qu'un troncon est calcule. */
    val hadTimes: Boolean,
    /** La duree de la trace d'origine est une estimation de marche, et non un temps mesure. */
    val secondsEstimated: Boolean,
    val openedStops: List<RouteStop>,
    val openedProfile: RoutingProfile,
    val legs: RouteLegs,
    val legsProfile: RoutingProfile,
    val originalWays: List<WaySegment> = emptyList(),
    val waysState: OriginalWaysState = OriginalWaysState.UNASKED,
) {
    /** Enregistrer ferait perdre les heures de passage. */
    val losesTimes: Boolean get() = hadTimes && legs.hasComputedLeg

    /** Le parcours affiche differe de la trace ouverte. */
    val modified: Boolean get() =
        legs.stops != openedStops || legsProfile != openedProfile || legs.hasComputedLeg
}

/** Ce qu'il faut pour ouvrir une trace dans le planificateur, prepare hors du fil principal (cf. [prepare]). */
class TrackOpening(
    val layerId: Long,
    val name: String,
    val profile: RoutingProfile,
    val original: LegSource,
    val hadTimes: Boolean,
    val secondsEstimated: Boolean,
    /** Les etapes dans l'ordre. Une etape sans nom porte un nom provisoire, et son rang est dans [unnamed]. */
    val steps: List<RouteStep>,
    val unnamed: Set<Int>,
    val track: ComputedTrack,
) {
    companion object {
        /**
         * La trace [line] et ses etapes gardees ([storedSteps]), sinon deduites. Aucun calcul d'itineraire.
         *
         * [movingSeconds] est le temps mesure, nul sans heures. Sans lui, une marche s'estime par son relief, et la
         * duree d'une sortie a velo reste inconnue. Null si la trace n'a pas deux points.
         */
        fun prepare(
            layerId: Long, name: String, profile: RoutingProfile,
            line: List<TrackPoint>, storedSteps: List<RouteStep>, points: List<PointFeature>,
            movingSeconds: Double?, ways: List<WaySegment>, smoothingM: Double,
            distanceLabel: (alongM: Double) -> String,
        ): TrackOpening? {
            if (line.size < 2) return null
            val steps = storedSteps.takeIf { it.size in 2..MaxPlannerSteps } ?: RouteStepDeduction.deduce(line, points)
            if (steps.size < 2) return null
            val track = TrackMath.compute(line, smoothingM = smoothingM, maxPoints = 0, ignoreStops = false)
            val hadTimes = line.any { it.timeMs != null }
            val measured = movingSeconds?.takeIf { hadTimes && it > 0.0 }
            val estimated = if (measured == null && profile == RoutingProfile.FOOT && track.hasZ)
                TrackMath.toblerSeconds(track.samples).takeIf { it > 0.0 } else null
            return TrackOpening(
                layerId = layerId, name = name, profile = profile,
                original = LegSource(line, original = true, seconds = measured ?: estimated, ways = ways),
                hadTimes = hadTimes, secondsEstimated = estimated != null,
                steps = steps.map { if (it.lines.isEmpty()) it.copy(lines = listOf(distanceLabel(it.alongM))) else it },
                unnamed = steps.indices.filter { steps[it].lines.isEmpty() }.toSet(),
                track = track,
            )
        }
    }
}

/** Une etape deduite qui porte encore son nom provisoire [label], en attendant son adresse. */
data class UnnamedStep(val stepId: Long, val label: String, val lon: Double, val lat: Double, val alongM: Double)
