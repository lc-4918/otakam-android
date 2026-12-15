package com.otakam.app.domain.geo

import com.otakam.app.domain.model.Sample
import kotlin.math.abs
import kotlin.math.cos

/**
 * Mesure entre deux points du parcours d'une trace.
 *
 * Le doigt ne tombe jamais pile sur la ligne : chaque tap est rabattu sur son projete orthogonal, segment
 * par segment, et c'est le plus proche qui l'emporte. Le parametre de projection est borne a [0, 1], si
 * bien qu'un tap au-dela d'un bout de trace se pose sur ce bout - le depart ou l'arrivee - sans cas
 * particulier a ecrire.
 *
 * Le calcul se fait dans un plan local (les longitudes resserrees par le cosinus de la latitude) : sur les
 * quelques dizaines de metres que couvre un tap, l'ecart avec la sphere est sans consequence, et une
 * projection exacte y couterait une trigonometrie par segment de trace.
 *
 * La distance mesuree, elle, ne vient PAS de ce plan : elle se lit sur [Sample.x], le kilometrage cumule
 * depuis le debut de la trace (calcule en haversine sur la geometrie complete, avant toute decimation).
 * Mesurer, c'est donc soustraire deux kilometrages, et le resultat suit le parcours reel.
 *
 * Le denivele et la duree de la portion se lisent sur [slice] et [stats], de A vers B.
 */
object TrackMeasure {

    /** Un tap rabattu sur la trace : ou il tombe, a quel kilometrage, et a quelle distance du doigt. */
    data class Projection(
        val lon: Double,
        val lat: Double,
        /** Kilometrage du point retenu, depuis le debut de la trace (m). */
        val alongM: Double,
        /** Ecart entre le doigt et le point retenu (m) : departage les traces voisines. */
        val awayM: Double,
    )

    /** Projete (lon, lat) sur la ligne brisee [samples]. Null si la trace est vide. */
    fun project(samples: List<Sample>, lon: Double, lat: Double): Projection? {
        if (samples.isEmpty()) return null
        val kx = cos(Math.toRadians(lat))
        var best: Projection? = null
        for (i in 0 until samples.size - 1) {
            val a = samples[i]
            val b = samples[i + 1]
            val abx = (b.lon - a.lon) * kx
            val aby = b.lat - a.lat
            val apx = (lon - a.lon) * kx
            val apy = lat - a.lat
            val len2 = abx * abx + aby * aby
            val t = if (len2 <= 0.0) 0.0 else ((apx * abx + apy * aby) / len2).coerceIn(0.0, 1.0)
            val plon = a.lon + (b.lon - a.lon) * t
            val plat = a.lat + (b.lat - a.lat) * t
            val away = TrackMath.haversine(lon, lat, plon, plat)
            if (best == null || away < best.awayM) {
                best = Projection(plon, plat, a.x + (b.x - a.x) * t, away)
            }
        }
        // Trace d'un seul point : aucun segment a parcourir, ce point est la reponse.
        if (best == null) {
            val s = samples[0]
            best = Projection(s.lon, s.lat, s.x, TrackMath.haversine(lon, lat, s.lon, s.lat))
        }
        return best
    }

    /**
     * La portion mesuree, de A ([fromM]) vers B ([toM]) : les echantillons de la trace compris entre les
     * deux, et les deux bouts interpoles (cf. TrackMath.sampleAt), dans le sens de la mesure.
     *
     * Les kilometrages sont RE-BASES : x part de 0 en A et croit jusqu'a B, quel que soit le sens de la
     * trace, de meme que le temps quand la trace en porte. C'est ce qui permet de lui appliquer tels quels
     * les calculs de toute une trace (TrackMath.statsOf, TrackMath.toblerSeconds) : une mesure prise a
     * rebours monte la ou la trace descend, et son denivele comme sa duree doivent le dire.
     *
     * Les bornes se trouvent par dichotomie : la portion se recalcule a chaque image pendant qu'on fait
     * glisser A ou B, sur une trace qui peut porter des dizaines de milliers de points.
     */
    fun slice(samples: List<Sample>, fromM: Double, toM: Double): List<Sample> {
        if (samples.isEmpty()) return emptyList()
        val low = minOf(fromM, toM)
        val high = maxOf(fromM, toM)
        val first = TrackMath.sampleAt(samples, low) ?: return emptyList()
        val last = TrackMath.sampleAt(samples, high) ?: return emptyList()
        val forward = ArrayList<Sample>()
        forward += first
        var index = firstIndexAfter(samples, low)
        while (index < samples.size && samples[index].x < high) { forward += samples[index]; index++ }
        if (high > low) forward += last
        val ordered = if (fromM <= toM) forward else forward.asReversed()
        val origin = ordered.first()
        val originTime = origin.t
        return ordered.map { s ->
            val time = s.t
            s.copy(
                x = abs(s.x - origin.x),
                t = if (time != null && originTime != null) abs(time - originTime) else null,
            )
        }
    }

    /** Index du premier echantillon dont le kilometrage depasse strictement [x]. */
    private fun firstIndexAfter(samples: List<Sample>, x: Double): Int {
        var low = 0
        var high = samples.size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (samples[middle].x <= x) low = middle + 1 else high = middle
        }
        return low
    }

    /**
     * Ce que la mesure affiche, de A vers B.
     *
     * [ascentM] et [descentM] sont nuls pour une trace sans altitude : un denivele de zero y serait faux,
     * pas seulement inutile. [seconds] est le temps mesure quand la trace est horodatee ([estimated] faux),
     * sinon l'estimation de Tobler ([estimated] vrai), et rien pour une trace sans altitude, ou Tobler
     * verrait un immense plat (cf. TrackMath.toblerSeconds).
     */
    data class PortionStats(
        val meters: Double,
        val ascentM: Double?,
        val descentM: Double?,
        val seconds: Double?,
        val estimated: Boolean,
    )

    /** Les chiffres d'une portion re-basee par [slice]. */
    fun stats(portion: List<Sample>, hasZ: Boolean, hasTime: Boolean): PortionStats {
        val meters = portion.lastOrNull()?.x ?: 0.0
        val totals = if (hasZ) TrackMath.statsOf(portion) else null
        val measured = portion.lastOrNull()?.t?.takeIf { hasTime }
        val estimate = if (measured == null && hasZ) TrackMath.toblerSeconds(portion).takeIf { it > 0.0 } else null
        return PortionStats(
            meters = meters,
            ascentM = totals?.ascent,
            descentM = totals?.descent,
            seconds = measured ?: estimate,
            estimated = measured == null && estimate != null,
        )
    }
}