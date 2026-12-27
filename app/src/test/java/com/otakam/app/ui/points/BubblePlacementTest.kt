package com.otakam.app.ui.points

import com.otakam.app.domain.model.BubblePosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Placement de l'infobulle : geometrie pure, verifiable sans appareil. Valeurs proches du reel
 *  (1080x2280, densite 3) : bulle de 280dp de large = 840 px, epingle de 36dp = 108 px. */
class BubblePlacementTest {

    private val viewW = 1080
    private val viewH = 2280
    private val topInset = 90
    private val margin = 24
    private val gap = 24
    private val markerH = 108
    private val bubbleW = 840
    private val bubbleH = 600

    private fun place(pos: BubblePosition, mx: Int, my: Int, w: Int = bubbleW, h: Int = bubbleH) =
        computeBubblePlacement(pos, mx, my, w, h, viewW, viewH, topInset, margin, gap, markerH)

    // ---- AUTO : a cote de l'epingle, jamais dessus, la carte bouge le moins possible ----

    private fun auto(mx: Int, my: Int, w: Int = bubbleW, h: Int = bubbleH, previous: BubblePlacement? = null,
                     canPan: Boolean = true) =
        computeAutoPlacement(mx, my, w, h, viewW, viewH, topInset, margin, gap, markerH, previous, canPan)

    private fun coversPin(p: BubblePlacement, mx: Int, my: Int, w: Int = bubbleW, h: Int = bubbleH): Boolean {
        val pinLeft = mx + p.panX - markerH / 2
        val pinRight = mx + p.panX + markerH / 2
        val pinTop = my + p.panY - markerH
        val pinBottom = my + p.panY
        return p.x < pinRight && p.x + w > pinLeft && p.y < pinBottom && p.y + h > pinTop
    }

    @Test
    fun auto_pose_la_bulle_sous_le_marqueur_quand_ca_tient() {
        val p = place(BubblePosition.AUTO, 540, 500)
        assertEquals(500 + gap, p.y)
        assertEquals(540 - bubbleW / 2, p.x)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertEquals(BubbleSide.BELOW, p.side)
    }

    @Test
    fun auto_au_dessus_degage_la_hauteur_de_l_epingle() {
        val p = place(BubblePosition.AUTO, 540, 2000)
        assertEquals(BubbleSide.ABOVE, p.side)
        assertEquals(2000 - markerH - gap - bubbleH, p.y)
        assertEquals(0, p.panY)
        assertFalse(coversPin(p, 540, 2000))
    }

    @Test
    fun auto_passe_sur_le_cote_quand_ni_dessous_ni_dessus_ne_tiennent() {
        // Bulle haute de 1300 px : ni sous ni au-dessus d'un point au milieu de l'ecran. Etroite, elle
        // tient a droite.
        val p = auto(200, 1200, w = 300, h = 1300)
        assertEquals(BubbleSide.RIGHT, p.side)
        assertEquals(200 + markerH / 2 + gap, p.x)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertFalse(coversPin(p, 200, 1200, w = 300, h = 1300))
    }

    @Test
    fun auto_ne_couvre_jamais_l_epingle_sans_deplacement_de_carte() {
        // Toutes les positions d'un point a l'ecran, pour trois tailles de bulle : soit un cote tient et la
        // carte ne bouge pas, soit elle bouge, mais la bulle ne couvre jamais l'epingle.
        for ((w, h) in listOf(840 to 600, 600 to 300, 300 to 900)) {
            for (mx in 0..viewW step 60) for (my in 0..viewH step 60) {
                for (canPan in listOf(true, false)) {
                    val p = auto(mx, my, w = w, h = h, canPan = canPan)
                    assertFalse("($mx, $my) ${w}x$h canPan=$canPan", coversPin(p, mx, my, w, h))
                    if (!canPan) { assertEquals(0, p.panX); assertEquals(0, p.panY) }
                }
            }
        }
    }

