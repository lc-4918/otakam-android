package com.otakam.app.ui.tour

import android.content.Context
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.geocode.GeocodePlace
import com.otakam.app.routing.RouteOutcome
import com.otakam.app.routing.RouteResult
import com.otakam.app.ui.planner.StepTarget
import com.otakam.app.domain.geo.TrackMath
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Les lieux du parcours d'exemple, au bord du lac d'Annecy. Des noms propres : ils ne se traduisent pas. */
enum class DemoPlace(val key: String, label: String, lon: Double, lat: Double) {
    ANNECY("annecy", "Annecy", 6.1296, 45.8992),
    TALLOIRES("talloires", "Talloires", 6.2136, 45.8403),
    DOUSSARD("doussard", "Doussard", 6.2203, 45.7752),
    FAVERGES("faverges", "Faverges", 6.2938, 45.7465);

    val place = GeocodePlace(label, lon, lat)

    companion object {
        fun of(target: StepTarget): DemoPlace? = entries.firstOrNull { StepTarget.Place(it.place) == target }
    }
}

/**
 * Le parcours d'exemple des visites guidees : de vrais troncons entre quatre lieux, calcules une fois pour
 * toutes et livres avec l'application (assets/tours/demo-route.json, donnees OpenStreetMap).
 *
 * La visite du calcul d'itineraire marche ainsi sans reseau, sans position et sans rien demander au moteur,
 * et le parcours change vraiment quand on ajoute une etape ou qu'on en change l'ordre.
 */
class DemoRoute(private val legs: List<Leg>) {

    @Serializable
    class Leg(val from: String, val to: String, val seconds: Double, val points: List<List<Double>>)

    @Serializable
    private class LegFile(val legs: List<Leg>)

    /** Le parcours qui relie [targets] dans l'ordre. Un troncon se parcourt aussi en sens inverse. */
    fun route(targets: List<StepTarget>): RouteOutcome {
        val places = targets.map { DemoPlace.of(it) ?: return RouteOutcome.NoRoute }
        val points = mutableListOf<TrackPoint>()
        var seconds = 0.0
        places.zipWithNext { from, to ->
            val leg = legs.firstOrNull { it.from == from.key && it.to == to.key }
            val opposite = legs.firstOrNull { it.from == to.key && it.to == from.key }
            val found = leg ?: opposite ?: return RouteOutcome.NoRoute
            val ordered = if (leg != null) found.points else found.points.asReversed()
            // Le bout d'un troncon est le debut du suivant : il ne se pose qu'une fois.
            ordered.drop(if (points.isEmpty()) 0 else 1).mapTo(points) { (lon, lat, elevation) -> TrackPoint(lon, lat, elevation) }
            seconds += found.seconds
        }
        if (points.size < 2) return RouteOutcome.NoRoute
        val meters = points.zipWithNext { a, b -> TrackMath.haversine(a.lon, a.lat, b.lon, b.lat) }.sum()
        return RouteOutcome.Done(RouteResult(meters, seconds, points))
    }

    companion object {
        private const val ASSET_NAME = "tours/demo-route.json"
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(text: String): DemoRoute = DemoRoute(json.decodeFromString<LegFile>(text).legs)

        fun load(context: Context): DemoRoute =
            parse(context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() })
    }
}
