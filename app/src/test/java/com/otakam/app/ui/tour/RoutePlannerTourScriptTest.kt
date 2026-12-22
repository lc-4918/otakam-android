package com.otakam.app.ui.tour

import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.ui.planner.StepTarget
import com.otakam.app.ui.tour.RoutePlannerTourScript.Companion.ADD_STEP
import com.otakam.app.ui.tour.RoutePlannerTourScript.Companion.DISCIPLINE
import com.otakam.app.ui.tour.RoutePlannerTourScript.Companion.OPEN
import com.otakam.app.ui.tour.RoutePlannerTourScript.Companion.ORDER
import com.otakam.app.ui.tour.RoutePlannerTourScript.Companion.PLACES
import com.otakam.app.ui.tour.RoutePlannerTourScript.Companion.SAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutePlannerTourScriptTest {
    private val script = RoutePlannerTourScript(RoutingProfile.entries.first(), DemoRoute(emptyList()))
    private val planner get() = script.planner

    private fun places() = planner.steps.map { step -> step.target?.let { DemoPlace.of(it) } }

    @Test fun `Suivant fait le geste de chaque etape, et une etape n'est jamais faite d'avance`() {
        for (index in OPEN..ORDER) {
            script.enter(index)
            assertFalse("etape $index deja faite", script.progressed(index))
            script.perform(index)
            assertTrue("etape $index pas faite", script.progressed(index))
            script.complete(index)
        }
        script.enter(SAVE)
        assertEquals(RoutePlannerTourScript.RightOrder, places())
    }

    @Test fun `Retour rend chaque etape a refaire`() {
        for (index in ORDER downTo OPEN) {
            script.enter(index)
            assertFalse("etape $index deja faite", script.progressed(index))
        }
        assertFalse(planner.open)
    }

    @Test fun `les deux champs se touchent l'un apres l'autre`() {
        script.enter(PLACES)
        script.perform(PLACES, verticalFraction = 0.9f)
        assertEquals(listOf(null, DemoPlace.FAVERGES), places())
        assertFalse(script.progressed(PLACES))
        script.perform(PLACES, verticalFraction = 0.1f)
        assertEquals(listOf(DemoPlace.ANNECY, DemoPlace.FAVERGES), places())
        assertTrue(script.progressed(PLACES))
    }

    @Test fun `l'etape ajoutee recoit un lieu, avant l'arrivee`() {
        script.enter(ADD_STEP)
        script.perform(ADD_STEP)
        assertEquals(listOf(DemoPlace.ANNECY, null, DemoPlace.FAVERGES), places())
        script.complete(ADD_STEP)
        assertEquals(listOf(DemoPlace.ANNECY, DemoPlace.DOUSSARD, DemoPlace.FAVERGES), places())
    }

    @Test fun `reprendre la meme discipline compte comme un choix`() {
        script.enter(DISCIPLINE)
        planner.chooseProfile(planner.profile)
        assertTrue(script.progressed(DISCIPLINE))
    }

    @Test fun `l'ordre donne par l'utilisateur est garde pour la derniere etape`() {
        script.enter(ORDER)
        planner.moveStepTo(2, 1)
        planner.moveStepTo(1, 0)
        val chosen = planner.targets
        assertTrue(script.progressed(ORDER))
        script.enter(SAVE)
        assertEquals(chosen, planner.targets)
        assertTrue(chosen.all { it is StepTarget.Place })
    }
}
