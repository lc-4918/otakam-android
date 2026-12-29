package com.otakam.app.ui.planner

import com.otakam.app.R
import com.otakam.app.domain.geo.TrackEdit
import com.otakam.app.domain.model.RouteStep
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.domain.model.WaySegment
import com.otakam.app.geocode.GeocodePlace
import com.otakam.app.routing.RouteOutcome
import com.otakam.app.routing.RouteResult
import com.otakam.app.ui.components.RenderLayer
import com.otakam.app.ui.routes.editedContentOf
import com.otakam.app.ui.routes.withoutEditedLine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Une trace de la bibliotheque dans le planificateur : ouvrir, modifier, enregistrer, quitter, reprendre. */
class EditedTrackTest {

    private val linePoints = List(41) { index ->
        TrackPoint(5.70 + index * 0.001, 45.0, 500.0 + index, timeMs = 1_000_000L + index * 60_000L)
    }
    private fun alongM(vertex: Int) = TrackEdit.lengthM(linePoints.take(vertex + 1))
    private fun stepAt(vertex: Int, vararg name: String) =
        RouteStep(name.toList(), linePoints[vertex].lon, 45.0, alongM = alongM(vertex))
    private val storedSteps = listOf(stepAt(0, "Depart"), stepAt(20, "Refuge"), stepAt(40, "Arrivee"))

    private fun opening(
        line: List<TrackPoint> = linePoints, steps: List<RouteStep> = storedSteps,
        profile: RoutingProfile = RoutingProfile.GRAVEL, movingSeconds: Double? = 2_400.0, layerId: Long = 7,
    ) = TrackOpening.prepare(layerId, "Vercors", profile, line, steps, emptyList(), movingSeconds, emptyList(), 5.0) {
        "km ${(it / 1000).toInt()}"
    }!!

    private fun opened(opening: TrackOpening = opening()) = RoutePlannerState().apply { openTrack(opening) }

    /** Le moteur : une droite avec un point au milieu, et les demandes recues. */
    private val requests = ArrayList<List<Pair<Double, Double>>>()
    private val engine: suspend (List<Pair<Double, Double>>) -> RouteOutcome = { places ->
        requests += places
        val (from, to) = places
        RouteOutcome.Done(RouteResult(1_000.0, 100.0, listOf(
            TrackPoint(from.second, from.first, 300.0),
            TrackPoint((from.second + to.second) / 2, (from.first + to.first) / 2, 310.0),
            TrackPoint(to.second, to.first, 300.0),
        ), segments = listOf(WaySegment(1_000.0, "highway=track"))))
    }

    private fun RoutePlannerState.compute(
        position: Pair<Double, Double>? = null, route: suspend (List<Pair<Double, Double>>) -> RouteOutcome = engine,
    ): Int? = runBlocking { computeEdit(this@compute, 5.0, { position }, route) }

    private fun RoutePlannerState.moveMiddle() = relocateStep(steps[1].id, 5.72, 45.02, "45.02, 5.72")

    // ---------- Ouvrir ----------

    @Test fun `opening a track fills the panel without computing anything`() {
        val state = opened()
        assertEquals(listOf("Depart", "Refuge", "Arrivee"), state.targets.map { (it as StepTarget.Place).place.label })
        assertEquals(RoutingProfile.GRAVEL, state.profile)
        assertEquals(2_400.0, state.done!!.seconds!!, 0.0)
        assertFalse(state.done!!.secondsEstimated)
        assertTrue(state.expanded)
        assertNull(state.compute())
        assertTrue(requests.isEmpty())
        assertFalse(state.canSaveEdit)
        assertFalse(state.editUnsaved)
        assertEquals(linePoints, state.edited!!.legs.assemble().points)
        assertEquals("Vercors", routeNameOf(state, "ici"))
    }

    @Test fun `a track without stored steps gets deduced ones, named later`() {
        val state = opened(opening(steps = emptyList()))
        assertTrue(state.steps.size > 3)
        val unnamed = state.unnamedSteps
        assertEquals(state.steps.size, unnamed.size)
        val renamed = state.steps[1]
        state.choose(renamed, StepTarget.Place(GeocodePlace("Chez moi", 5.701, 45.0)))
        state.nameUnnamedSteps(unnamed, unnamed.map { listOf("Rue ${it.stepId}") })
        assertEquals("Chez moi", (renamed.target as StepTarget.Place).place.label)
        assertEquals("Rue ${unnamed[2].stepId}", (state.steps[2].target as StepTarget.Place).place.label)
        assertTrue(state.unnamedSteps.isEmpty())
    }

