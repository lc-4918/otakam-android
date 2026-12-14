package com.otakam.app.map

import org.json.JSONArray
import org.json.JSONObject

/**
 * Le relief ombre d'un style ecrit pour le navigateur (celui du fond Otakam), rendu aussi fort sur Android.
 *
 * Les deux moteurs ne calculent pas la pente pareil. MapLibre GL JS la calcule au zoom de la carte et tient compte
 * de la taille des tuiles de relief. MapLibre Native la calcule au zoom de la tuile de relief lue (10 au plus pour
 * le fond Otakam) et suppose des tuiles de 512 pixels. A meme `hillshade-exaggeration`, le telephone ombrait
 * beaucoup moins que le site.
 *
 * Le renfort est MESURE, pas calcule : le 14 decembre 2026, au-dessus de Durfort (Tarn), sur le telephone de Luc
 * contre le site, en comparant le contraste a grande echelle (image floutee) pour plusieurs exagerations. Egal
 * jusqu'au zoom 9, x2,3 au zoom 11, x2,5 aux zooms 13 et 15. Le calcul theorique des deux shaders, lui,
 * donnait de mauvaises valeurs.
 */
object BrowserHillshade {
    const val EXAGGERATION = "hillshade-exaggeration"
    private const val FULL_BOOST = 2.4
    private const val BOOST_FROM_ZOOM = 9.0
    private const val FULL_BOOST_ZOOM = 11.0
    private const val MAX_ZOOM = 22

    fun boost(zoom: Double): Double = when {
        zoom <= BOOST_FROM_ZOOM -> 1.0
        zoom >= FULL_BOOST_ZOOM -> FULL_BOOST
        else -> 1.0 + (FULL_BOOST - 1.0) * (zoom - BOOST_FROM_ZOOM) / (FULL_BOOST_ZOOM - BOOST_FROM_ZOOM)
    }

    /**
     * L'exageration renforcee, en rampe lineaire par zoom entier, bornee a 1 (la borne du style).
     * Null si la valeur d'origine n'est ni un nombre ni une rampe par zoom : on la laisse alors telle quelle.
     */
    fun boosted(original: Any?): JSONArray? {
        val valueAt = evaluator(original) ?: return null
        val ramp = JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom"))
        for (zoom in 0..MAX_ZOOM) {
            ramp.put(zoom).put((valueAt(zoom.toDouble()) * boost(zoom.toDouble())).coerceIn(0.0, 1.0))
        }
        return ramp
    }

    /** Un nombre, une rampe `interpolate linear zoom`, ou l'ancienne ecriture `{stops}`. */
    private fun evaluator(value: Any?): ((Double) -> Double)? = when {
        value is Number -> { _ -> value.toDouble() }
        value is JSONArray && value.length() >= 5 && value.optString(0) == "interpolate" &&
            value.optJSONArray(1)?.optString(0) == "linear" && value.optJSONArray(2)?.optString(0) == "zoom" ->
            stopsEvaluator((3 until value.length() step 2).map { value.getDouble(it) to value.getDouble(it + 1) })
        value is JSONObject && value.optJSONArray("stops") != null && !value.has("property") -> {
            val stops = value.getJSONArray("stops")
            stopsEvaluator((0 until stops.length()).map { stops.getJSONArray(it).getDouble(0) to stops.getJSONArray(it).getDouble(1) })
        }
        else -> null
    }

    private fun stopsEvaluator(stops: List<Pair<Double, Double>>): ((Double) -> Double)? {
        if (stops.isEmpty()) return null
        return { zoom ->
            when {
                zoom <= stops.first().first -> stops.first().second
                zoom >= stops.last().first -> stops.last().second
                else -> {
                    val upper = stops.indexOfFirst { it.first >= zoom }
                    val (z0, v0) = stops[upper - 1]
                    val (z1, v1) = stops[upper]
                    v0 + (v1 - v0) * (zoom - z0) / (z1 - z0)
                }
            }
        }
    }
}
