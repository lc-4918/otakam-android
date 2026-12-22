package com.otakam.app.data.seed

import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.CompositeSortOrder
import com.otakam.app.map.CommunityBasemap

/**
 * Fonds composites par défaut : un fond opaque en arrière-plan, un fond transparent en premier plan.
 * Semés à vide comme les fournisseurs (cf. OtakamRepository.ensureSeed), puis librement éditables.
 *
 * id laissé à 0 : la clé est auto-générée, c'est Room qui l'attribue à l'insertion.
 */
object Composites {
    const val DEFAULT_NAME = "Otakam + Af3v"

    /** Le nom en base, francais dans toutes les langues : il se traduit a l'affichage (cf. basemapDisplayName). */
    const val COMMUNITY_NAME = "Otakam + ${CommunityBasemap.NAME}"

    fun defaults(): List<CompositeEntity> = listOf(
        // Les voies cyclables de l'AF3V par-dessus le fond Otakam. Opacité 1 et non le défaut 0.5 :
        // ce tracé est déjà fin et l'atténuer le rendrait illisible sur le fond.
        // Ses deux couches se composent bien que l'AF3V soit décoché dans la liste des fournisseurs
        // (cf. le KDoc de Providers).
        CompositeEntity(
            name = DEFAULT_NAME,
            backgroundProviderId = OtakamBasemap.PROVIDER_ID,
            foregroundProviderId = "af3v",
            foregroundOpacity = 1f,
            sortOrder = CompositeSortOrder,
        ),
        // Les traces publiees sur le fond Otakam : seule, la carte Communaute n'a pas de fond et ne sert a rien.
        // Decochee, comme elle : prete dans l'onglet Hybride, sans s'inviter dans la liste (Luc, 2026-12-22).
        CompositeEntity(
            name = COMMUNITY_NAME,
            backgroundProviderId = OtakamBasemap.PROVIDER_ID,
            foregroundProviderId = CommunityBasemap.PROVIDER_ID,
            foregroundOpacity = 1f,
            enabled = false,
            sortOrder = CompositeSortOrder + 1,
        ),
    )
}