    @Test
    fun auto_bouge_la_carte_du_minimum_quand_rien_ne_tient() {
        // Point colle sous la barre de statut, bulle trop large pour les cotes : dessous ne tient pas de 30 px.
        val my = topInset + margin - gap - 30
        val p = auto(540, my)
        assertEquals(BubbleSide.BELOW, p.side)
        assertEquals(0, p.panX)
        assertTrue(p.panY > 0)
        // Epingle comprise : elle doit tenir sous la barre de statut une fois la carte decalee.
        assertEquals(topInset + margin - (my - markerH), p.panY)
    }

    @Test
    fun auto_garde_son_cote_apres_un_petit_deplacement() {
        // Ouverte au-dessus pres du bas, la bulle y reste quand le point remonte un peu, alors que dessous
        // tiendrait de nouveau.
        val first = auto(540, 1700)
        assertEquals(BubbleSide.ABOVE, first.side)
        val after = auto(540, 1500, previous = first, canPan = false)
        assertEquals(BubbleSide.ABOVE, after.side)
        assertEquals(1500 - markerH - gap - bubbleH, after.y)
    }

    @Test
    fun auto_change_de_cote_seulement_si_le_precedent_ne_tient_plus() {
        val first = auto(540, 500)
        assertEquals(BubbleSide.BELOW, first.side)
        val after = auto(540, 1900, previous = first, canPan = false)
        assertEquals(BubbleSide.ABOVE, after.side)
        assertEquals(0, after.panY)
    }

    @Test
    fun auto_ne_bouge_plus_la_carte_apres_l_ouverture() {
        val my = topInset + margin - gap - 30
        val p = auto(540, my, canPan = false)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertFalse(coversPin(p, 540, my))
    }

    @Test
    fun auto_reste_a_sa_place_quand_le_point_sort_de_l_ecran() {
        val first = auto(540, 500)
        val after = auto(-400, 500, previous = first, canPan = false)
        assertEquals(first.x, after.x); assertEquals(first.y, after.y)
        assertEquals(0, after.panX); assertEquals(0, after.panY)
    }

    @Test
    fun auto_point_hors_ecran_sans_placement_precedent_borne_la_bulle_sans_bouger_la_carte() {
        val p = auto(5000, 5000)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertTrue(p.x >= margin && p.x + bubbleW <= viewW - margin)
        assertTrue(p.y >= topInset + margin && p.y + bubbleH <= viewH - margin)
    }

    // ---- Grille 3x3 : placement demande respecte quand il tient ----

    @Test
    fun haut_place_la_bulle_au_dessus_en_degageant_l_epingle() {
        val p = place(BubblePosition.TOP, 540, 1500)
        assertEquals(1500 - markerH - gap - bubbleH, p.y)
        assertEquals(540 - bubbleW / 2, p.x)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
    }

    @Test
    fun centre_recouvre_le_point() {
        val p = place(BubblePosition.CENTER, 540, 1140)
        assertEquals(540 - bubbleW / 2, p.x)
        assertEquals(1140 - bubbleH / 2, p.y)
    }

    @Test
    fun bas_droit_place_la_bulle_en_bas_a_droite_du_point() {
        val p = place(BubblePosition.BOTTOM_RIGHT, 100, 500, w = 300)
        assertEquals(100 + gap, p.x)
        assertEquals(500 + gap, p.y)
    }

    @Test
    fun milieu_gauche_place_la_bulle_a_gauche_centree_verticalement() {
        val p = place(BubblePosition.MIDDLE_LEFT, 900, 1140, w = 300)
        assertEquals(900 - gap - 300, p.x)
        assertEquals(1140 - bubbleH / 2, p.y)
    }

    // ---- Debordement : la bulle rentre, et le decalage rend le placement exact ----

    @Test
    fun debordement_ramene_la_bulle_dans_l_ecran_et_demande_un_decalage() {
        val p = place(BubblePosition.TOP, 540, 300)   // pas la place au-dessus
        assertTrue("la bulle doit rentrer", p.y >= topInset + margin)
        assertTrue("un decalage vers le bas est attendu", p.panY > 0)
    }

    // ---- Geocodage : le coin qui deplace le moins la carte ----

    private fun corner(mx: Int, my: Int, w: Int = bubbleW, h: Int = bubbleH) =
        computeGeocodePlacement(mx, my, w, h, viewW, viewH, topInset, margin, gap, markerH)

