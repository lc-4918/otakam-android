package com.otakam.app.domain.geo

/**
 * Le tri des sauts de position impossibles : un GPS qui se trompe un instant place le porteur a des
 * kilometres, puis revient. Sans ce tri, le compteur ajoutait l'aller et le retour, et la trace enregistree
 * gardait une pointe.
 *
 * Une position est impossible quand il aurait fallu, depuis la derniere position sure, aller plus vite que
 * [MAX_SPEED_MPS]. Le temps ecoule compte : apres une perte du signal, la distance permise a grandi
 * d'autant, et la reprise n'est pas prise pour une erreur.
 *
 * Il arrive que ce soit la position SURE qui ait ete fausse. Des positions ecartees mais coherentes entre
 * elles pendant [CONFIRM_MS] sont donc reconnues ([Verdict.RELOCATED]) : on repart de la, sans compter le
 * saut comme un chemin parcouru.
 */
object PositionJump {

    /** 120 km/h : au-dessus d'une descente a velo tres rapide, bien au-dessous d'un saut du GPS. */
    const val MAX_SPEED_MPS = 120 / 3.6

    /**
     * En voiture ou en train, le capteur mesure lui-meme la vitesse, sans passer par les positions : elle
     * releve le plafond, avec cette marge pour une acceleration entre deux mesures.
     */
    const val SENSOR_SPEED_MARGIN = 1.5

    /** L'ecart que l'imprecision seule explique, quel que soit le temps ecoule. */
    const val TOLERANCE_M = TripStats.MAX_ACCURACY_M.toDouble()

    /** Duree pendant laquelle des positions ecartees doivent s'accorder pour etre reconnues. */
    const val CONFIRM_MS = 10_000L

    data class Position(val lat: Double, val lon: Double, val timeMs: Long)

    /** [trusted] est la derniere position sure, [doubtful] la derniere ecartee, [doubtfulSinceMs] le debut de sa serie. */
    data class State(val trusted: Position? = null, val doubtful: Position? = null, val doubtfulSinceMs: Long = 0L)

    enum class Verdict {
        /** Position plausible. */
        KEPT,

        /** Saut impossible, ou position trop floue pour en juger : a ignorer. */
        DISCARDED,

        /** Le porteur est bien la, mais rien ne relie cette position a la precedente. */
        RELOCATED,
    }

    data class Examined(val state: State, val verdict: Verdict)

    /** Une position de plus. [timeMs] est l'instant monotone de la mesure, [sensorSpeedMps] la vitesse du capteur. */
    fun examine(state: State, lat: Double, lon: Double, accuracyM: Float, sensorSpeedMps: Float?, timeMs: Long): Examined {
        if (accuracyM > TripStats.MAX_ACCURACY_M) return Examined(state, Verdict.DISCARDED)
        val position = Position(lat, lon, timeMs)
        val trusted = state.trusted
        if (trusted == null || isReachable(trusted, position, sensorSpeedMps)) {
            return Examined(State(trusted = position), Verdict.KEPT)
        }
        val doubtful = state.doubtful
        if (doubtful == null || !isReachable(doubtful, position, sensorSpeedMps)) {
            return Examined(State(trusted, position, timeMs), Verdict.DISCARDED)
        }
        if (timeMs - state.doubtfulSinceMs < CONFIRM_MS) {
            return Examined(state.copy(doubtful = position), Verdict.DISCARDED)
        }
        return Examined(State(trusted = position), Verdict.RELOCATED)
    }

    private fun isReachable(from: Position, to: Position, sensorSpeedMps: Float?): Boolean {
        val elapsedSeconds = (to.timeMs - from.timeMs).coerceAtLeast(0L) / 1000.0
        val maxSpeedMps = maxOf(MAX_SPEED_MPS, (sensorSpeedMps ?: 0f) * SENSOR_SPEED_MARGIN)
        return TrackMath.haversine(from.lon, from.lat, to.lon, to.lat) <= maxSpeedMps * elapsedSeconds + TOLERANCE_M
    }
}
