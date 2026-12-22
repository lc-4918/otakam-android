package com.otakam.app.ui.edit

import com.otakam.app.domain.geo.TrackEdit
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.domain.model.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * L'etat de la retouche : la trace d'abord, l'action ensuite (Luc, 2026-12-15).
 */
class TrackEditStateTest {

    private val line = listOf(TrackPoint(6.0, 45.0), TrackPoint(6.0, 45.01))
    private val hit = TrackEdit.locate(listOf(line), 6.0, 45.004)!!
    private val selection = EditSelection(1L, "Boucle", hit)

    private fun opened() = TrackEditState().apply { toggleBar() }

    @Test fun `en mode retouche, les taps reviennent a la retouche meme sans outil`() {
        val edit = opened()
        assertTrue(edit.awaitingTap)
        edit.close()
        assertFalse(edit.awaitingTap)
    }

    @Test fun `couper pose les ciseaux au point touche de la trace choisie`() {
        val edit = opened()
        edit.startCut()
        assertNull("sans trace choisie, rien a couper", edit.cut)
        edit.select(selection)
        edit.startCut()
        assertEquals(EditTool.CUT, edit.tool)
        assertEquals(hit, edit.cut?.hit)
    }

    /** Un second appui sur Couper retire les ciseaux : on sort d'un outil comme on y est entre. */
    @Test fun `un second appui sur couper retire les ciseaux et garde la trace`() {
        val edit = opened()
        edit.select(selection)
        edit.startCut()
        edit.startCut()
        assertEquals(EditTool.NONE, edit.tool)
        assertNull(edit.cut)
        assertEquals(selection, edit.selection)
    }

    @Test fun `les ciseaux se deplacent sans changer de trace`() {
        val edit = opened()
        edit.select(selection)
        edit.startCut()
        val other = TrackEdit.locate(listOf(line), 6.0, 45.008)!!
        edit.moveCut(other)
        assertEquals(other, edit.cut?.hit)
        assertEquals(1L, edit.cut?.layerId)
    }

    @Test fun `choisir une autre trace abandonne ce qui etait en cours`() {
        val edit = opened()
        edit.select(selection)
        edit.startCut()
        edit.select(EditSelection(2L, "Retour", hit))
        assertNull(edit.cut)
        assertEquals(EditTool.NONE, edit.tool)
        assertEquals(2L, edit.selection?.layerId)
    }

    @Test fun `un tap dans le vide rend la trace choisie`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        edit.clearSelection()
        assertNull(edit.selection)
        assertNull(edit.first)
        assertTrue("le mode reste ouvert", edit.open)
    }

    @Test fun `joindre fait de la trace choisie le premier morceau`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        assertEquals(SegmentRef(1L, "Boucle", 0), edit.first)
        assertNull(edit.second)
    }

    @Test fun `la proposition remplit le second morceau tant qu'on n'en a pas touche un`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        edit.suggestSecond(SegmentRef(2L, "Retour", 0))
        assertEquals(2L, edit.second?.layerId)
        assertTrue(edit.secondSuggested)
    }

    /** Calculee en arriere-plan, la proposition peut arriver APRES un tap : elle ne l'ecrase pas. */
    @Test fun `une proposition tardive n'ecrase pas un morceau touche`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        assertTrue(edit.pickSecond(SegmentRef(3L, "Autre", 0)))
        edit.suggestSecond(SegmentRef(2L, "Retour", 0))
        assertEquals(3L, edit.second?.layerId)
        assertFalse(edit.secondSuggested)
    }

    @Test fun `le premier morceau ne peut pas etre son propre second`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        assertFalse(edit.pickSecond(SegmentRef(1L, "Boucle", 0)))
        assertNull(edit.second)
    }

    @Test fun `changer de second morceau oublie le chemin calcule pour l'ancien`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        edit.pickSecond(SegmentRef(2L, "Retour", 0))
        edit.routed = RoutedPreview.Failed
        edit.pickSecond(SegmentRef(3L, "Autre", 0))
        assertNull(edit.routed)
    }

    /** La discipline du chemin de liaison est celle de la trace, tant qu'on n'en a pas choisi une autre. */
    @Test fun `choisir une discipline relie par un chemin et oublie l'ancien`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        assertEquals(RoutingProfile.MOUNTAIN_BIKE, edit.joinProfile(RoutingProfile.MOUNTAIN_BIKE))
        edit.routed = RoutedPreview.Failed
        edit.chooseJoinProfile(RoutingProfile.FOOT)
        assertEquals(RoutingProfile.FOOT, edit.joinProfile(RoutingProfile.MOUNTAIN_BIKE))
        assertEquals(JoinBridge.ROUTED, edit.joinBridge)
        assertNull(edit.routed)
    }

    @Test fun `choisir de nouveau la meme discipline garde le chemin calcule`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        edit.chooseJoinProfile(RoutingProfile.FOOT)
        edit.routed = RoutedPreview.Failed
        edit.chooseJoinProfile(RoutingProfile.FOOT)
        assertEquals(RoutedPreview.Failed, edit.routed)
    }

    @Test fun `une nouvelle jonction repart de la discipline de la trace`() {
        val edit = opened()
        edit.select(selection)
        edit.startJoin()
        edit.chooseJoinProfile(RoutingProfile.FOOT)
        edit.clearTool()
        edit.startJoin()
        assertEquals(RoutingProfile.GRAVEL, edit.joinProfile(RoutingProfile.GRAVEL))
        assertEquals(JoinBridge.STRAIGHT, edit.joinBridge)
    }

    /** Apres une inversion, les rangs des sommets changent : la selection se reprojette au meme endroit. */
    @Test fun `la selection et les ciseaux se reprojettent sur la geometrie relue`() {
        val edit = opened()
        edit.select(selection)
        edit.startCut()
        val reversed = TrackEdit.reverse(listOf(line))
        edit.refreshHits(1L, reversed)
        assertEquals(45.004, edit.selection!!.hit.point.lat, 1e-9)
        assertEquals(45.004, edit.cut!!.hit.point.lat, 1e-9)
        assertEquals(0, edit.cut!!.hit.index)
    }

    @Test fun `deux bandeaux au meme texte se distinguent`() {
        val edit = opened()
        edit.notify("Fait.", undoable = true)
        val first = edit.notice!!.id
        edit.notify("Fait.", undoable = true)
        assertNotEquals(first, edit.notice!!.id)
        edit.dismissNotice(first)
        assertTrue("l'ancien delai n'efface pas le nouveau bandeau", edit.notice != null)
        edit.dismissNotice(edit.notice!!.id)
        assertNull(edit.notice)
    }

    @Test fun `fermer le mode efface tout`() {
        val edit = opened()
        edit.select(selection)
        edit.startCut()
        edit.notify("Fait.", undoable = true)
        edit.geometry = listOf(line); edit.geometryLayerId = 1L
        edit.close()
        assertNull(edit.selection)
        assertNull(edit.cut)
        assertNull(edit.notice)
        assertNull(edit.geometryFor(1L))
    }
}
