package com.otakam.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.otakam.app.R
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.seed.Composites
import com.otakam.app.map.CommunityBasemap
import com.otakam.app.map.compositeIdFromBasemapId

/**
 * Le nom d'une carte tel qu'il s'affiche. La carte des traces publiees est enregistree sous son ancien nom,
 * "Communaute", et s'appelle "Otakam traces" a l'ecran (Luc, 2026-12-22), traduit dans chaque langue. La carte hybride
 * livree avec elle suit : tout se fait ici, sans toucher a la base. Un nom choisi par l'utilisateur est garde tel quel.
 */
@Composable
internal fun basemapDisplayName(basemapId: String, storedName: String): String = when {
    basemapId == CommunityBasemap.PROVIDER_ID && storedName == CommunityBasemap.NAME ->
        stringResource(R.string.community_map_name)
    compositeIdFromBasemapId(basemapId) != null -> compositeDisplayName(storedName)
    else -> storedName
}

/** Le nom d'une carte hybride : celle livree avec les traces publiees suit leur nom. */
@Composable
internal fun compositeDisplayName(storedName: String): String =
    if (storedName == Composites.COMMUNITY_NAME)
        storedName.replace(CommunityBasemap.NAME, stringResource(R.string.community_map_name))
    else storedName

@Composable
internal fun basemapDisplayName(provider: ProviderEntity): String = basemapDisplayName(provider.id, provider.name)