    @Test fun `the duration is measured, estimated on foot, or unknown`() {
        val untimed = linePoints.map { it.copy(timeMs = null) }
        val onFoot = opened(opening(line = untimed, profile = RoutingProfile.FOOT, movingSeconds = null)).done!!
        assertTrue(onFoot.secondsEstimated && onFoot.seconds!! > 0)
        assertNull(opened(opening(line = untimed, movingSeconds = null)).done!!.seconds)
        val flat = untimed.map { it.copy(ele = null) }
        assertNull(opened(opening(line = flat, profile = RoutingProfile.FOOT, movingSeconds = null)).done!!.seconds)
    }

    // ---------- Modifier ----------

    @Test fun `moving a step computes its two legs only`() {
        val state = opened(opening(steps = listOf(stepAt(0, "A"), stepAt(10, "1"), stepAt(20, "2"), stepAt(40, "B"))))
        state.relocateStep(state.steps[1].id, 5.71, 45.02, "ailleurs")
        assertFalse("pas avant la fin du calcul", state.canSaveEdit)
        assertTrue(state.editUnsaved)
        assertNull(state.compute())
        assertEquals(2, requests.size)
        assertTrue(state.canSaveEdit)
        assertTrue(state.edited!!.losesTimes)
        assertNull("rien de plus au passage suivant", state.compute())
        assertEquals(2, requests.size)
        val content = editedContentOf(state)!!
        assertEquals(linePoints.last().copy(timeMs = null), content.line.last())
        assertFalse(content.fillElevation)
        assertFalse(content.profileChanged)
        assertEquals(4, content.steps.size)
        assertEquals(TrackEdit.lengthM(content.line), content.steps.last().alongM, 0.1)
    }

    @Test fun `adding a step on the track only changes its steps`() {
        val state = opened()
        assertTrue(state.addWaypoint(GeocodePlace("Fontaine", linePoints[10].lon, 45.0)))
        assertNull(state.compute())
        assertTrue(requests.isEmpty())
        assertTrue(state.canSaveEdit)
        assertFalse(state.edited!!.losesTimes)
        val content = editedContentOf(state)!!
        assertEquals("la meme trace, heures comprises", linePoints, content.line)
        assertEquals(listOf("Depart", "Fontaine", "Refuge", "Arrivee"), content.steps.map { it.lines.single() })
        assertEquals(alongM(10), content.steps[1].alongM, 0.5)
    }

    @Test fun `a new end keeps the whole track and adds one leg`() {
        val state = opened()
        state.setEnd(GeocodePlace("Plus loin", 5.75, 45.0))
        assertNull(state.compute())
        assertEquals(1, requests.size)
        assertEquals(4, state.steps.size)
    }

    @Test fun `changing the discipline computes everything`() {
        val state = opened()
        state.chooseProfile(RoutingProfile.FOOT)
        assertNull(state.compute())
        assertEquals(2, requests.size)
        val content = editedContentOf(state)!!
        assertTrue(content.profileChanged && content.fillElevation)
        assertEquals(200.0, state.done!!.seconds!!, 1e-6)
    }

    @Test fun `a failed computation brings back the steps and the discipline`() {
        val state = opened()
        val shown = state.done
        state.moveMiddle()
        state.nameMapPoint(state.steps[1], listOf("Autre part"))
        assertEquals(R.string.planner_no_network, state.compute { RouteOutcome.Unreachable })
        assertEquals("Refuge", (state.steps[1].target as StepTarget.Place).place.label)
        assertNull(state.steps[1].pickedOnMap)
        state.chooseProfile(RoutingProfile.FOOT)
        assertEquals(R.string.geocode_no_route, state.compute { RouteOutcome.NoRoute })
        assertEquals(RoutingProfile.GRAVEL, state.profile)
        state.removeStep(1)
        state.addStep()
        state.chooseCurrentPosition(state.steps[1])
        assertEquals(R.string.planner_no_position, state.compute(position = null))
        assertEquals(3, state.steps.size)
        assertEquals(shown, state.done)
        assertTrue(state.editSettled)
        assertFalse(state.editUnsaved || state.recomputing)
    }

