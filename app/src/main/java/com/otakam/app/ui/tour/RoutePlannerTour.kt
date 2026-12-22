package com.otakam.app.ui.tour

import com.otakam.app.R
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.ui.planner.PlannerStep
import com.otakam.app.ui.planner.RoutePlannerState
import com.otakam.app.ui.planner.StepTarget

val RoutePlannerTourSteps = listOf(
    TourStep(TourTarget.PLANNER_BUTTON, R.string.tour_planner_open_title, R.string.tour_planner_open_text,
        R.string.tour_planner_open_hint, intercepted = true),
    TourStep(TourTarget.PLANNER_DISCIPLINE, R.string.tour_planner_discipline_title, R.string.tour_planner_discipline_text,
        R.string.tour_planner_discipline_hint),
    TourStep(TourTarget.PLANNER_STEPS, R.string.tour_planner_places_title, R.string.tour_planner_places_text,
        R.string.tour_planner_places_hint, intercepted = true),
    TourStep(TourTarget.PLANNER_ADD_STEP, R.string.tour_planner_add_title, R.string.tour_planner_add_text,
        R.string.tour_planner_add_hint),
    TourStep(TourTarget.PLANNER_STEPS, R.string.tour_planner_order_title, R.string.tour_planner_order_text,
        R.string.tour_planner_order_hint),
    TourStep(TourTarget.PLANNER_SAVE, R.string.tour_planner_save_title, R.string.tour_planner_save_text,
        R.string.tour_planner_save_hint, showsGesture = false, intercepted = true),
)

/**
 * Le deroule de la visite "Calculer un itineraire".
 *
 * Il joue sur un planificateur A LUI, [planner], que l'ecran de carte affiche a la place du vrai : le trajet en
 * cours n'est ni lu ni touche, et il revient tel quel a la fin.
 */
class RoutePlannerTourScript(private val defaultProfile: RoutingProfile, val route: DemoRoute) : TourScript {

    val planner = RoutePlannerState().apply { keepFullyOpen = true }

    private var profileChoicesAtStart = 0

    override fun enter(index: Int) {
        when (index) {
            OPEN -> planner.close()
            DISCIPLINE, PLACES -> { open(); show(listOf(null, null)) }
            ADD_STEP -> { open(); show(BothEnds) }
            ORDER -> { open(); show(WrongOrder) }
            // L'ordre que l'utilisateur a donne reste le sien, tant que les quatre lieux y sont.
            SAVE -> { open(); if (planner.targets.size != RightOrder.size) show(RightOrder) }
        }
        profileChoicesAtStart = planner.profileChoices
    }

    override fun hasGesture(index: Int): Boolean = index != SAVE

    override fun advancesAlone(index: Int): Boolean = true

    override fun perform(index: Int, verticalFraction: Float?) {
        when (index) {
            OPEN -> open()
            DISCIPLINE -> planner.chooseProfile(planner.profile)
            PLACES -> {
                if (verticalFraction == null || verticalFraction < 0.5f) fill(planner.steps.first(), DemoPlace.ANNECY)
                if (verticalFraction == null || verticalFraction >= 0.5f) fill(planner.steps.last(), DemoPlace.FAVERGES)
            }
            ADD_STEP -> if (planner.steps.size == 2) planner.addStep()
            ORDER -> if (!progressed(ORDER)) planner.moveStepTo(1, 2)
        }
    }

    override fun progressed(index: Int): Boolean = when (index) {
        OPEN -> planner.expanded
        DISCIPLINE -> planner.profileChoices != profileChoicesAtStart
        PLACES -> planner.targets.size == 2
        ADD_STEP -> planner.steps.size > 2
        ORDER -> planner.targets.size == WrongOrder.size && planner.targets != WrongOrder.map { StepTarget.Place(it.place) }
        // Rien a constater : l'etape se quitte par son bouton, ou par le toucher que la visite prend.
        else -> false
    }

    /** L'etape vierge qu'on vient d'ajouter recoit son lieu. */
    override fun complete(index: Int) {
        if (index != ADD_STEP) return
        planner.steps.firstOrNull { it.target == null }?.let { fill(it, DemoPlace.DOUSSARD) }
    }

    override fun resultMs(index: Int): Long = when (index) {
        OPEN, SAVE -> 0L
        DISCIPLINE -> 400L
        else -> 1_200L
    }

    private fun open() {
        if (planner.expanded) return
        planner.openPlanner()
        planner.chooseProfile(defaultProfile)
    }

    private fun fill(step: PlannerStep, place: DemoPlace) {
        if (step.target == null) planner.choose(step, StepTarget.Place(place.place))
    }

    private fun show(places: List<DemoPlace?>) {
        val wanted = places.map { demo -> demo?.let { StepTarget.Place(it.place) } }
        // Deja la : rien ne clignote, et le parcours ne se recalcule pas.
        if (planner.steps.map { it.target } != wanted) planner.replaceSteps(wanted)
    }

    companion object {
        const val OPEN = 0
        const val DISCIPLINE = 1
        const val PLACES = 2
        const val ADD_STEP = 3
        const val ORDER = 4
        const val SAVE = 5

        private val BothEnds = listOf(DemoPlace.ANNECY, DemoPlace.FAVERGES)
        /** Les deux etapes du milieu sont inversees : le parcours revient sur ses pas, et cela se voit. */
        val WrongOrder = listOf(DemoPlace.ANNECY, DemoPlace.DOUSSARD, DemoPlace.TALLOIRES, DemoPlace.FAVERGES)
        val RightOrder = listOf(DemoPlace.ANNECY, DemoPlace.TALLOIRES, DemoPlace.DOUSSARD, DemoPlace.FAVERGES)
    }
}
