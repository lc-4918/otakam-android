package com.otakam.app.ui.measure

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.otakam.app.domain.model.Sample
import kotlin.math.abs

/**
 * Un bout de mesure pose sur une trace : ou il tombe, sur quelle trace, et a quel kilometrage.
 *
 * [trackIndex] designe le segment de la couche (une couche peut en contenir plusieurs, sans continuite
 * entre eux) : le second point doit tomber sur CE segment, sinon il n'y a pas de parcours a mesurer.
 */
data class MeasurePoint(
    val layerId: Long,
    val layerName: String,
    val trackIndex: Int,
    val lon: Double,
    val lat: Double,
    /** Kilometrage du point depuis le debut du segment (m) : la mesure est la difference de deux d'entre eux. */
    val alongM: Double,
)

/** La trace dont le profil etait ouvert quand la mesure a commence : les deux points s'y posent d'office. */
data class LockedTrack(val layerId: Long, val layerName: String)

/**
 * Le segment mesure, lu une fois le depart pose.
 *
 * [detailed] : tous les points, sans decimation - A et B s'y posent, la portion surlignee y est prise, au
 * plus pres de la trace dessinee (cf. OtakamRepository.loadDetailedSamples).
 * [profile] : les echantillons du profil, lisses comme lui - le denivele et la duree s'y calculent, pour
 * que la mesure d'une trace entiere donne les memes chiffres que son profil. Les deux listes partagent le
 * kilometrage, cumule sur les memes points.
 */
data class MeasureTrack(
    val layerId: Long,
    val trackIndex: Int,
    val color: String,
    val detailed: List<Sample>,
    val profile: List<Sample>,
    val hasZ: Boolean,
    val hasTime: Boolean,
) {
    fun matches(point: MeasurePoint?): Boolean =
        point != null && point.layerId == layerId && point.trackIndex == trackIndex
}

/** [PICKING] : la bande demande un point. [RESULT] : la feuille montre la mesure, la regle reste allumee. */
enum class MeasureMode { OFF, PICKING, RESULT }

/** Le point A ou le point B, pour les pastilles qu'on fait glisser. */
enum class MeasureEnd { A, B }

/**
 * Etat de la mesure sur trace (Luc, 2026-12-15, d'apres la maquette docs/test-mesure-trace.html).
 *
 * La regle ouvre la mesure ; la bande demande A puis B ; la feuille du bas montre ensuite le resultat.
 * La mesure reste ouverte apres le resultat : un tap sur une trace en commence une autre, et seuls la
 * regle, la croix de la feuille, ou le retour la referment. A et B se font glisser le long de la trace.
 */
@Stable
class TrackMeasureState {

    var mode by mutableStateOf(MeasureMode.OFF)
        private set
    var start by mutableStateOf<MeasurePoint?>(null)
        private set
    var end by mutableStateOf<MeasurePoint?>(null)
        private set
    var locked by mutableStateOf<LockedTrack?>(null)
        private set

    /** Le segment du depart, une fois lu (cf. MeasureMapEffect). Null tant qu'il ne l'est pas. */
    var track by mutableStateOf<MeasureTrack?>(null)

    /** L'endroit touche dont la trace est en cours de lecture, en (lon, lat) ; null sinon. */
    var reading by mutableStateOf<Pair<Double, Double>?>(null)
        private set

    /** La pastille qu'on fait glisser, ou null. */
    var dragging by mutableStateOf<MeasureEnd?>(null)
        private set

    /** Compteur des taps tombes loin de toute trace : chaque increment fait dire "aucune trace ici". */
    var noTrackTaps by mutableIntStateOf(0)
        private set

    /** Compteur des demandes de cadrage : l'arrivee du resultat, une pastille lachee. */
    var frameRequests by mutableIntStateOf(0)
        private set

    val active: Boolean get() = mode != MeasureMode.OFF
    val picking: Boolean get() = mode == MeasureMode.PICKING

    /** Le segment lu, s'il est bien celui du depart. */
    val currentTrack: MeasureTrack? get() = track?.takeIf { it.matches(start) }

    /** Longueur mesuree le long de la trace (m), une fois les deux points poses. */
    val meters: Double?
        get() {
            val a = start ?: return null
            val b = end ?: return null
            return abs(b.alongM - a.alongM)
        }

    /** Tap sur la regle : une mesure vierge, sur la trace dont le profil etait ouvert s'il y en avait une. */
    fun open(lockedTrack: LockedTrack?) {
        clearPoints()
        locked = lockedTrack
        mode = MeasureMode.PICKING
    }

    /** Regle, croix de la feuille, ou retour : ne laisse ni bande, ni pastille, ni resultat. */
    fun close() {
        clearPoints()
        locked = null
        // La trace lue peut peser des dizaines de milliers de points : rien ne la retient apres la mesure.
        track = null
        mode = MeasureMode.OFF
    }

    /** "Nouvelle mesure" : on repart de la bande, sur la meme trace imposee s'il y en a une. */
    fun restart() = open(locked)

    fun beginReading(lon: Double, lat: Double) { reading = lon to lat }
    fun endReading() { reading = null }

    fun noTrackHere() { noTrackTaps++ }

    /**
     * Le depart, pose par la bande - ou par un tap sur une trace pendant qu'un resultat est affiche : une
     * nouvelle mesure commence alors, sans repasser par la regle.
     */
    fun chooseStart(p: MeasurePoint) {
        if (!active) return
        start = p
        end = null
        mode = MeasureMode.PICKING
    }

    /** L'arrivee : la mesure est faite, la feuille la montre, et la carte la cadre au-dessus d'elle. */
    fun chooseEnd(p: MeasurePoint) {
        if (start == null || mode != MeasureMode.PICKING) return
        end = p
        mode = MeasureMode.RESULT
        frameRequests++
    }

    /** "Changer A" : le depart s'efface, la bande le redemande. */
    fun changeStart() {
        if (mode != MeasureMode.PICKING) return
        start = null
    }

    fun beginDrag(which: MeasureEnd) { if (mode == MeasureMode.RESULT) dragging = which }

    /** Une pastille glissee le long de la trace : elle reste sur le segment de la mesure. */
    fun move(which: MeasureEnd, p: MeasurePoint) {
        if (mode != MeasureMode.RESULT) return
        when (which) {
            MeasureEnd.A -> start = p
            MeasureEnd.B -> end = p
        }
    }

    /** Pastille lachee : si elle est sortie de la vue, la carte la ramene. */
    fun endDrag() {
        if (dragging == null) return
        dragging = null
        frameRequests++
    }

    /** A devient B et B devient A : la distance ne change pas, le denivele et la duree s'inversent. */
    fun swap() {
        if (mode != MeasureMode.RESULT) return
        val a = start
        start = end
        end = a
    }

    private fun clearPoints() {
        start = null
        end = null
        reading = null
        dragging = null
    }
}