    @Test fun `the current position becomes a fixed step`() {
        val state = opened()
        state.addStep()
        state.chooseCurrentPosition(state.steps[2])
        assertNull(state.compute(position = 45.02 to 5.73))
        assertTrue(state.canSaveEdit)
        assertEquals(5.73 to 45.02, state.editedSteps()[2].let { it.lon to it.lat })
        state.fixCurrentPosition(5.73 to 45.02, listOf("Col"), "coordonnees")
        assertTrue("trouver l'adresse ne change pas le parcours", state.canSaveEdit)
        assertEquals("Col", state.editedSteps()[2].lines.single())
    }

    @Test fun `fewer than two steps keep the track shown without saving it`() {
        val state = opened()
        state.removeStep(1)
        state.type(state.steps[0], "Vill")
        assertNull(state.compute())
        assertNotNull(state.done)
        assertFalse(state.canSaveEdit || state.recomputing)
        assertTrue(state.editedSteps().isEmpty())
    }

    @Test fun `ways found during a computation are not lost`() = runBlocking {
        val state = opened()
        state.moveMiddle()
        val gate = CompletableDeferred<Unit>()
        val computing = async { computeEdit(state, 5.0, { null }) { places -> gate.await(); engine(places) } }
        yield()
        state.attachOriginalWays(listOf(WaySegment(3_000.0, "highway=path")))
        gate.complete(Unit)
        assertNull(computing.await())
        assertEquals(OriginalWaysState.KNOWN, state.edited!!.waysState)
        assertEquals(setOf("highway=track"), state.done!!.segments.map { it.tags }.toSet())
        assertEquals(listOf("highway=path"), state.edited!!.originalWays.map { it.tags })
    }

    // ---------- Quitter ----------

    @Test fun `leaving asks only when something would be lost`() {
        val untouched = opened()
        untouched.leave()
        assertFalse(untouched.open || untouched.quitDialog)
        assertNull(untouched.edited)

        val changed = opened()
        changed.removeStep(1)
        changed.leave()
        assertTrue(changed.quitDialog && changed.open)
        changed.close()
        assertNull(changed.edited)
        assertFalse(changed.quitDialog)

        val ordinary = RoutePlannerState().apply { openPlanner(); setStart(GeocodePlace("A", 5.7, 45.0)) }
        ordinary.leave()
        assertTrue("un itineraire se range", ordinary.open && ordinary.collapsed)
    }

    // ---------- Reprendre ----------

    private fun restored(state: RoutePlannerState): RoutePlannerState {
        val text = Json.encodeToString(state.snapshot()!!)
        return RoutePlannerState().apply { restore(Json.decodeFromString<PlannerSnapshot>(text)) }
    }

    @Test fun `an edit in progress survives the death of the process`() {
        val state = opened()
        state.moveMiddle()
        state.compute()
        requests.clear()
        val back = restored(state)
        assertEquals(state.edited!!.legs.assemble().points, back.edited!!.legs.assemble().points)
        assertTrue(back.canSaveEdit && back.edited!!.losesTimes)
        assertNull(back.compute())
        assertTrue("rien ne se recalcule a la reprise", requests.isEmpty())
        // Et l'edition continue : une nouvelle ligne ne reprend pas un identifiant deja pris.
        back.addStep()
        assertEquals(back.steps.size, back.steps.map { it.id }.toSet().size)
        back.removeStep(1)
        assertNull(back.compute())
    }

    @Test fun `a change still being computed comes back as it was before it`() {
        val state = opened()
        state.moveMiddle()
        val back = restored(state)
        assertEquals(listOf("Depart", "Refuge", "Arrivee"), back.targets.map { (it as StepTarget.Place).place.label })
        assertTrue(back.editSettled)
        assertFalse(back.editUnsaved)
    }

    @Test fun `an unreadable edit does not come back as an ordinary route`() {
        val snapshot = opened().snapshot()!!
        val damaged = snapshot.copy(edit = snapshot.edit!!.copy(stepIds = emptyList()))
        val back = RoutePlannerState().apply { restore(damaged) }
        assertFalse(back.open)
    }

    // ---------- La carte ----------

    @Test fun `only the edited track loses its line on the map`() {
        val layers = listOf(RenderLayer("ly7", "a", 1, "#000000"), RenderLayer("ly8", "b", 1, "#000000"))
        assertEquals(listOf(true, false), withoutEditedLine(layers, 7).map { it.lineHidden })
        assertEquals(layers, withoutEditedLine(layers, null))
    }
}
