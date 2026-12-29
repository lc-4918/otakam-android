package com.otakam.app.geocode

import com.otakam.app.domain.model.RouteStep

/** Le nom des etapes deduites d'une trace (cf. RouteStepDeduction) : l'adresse du lieu, choix de Luc du 2026-12-29. */
object RouteStepNaming {

    /**
     * [steps], celles sans nom nommees par [addressOf], une fonction de (lon, lat) : l'adresse, une liste vide quand
     * il n'y a rien a cet endroit, null quand rien n'a pu repondre (cf. PlaceSearch.trackAddressAt).
     *
     * [distanceLabel] nomme le reste d'apres la position en metres, "km 12" : des coordonnees ne diraient rien dans
     * une liste. Une demande a la fois, le service public est partage. Au premier silence on n'insiste pas : douze
     * delais d'attente a la suite dureraient des minutes hors reseau.
     */
    suspend fun name(
        steps: List<RouteStep>,
        distanceLabel: (alongM: Double) -> String,
        addressOf: suspend (lon: Double, lat: Double) -> List<String>?,
    ): List<RouteStep> {
        // Le depart et l'arrivee d'une boucle sont au meme endroit.
        val known = HashMap<Pair<Double, Double>, List<String>>()
        var reachable = true
        return steps.map { step ->
            if (step.lines.isNotEmpty()) return@map step
            val place = step.lon to step.lat
            val address = known[place] ?: if (!reachable) null else {
                // Une seconde tentative : le premier appel paie l'ouverture de la liaison et echoue parfois.
                val found = addressOf(step.lon, step.lat) ?: addressOf(step.lon, step.lat)
                if (found == null) reachable = false else known[place] = found
                found
            }
            step.copy(lines = address.orEmpty().ifEmpty { listOf(distanceLabel(step.alongM)) })
        }
    }
}
