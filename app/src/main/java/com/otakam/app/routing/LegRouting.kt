package com.otakam.app.routing

import com.otakam.app.domain.geo.LegSource
import com.otakam.app.domain.geo.RouteLegs
import com.otakam.app.domain.geo.TrackMath
import com.otakam.app.domain.model.TrackPoint

/**
 * Le calcul des troncons d'une trace en cours d'edition (cf. RouteLegs.plan).
 *
 * Tout ou rien : un seul troncon sans chemin, ou un reseau absent, et rien ne change. L'appelant garde alors le
 * parcours d'avant et dit la raison, la meme que pour un itineraire ordinaire (cf. [RouteOutcome]).
 */
object LegRouting {

    sealed interface Outcome {
        data class Done(val route: RouteLegs) : Outcome
        data object NoRoute : Outcome
        data object Unreachable : Outcome
    }

    /** En deca, les deux bouts sont au meme endroit : le moteur refuse un trajet de longueur nulle. */
    private const val SAME_PLACE_M = 1.0

    /**
     * Complete [plan] en demandant a [route] chaque troncon manquant, entre deux points en (lat, lon) (cf.
     * Router.route). L'un apres l'autre : le moteur du telephone prend trop de memoire pour en mener deux, et le
     * premier refus evite les demandes suivantes.
     */
    suspend fun complete(
        plan: RouteLegs.Plan, route: suspend (List<Pair<Double, Double>>) -> RouteOutcome,
    ): Outcome {
        val computed = plan.requests.map { request ->
            if (TrackMath.haversine(request.fromLon, request.fromLat, request.toLon, request.toLat) < SAME_PLACE_M) {
                val ends = listOf(TrackPoint(request.fromLon, request.fromLat), TrackPoint(request.toLon, request.toLat))
                return@map LegSource(ends, original = false, seconds = 0.0)
            }
            val outcome = route(listOf(request.fromLat to request.fromLon, request.toLat to request.toLon))
            when (outcome) {
                RouteOutcome.NoRoute -> return Outcome.NoRoute
                RouteOutcome.Unreachable -> return Outcome.Unreachable
                is RouteOutcome.Done -> {
                    val result = outcome.result
                    if (result.points.size < 2) return Outcome.NoRoute
                    LegSource(result.points, original = false, seconds = result.seconds, ways = result.segments,
                        offline = outcome.offline)
                }
            }
        }
        return Outcome.Done(plan.complete(computed))
    }
}