    /** Point en plein ecran : les quatre coins tiennent, la carte n'a aucune raison de bouger. Le premier
     *  de la liste tranche, et c'est le bas-droit : il n'a pas a degager l'epingle. */
    @Test
    fun geocodage_au_centre_ne_bouge_pas_la_carte_et_prend_le_bas_droit() {
        val p = corner(400, 900, w = 300, h = 300)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertEquals(400 + gap, p.x)
        assertEquals(900 + gap, p.y)
    }

    /** Point pres du bord droit : le bas-droit deborderait, le bas-gauche tient. La bulle change de cote
     *  plutot que de tirer la carte, ce qui est tout l'objet de ce placement. */
    @Test
    fun geocodage_pres_du_bord_droit_passe_a_gauche_sans_bouger_la_carte() {
        val p = corner(1000, 900, w = 300, h = 300)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertEquals(1000 - gap - 300, p.x)
    }

    /** Point tout en bas : plus de place en dessous, la rangee haute prend le relais, toujours sans
     *  decalage - et en degageant la hauteur de l'epingle. */
    @Test
    fun geocodage_tout_en_bas_passe_au_dessus_sans_bouger_la_carte() {
        val p = corner(400, 2200, w = 300, h = 300)
        assertEquals(0, p.panX); assertEquals(0, p.panY)
        assertEquals(2200 - markerH - gap - 300, p.y)
    }

    /** Appui long contre le bord haut : l'epingle, posee par sa pointe sur le point, monte de sa hauteur
     *  au-dessus de lui et s'y trouve coupee. La carte descend juste ce qu'il faut pour la degager. */
    @Test
    fun geocodage_contre_le_bord_haut_degage_l_epingle_entiere() {
        val p = corner(540, 10, w = 300, h = 300)
        assertTrue("la carte doit descendre", p.panY > 0)
        assertEquals("le sommet de l'epingle doit arriver sous la marge", topInset + margin, 10 + p.panY - markerH)
    }

    /** Meme regle sur le bord gauche : l'epingle est large, elle deborde alors que le point est encore
     *  dans l'ecran. */
    @Test
    fun geocodage_contre_le_bord_gauche_degage_l_epingle_entiere() {
        val p = corner(5, 1140, w = 300, h = 300)
        assertEquals("le bord gauche de l'epingle doit arriver a la marge", margin, 5 + p.panX - markerH / 2)
    }

    /** Lieu trouve hors de la vue courante : le ramener au bord le plus proche le poserait dans un coin.
     *  L'ensemble epingle + bulle est centre. */
    @Test
    fun geocodage_hors_de_la_carte_centre_l_ensemble() {
        val mx = -500; val w = 300
        val p = corner(mx, 1140, w = w, h = 300)
        val left = minOf(p.x, mx + p.panX - markerH / 2)
        val right = maxOf(p.x + w, mx + p.panX + markerH / 2)
        assertEquals("l'ensemble doit etre centre horizontalement", viewW / 2, (left + right) / 2)
    }

    /** Ensemble trop grand pour l'ecran : aucun decalage ne le ferait tenir, on le centre plutot que de
     *  le coller a un bord. */
    @Test
    fun geocodage_trop_grand_pour_l_ecran_est_centre() {
        val my = 1140; val h = 2400
        val p = corner(540, my, h = h)
        val top = minOf(p.y, my + p.panY - markerH)
        val bottom = maxOf(p.y + h, my + p.panY)
        assertEquals("l'ensemble doit etre centre verticalement", (topInset + margin + viewH - margin) / 2,
            (top + bottom) / 2)
    }

    /** Le placement rendu reste l'un des quatre coins, decalage applique : meme invariant que la grille. */
    @Test
    fun geocodage_apres_le_decalage_le_coin_tient_sans_nouveau_decalage() {
        for ((mx, my) in listOf(20 to 20, 1060 to 20, 20 to 2260, 1060 to 2260, 540 to 1140)) {
            val first = corner(mx, my)
            val after = corner(mx + first.panX, my + first.panY)
            assertEquals("depuis ($mx,$my) : plus aucun decalage attendu", 0, after.panX)
            assertEquals("depuis ($mx,$my) : plus aucun decalage attendu", 0, after.panY)
        }
    }

