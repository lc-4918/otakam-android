package com.otakam.app.basemap

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Joint le jeton du fond Otakam aux lectures d'archives de tuiles de la carte (`/fond/tiles/`), et rien
 * d'autre : un autre serveur ne recoit jamais le jeton. Un refus (401) est signale pour que le jeton soit
 * remplace.
 */
class TileTokenInterceptor(
    private val tilesPrefix: String,
    private val token: () -> String?,
    private val onRefused: (usedToken: String) -> Unit,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.url.toString().startsWith(tilesPrefix)) return chain.proceed(request)
        val current = token() ?: return chain.proceed(request)
        val response = chain.proceed(request.newBuilder().header("Authorization", "Bearer $current").build())
        if (response.code == 401) onRefused(current)
        return response
    }
}
