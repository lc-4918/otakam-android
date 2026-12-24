package com.otakam.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Les vibrations breves de la carte.
 *
 * Le retour haptique d'une vue depend du reglage "retour tactile" du telephone et reste souvent
 * imperceptible : on commande donc le vibreur lui-meme (permission VIBRATE).
 */
object MapHaptics {
    /** Une trace, un waypoint ou un point d'interet selectionne : a peine une touche. */
    const val SELECTION_MS = 12L
    /** Sur 255. A 20 ms et pleine amplitude, Luc l'a jugee trop forte (2026-12-08). */
    const val SELECTION_AMPLITUDE = 80
    /** Une pastille d'etape saisie pour etre deplacee : plus franche, le geste change de nature. */
    const val GRAB_MS = 45L
    /** Une carte du gestionnaire saisie pour etre rangee : legere, mais assez nette pour dire "tu peux deplacer". */
    const val REORDER_MS = 25L
    /** Sur 255, entre la selection et la saisie d'une etape. */
    const val REORDER_AMPLITUDE = 130

    /** Vibre [durationMs], a l'[amplitude] donnee si le vibreur sait la regler. Faux si l'appareil n'a pas de vibreur. */
    fun buzz(context: Context?, durationMs: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE): Boolean {
        val vibrator = context?.let {
            if (Build.VERSION.SDK_INT >= 31)
                (it.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            else @Suppress("DEPRECATION") (it.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        }
        if (vibrator == null || !vibrator.hasVibrator()) return false
        // Avant Android 8, pas d'amplitude : la vibration est pleine, simplement plus breve qu'un appui.
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        else @Suppress("DEPRECATION") vibrator.vibrate(durationMs)
        return true
    }
}