    /** Invariant central : apres le decalage de carte, le marqueur a bouge de (panX, panY) et le placement
     *  demande tient alors exactement - sans que la bulle ait bouge a l'ecran, et sans nouveau decalage. */
    @Test
    fun apres_le_decalage_le_placement_demande_est_atteint_sans_nouveau_decalage() {
        for (pos in BubblePosition.entries.filter { it != BubblePosition.AUTO }) {
            for ((mx, my) in listOf(20 to 20, 1060 to 20, 20 to 2260, 1060 to 2260, 540 to 1140)) {
                val first = place(pos, mx, my)
                val after = place(pos, mx + first.panX, my + first.panY)
                assertEquals("$pos depuis ($mx,$my) : la bulle ne doit pas bouger a l'ecran", first.x, after.x)
                assertEquals("$pos depuis ($mx,$my) : la bulle ne doit pas bouger a l'ecran", first.y, after.y)
                assertEquals("$pos depuis ($mx,$my) : plus aucun decalage attendu", 0, after.panX)
                assertEquals("$pos depuis ($mx,$my) : plus aucun decalage attendu", 0, after.panY)
            }
        }
    }

    // ---- Pastille : centree sur le point, elle depasse aussi sous lui ----

    private val discRadius = 54
    private val discGeometry = BubbleGeometry(topInset, margin, gap, markerH, discRadius)

    private fun coversDisc(p: BubblePlacement, mx: Int, my: Int, w: Int, h: Int): Boolean {
        val x = mx + p.panX
        val y = my + p.panY
        return p.x < x + discRadius && p.x + w > x - discRadius && p.y < y + discRadius && p.y + h > y - discRadius
    }

    @Test
    fun pastille_jamais_couverte_en_auto() {
        for ((w, h) in listOf(840 to 600, 600 to 300, 300 to 900)) {
            for (mx in 0..viewW step 60) for (my in 0..viewH step 20) for (canPan in listOf(true, false)) {
                val p = discGeometry.at(BubblePosition.AUTO, mx, my, w, h, viewW, viewH, null, canPan)
                assertFalse("($mx, $my) ${w}x$h canPan=$canPan", coversDisc(p, mx, my, w, h))
            }
        }
    }

    @Test
    fun pastille_jamais_couverte_aux_positions_fixes() {
        for (pos in BubblePosition.entries.filter { it != BubblePosition.AUTO && it != BubblePosition.CENTER }) {
            for ((mx, my) in listOf(20 to 20, 1060 to 20, 20 to 2260, 1060 to 2260, 540 to 1140)) {
                val p = discGeometry.at(pos, mx, my, bubbleW, bubbleH, viewW, viewH)
                assertFalse("$pos depuis ($mx, $my)", coversDisc(p, mx, my, bubbleW, bubbleH))
            }
        }
    }

    @Test
    fun pastille_jamais_couverte_au_coin_le_plus_proche() {
        for (mx in 0..viewW step 60) for (my in 0..viewH step 60) {
            val p = discGeometry.atNearestCorner(mx, my, bubbleW, bubbleH, viewW, viewH)
            assertFalse("($mx, $my)", coversDisc(p, mx, my, bubbleW, bubbleH))
        }
    }

    @Test
    fun pastille_la_bulle_se_pose_sous_elle_avec_le_meme_ecart_qu_une_epingle() {
        val p = discGeometry.at(BubblePosition.AUTO, 540, 500, bubbleW, bubbleH, viewW, viewH)
        assertEquals(BubbleSide.BELOW, p.side)
        assertEquals(500 + discRadius + gap, p.y)
        // Une epingle garde sa place : rien ne depasse sous le point.
        val pin = BubbleGeometry(topInset, margin, gap, markerH).at(BubblePosition.AUTO, 540, 500, bubbleW, bubbleH, viewW, viewH)
        assertEquals(500 + gap, pin.y)
    }
}
