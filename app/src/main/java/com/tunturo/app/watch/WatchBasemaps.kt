package com.tunturo.app.watch

import com.tunturo.app.data.db.ProviderEntity
import com.tunturo.app.watch.vector.WatchOsmSource
import com.tunturo.app.watch.vector.WatchVectorSource

/**
 * Les fonds que propose la fenetre d'envoi a la montre, et celui qu'elle retient a l'ouverture.
 *
 * Le Plan IGN n'y figure qu'une fois, sous sa forme vectorielle ([WatchVectorSource]) : elle est dessinee pour les
 * couleurs de la montre, la ou les images du fond de la carte ([PLAN_IGN_ID]) donneraient un second "Plan IGN",
 * moins lisible.
 */
object WatchBasemaps {
    /** Le Plan IGN de la carte du telephone (cf. Providers). */
    const val PLAN_IGN_ID = "plan_ign"
    private const val SCAN25_ID = "ign_fr"

    /** Les fonds actives qui peuvent s'envoyer, puis les deux fonds dessines pour la montre. */
    fun sendable(providers: List<ProviderEntity>, planIgnName: String, osmName: String): List<ProviderEntity> =
        providers.filter { it.enabled && it.id != PLAN_IGN_ID && WatchTileSource.supports(it) } +
            WatchVectorSource.provider(planIgnName) + WatchOsmSource.provider(osmName)

    /** Le fond retenu a l'ouverture : celui de la carte, ou le Plan IGN quand la carte montre un fond de l'IGN. */
    fun initialId(displayedBasemapId: String): String =
        if (displayedBasemapId == PLAN_IGN_ID || displayedBasemapId == SCAN25_ID) WatchVectorSource.PROVIDER_ID
        else displayedBasemapId
}
