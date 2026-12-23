package com.otakam.app.poi

import com.otakam.app.domain.model.PoiCategory

/**
 * Les lieux de baignade d'Espagne embarques dans l'application (cf. tools/swimming-spots) : piscines
 * naturelles, plages de riviere et de retenue, qu'OpenStreetMap connait mal. Quelques centaines de lignes,
 * donc ni requete ni cache : ils se montrent aussi sans reseau.
 */
object SwimmingSpots {
    const val ASSET = "poi/swimming_spots.tsv"
    const val UUID_PREFIX = "swim:"
    private const val FIELD_COUNT = 3

    /** Une ligne par lieu : nom (parfois vide), latitude, longitude. Une ligne illisible est ignoree. */
    fun parse(lines: Sequence<String>): List<Poi> = lines.mapNotNull { line ->
        val fields = line.split('\t')
        if (fields.size != FIELD_COUNT) return@mapNotNull null
        val lat = fields[1].toDoubleOrNull() ?: return@mapNotNull null
        val lon = fields[2].toDoubleOrNull() ?: return@mapNotNull null
        Poi(
            uuid = "$UUID_PREFIX${fields[1]},${fields[2]}",
            label = fields[0], lat = lat, lon = lon,
            category = PoiCategory.SWIMMING,
        )
    }.toList()

    /**
     * Ajoute a [loaded], ce que les services ont rendu, les lieux embarques des cellules regardees.
     *
     * Les seules cellules de la vue, comme pour les services : le zoom minimum et le couloir des traces
     * valent donc aussi pour eux. Un lieu connu des deux garde la fiche embarquee, qui est nommee.
     */
    fun addTo(loaded: List<Poi>, spots: List<Poi>, viewedCells: Set<PoiCell>): List<Poi> =
        PoiSources.merge(spots.filter { PoiCells.of(it.lon, it.lat) in viewedCells }, loaded)
}
