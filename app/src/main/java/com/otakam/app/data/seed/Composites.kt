package com.otakam.app.data.seed

import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.CompositeSortOrder

/**
 * Fonds composites par défaut : un fond opaque en arrière-plan, un fond transparent en premier plan.
 * Semés à vide comme les fournisseurs (cf. OtakamRepository.ensureSeed), puis librement éditables.
 *
 * id laissé à 0 : la clé est auto-générée, c'est Room qui l'attribue à l'insertion.
 */
object Composites {
    const val DEFAULT_NAME = "Otakam + Af3v"

    /** Le premier plan du composite livre, sur le fond Otakam : c'est la carte par defaut (Luc, 2026-12-22). */
    const val DEFAULT_FOREGROUND_ID = "af3v"

    fun defaults(): List<CompositeEntity> = listOf(
        // Les voies cyclables de l'AF3V par-dessus le fond Otakam. Opacité 1 et non le défaut 0.5 :
        // ce tracé est déjà fin et l'atténuer le rendrait illisible sur le fond.
        // Ses deux couches se composent bien que l'AF3V soit décoché dans la liste des fournisseurs
        // (cf. le KDoc de Providers).
        CompositeEntity(
            name = DEFAULT_NAME,
            backgroundProviderId = OtakamBasemap.PROVIDER_ID,
            foregroundProviderId = DEFAULT_FOREGROUND_ID,
            foregroundOpacity = 1f,
            sortOrder = CompositeSortOrder,
        ),
    )
}
