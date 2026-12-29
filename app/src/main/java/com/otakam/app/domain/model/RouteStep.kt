package com.otakam.app.domain.model

/**
 * Une etape gardee avec la trace d'un itineraire range dans la bibliotheque : toujours un lieu fixe.
 *
 * [lines] est son nom, tel que le panneau l'affiche. [mapPicked] dit qu'elle a ete montree sur la carte (cf.
 * PlannerStep.pickedOnMap). [alongM] est sa position le long du trace, en metres depuis le depart : les
 * coordonnees ne suffisent pas, un aller-retour passe deux fois au meme endroit. Elle vaut 0 tant que
 * l'etape n'a pas ete placee (cf. domain/geo/RouteStepPlacement).
 */
data class RouteStep(
    val lines: List<String>,
    val lon: Double,
    val lat: Double,
    val mapPicked: Boolean = false,
    val alongM: Double = 0.0,
)
