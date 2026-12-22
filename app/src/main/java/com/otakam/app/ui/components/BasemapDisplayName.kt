package com.otakam.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.otakam.app.R
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.map.CommunityBasemap

/**
 * Le nom d'une carte tel qu'il s'affiche. La carte Communaute est enregistree sous son nom francais dans toutes les
 * langues : elle se traduit ici, sans toucher a la base. Un nom choisi par l'utilisateur est garde tel quel.
 */
@Composable
internal fun basemapDisplayName(providerId: String, storedName: String): String =
    if (providerId == CommunityBasemap.PROVIDER_ID && storedName == CommunityBasemap.NAME)
        stringResource(R.string.community_map_name)
    else storedName

@Composable
internal fun basemapDisplayName(provider: ProviderEntity): String = basemapDisplayName(provider.id, provider.name)
