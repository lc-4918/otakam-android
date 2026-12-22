package com.otakam.app.domain.geo

import com.otakam.app.domain.geo.PositionJump.Verdict
import com.otakam.app.domain.geo.PositionJump.Verdict.DISCARDED
import com.otakam.app.domain.geo.PositionJump.Verdict.KEPT
import com.otakam.app.domain.geo.PositionJump.Verdict.RELOCATED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le tri des sauts de position impossibles : ce qu'on ecarte, et ce qu'il ne faut surtout pas ecarter. */
class PositionJumpTest {

    private var state = PositionJump.State()

    /** Une position a [northM] metres au nord, a la seconde [atSeconds]. */
    private fun examine(northM: Double, atSeconds: Double, accuracyM: Float = 5f, sensorSpeedMps: Float? = null): Verdict {
        val examined = PositionJump.examine(
            state, 45.0 + northM / 111_195.0, 6.0, accuracyM, sensorSpeedMps, (atSeconds * 1000).toLong(),
        )
        state = examined.state
        return examined.verdict
    }

    @Test fun `un saut de plusieurs kilometres est ecarte, et le retour est garde`() {
        assertEquals(KEPT, examine(0.0, 0.0))
        assertEquals(DISCARDED, examine(5_000.0, 2.0))
        assertEquals(KEPT, examine(6.0, 4.0))
    }

    @Test fun `une descente a velo a 100 km h est gardee`() {
        val metersPerFix = 100 / 3.6 * 2
        val verdicts = (0..30).map { examine(it * metersPerFix, it * 2.0) }
        assertTrue(verdicts.all { it == KEPT })
    }

    @Test fun `une reprise apres une perte du signal est gardee`() {
        examine(0.0, 0.0)
        assertEquals(KEPT, examine(3_000.0, 300.0))
    }

    @Test fun `en train, la vitesse du capteur releve le plafond`() {
        val metersPerSecond = 300 / 3.6
        val verdicts = (0..10).map { examine(it * 2 * metersPerSecond, it * 2.0, sensorSpeedMps = metersPerSecond.toFloat()) }
        assertTrue(verdicts.all { it == KEPT })
    }

    /** La premiere position etait fausse : toutes les suivantes en sont loin, et s'accordent entre elles. */
    @Test fun `un nouvel endroit confirme est reconnu`() {
        examine(0.0, 0.0)
        val verdicts = (1..6).map { examine(5_000.0 + it * 3, it * 2.0) }
        assertEquals(List(5) { DISCARDED } + RELOCATED, verdicts)
        assertEquals(KEPT, examine(5_025.0, 14.0))
    }

    @Test fun `des sauts qui ne s'accordent pas ne se confirment jamais`() {
        examine(0.0, 0.0)
        val verdicts = (1..10).map { examine(if (it % 2 == 0) 9_000.0 else -9_000.0, it * 2.0) }
        assertTrue(verdicts.all { it == DISCARDED })
    }

    @Test fun `une position floue ne devient pas la reference`() {
        examine(0.0, 0.0)
        assertEquals(DISCARDED, examine(40.0, 2.0, accuracyM = 80f))
        assertEquals(0L, state.trusted?.timeMs)
    }
}
