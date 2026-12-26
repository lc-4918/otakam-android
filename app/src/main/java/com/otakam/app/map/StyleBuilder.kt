package com.otakam.app.map

import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.publication.HiddenAuthor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Construit un style MapLibre (JSON) à partir d'un fond + overlays + relief.
 * Les couches de ce JSON sont posées une à une dans le style de la carte (cf. [BasemapLayers]). Les fonds raster
 *   (XYZ/WMS/WMTS/MBTILES/PMTILES) deviennent une source+couche raster. Les fonds VECTOR sont
 *   récupérés (leur urlTemplate pointe vers un style.json complet) et leurs sources/couches sont
 *   fusionnées dans le style composite, avec ids préfixés pour éviter les collisions ; sprite/glyphs
 *   du premier fond vectoriel rencontré sont adoptés pour tout le style (limite : un seul jeu par style).
 * Le relief (hillshade) suit désormais uniquement l'activation du fond DEM lui-même (géré comme un fond
 * de plan standard) : passer `dem = null` pour le désactiver, un DEM non-null l'active.
 * {KEY} -> apiKey ; {LANG} -> langue des noms ; {s} -> étendu selon subdomains ; MBTILES -> mbtiles:///chemin.
 */
object StyleBuilder {
    private const val TRANSPARENT = "rgba(0, 0, 0, 0)"

    data class Result(val styleJson: String)

    suspend fun build(
        base: ProviderEntity,
        overlays: List<ProviderEntity>,
        dem: ProviderEntity?,
        mbtilesDir: File,
        overlayOpacities: Map<String, Float> = emptyMap(),
        hiddenAuthors: List<HiddenAuthor> = emptyList(),
    ): Result {
        val sources = JSONObject()
        val layers = JSONArray()
        val styleRoot = JSONObject()

        layers.put(BasemapLayers.noTileBackground())
        addLayer(sources, layers, styleRoot, base, "base", mbtilesDir, 1f, isBase = true, hiddenAuthors)
        overlays.forEachIndexed { i, ov ->
            addLayer(sources, layers, styleRoot, ov, "ov_$i", mbtilesDir, overlayOpacities[ov.id] ?: 1f, isBase = false, hiddenAuthors)
        }

        if (dem != null) {
            sources.put("dem", demSource(dem))
            // Force de l'ombrage : reglee sur le fond DEM lui-meme (cf. ProviderEntity.opacityPct), et
            // bornee ici plutot que la-bas - une valeur hors [0, 1] ne serait pas refusee par MapLibre,
            // elle rendrait un relief noir ou plat sans rien dire.
            layers.put(
                JSONObject().put("id", "hillshade").put("type", "hillshade").put("source", "dem")
                    .put(
                        "paint",
                        // Les ombres seules. Par defaut MapLibre pose aussi du blanc sur les versants eclaires et du
                        // noir selon la pente : un voile gris qui effacait la carte des que ca monte (2026-12-26).
                        JSONObject().put("hillshade-exaggeration", dem.opacityPct.coerceIn(0, 100) / 100.0)
                            .put("hillshade-highlight-color", TRANSPARENT)
                            .put("hillshade-accent-color", TRANSPARENT),
                    )
            )
        }

        styleRoot.put("version", 8).put("sources", sources).put("layers", layers)
        return Result(styleRoot.toString())
    }

    /** Ajoute un fond (raster -> source+couche unique ; vectoriel -> style distant fusionné) au style en cours. */
    private suspend fun addLayer(
        sources: JSONObject, layers: JSONArray, styleRoot: JSONObject,
        p: ProviderEntity, idPrefix: String, mbtilesDir: File, opacity: Float, isBase: Boolean,
        hiddenAuthors: List<HiddenAuthor>,
    ) {
        if (p.type != "VECTOR") {
            sources.put(idPrefix, rasterSource(p, mbtilesDir))
            layers.put(rasterLayer(idPrefix, idPrefix, opacity))
            return
        }
        val vectorStyle = if (p.id == CommunityBasemap.PROVIDER_ID) CommunityBasemap.style(p.urlTemplate, hiddenAuthors)
        else VectorStyleStore.style(resolve(p.urlTemplate, p.apiKey)) ?: return   // style distant inaccessible : couche ignorée silencieusement
        val vSources = vectorStyle.optJSONObject("sources") ?: JSONObject()
        val vLayers = vectorStyle.optJSONArray("layers") ?: JSONArray()

        val sourceIdMap = HashMap<String, String>()
        vSources.keys().forEach { origId ->
            val newId = "$idPrefix-$origId"
            sourceIdMap[origId] = newId
            sources.put(newId, vSources.get(origId))
        }
        for (i in 0 until vLayers.length()) {
            val layer = vLayers.getJSONObject(i)
            // une couche "background" remplirait tout le canevas par-dessus le fond déjà posé : à garder
            // seulement quand ce fond vectoriel est lui-même le fond arrière-plan (isBase), pas en overlay.
            if (layer.optString("type") == "background" && !isBase) continue
            val newLayer = JSONObject(layer.toString())
            newLayer.put("id", "$idPrefix-${layer.optString("id")}")
            layer.optString("source").takeIf { it.isNotBlank() }?.let { origSrc ->
                sourceIdMap[origSrc]?.let { newLayer.put("source", it) }
            }
            applyOpacity(newLayer, opacity)
            layers.put(newLayer)
        }
        if (!styleRoot.has("glyphs")) vectorStyle.optString("glyphs").takeIf { it.isNotBlank() }?.let { styleRoot.put("glyphs", it) }
        if (!styleRoot.has("sprite")) vectorStyle.optString("sprite").takeIf { it.isNotBlank() }?.let { styleRoot.put("sprite", it) }
    }

    /** Applique une transparence uniforme à une couche, quel que soit son type (raster/vecteur). Écrase
     *  toute expression d'opacité existante (ex. rampe par zoom) de la couche source par cette valeur fixe. */
    private fun applyOpacity(layer: JSONObject, opacity: Float) {
        if (opacity >= 1f) return
        val paint = layer.optJSONObject("paint") ?: JSONObject().also { layer.put("paint", it) }
        when (layer.optString("type")) {
            "fill" -> paint.put("fill-opacity", opacity)
            "line" -> paint.put("line-opacity", opacity)
            "circle" -> paint.put("circle-opacity", opacity)
            "fill-extrusion" -> paint.put("fill-extrusion-opacity", opacity)
            "heatmap" -> paint.put("heatmap-opacity", opacity)
            "raster" -> paint.put("raster-opacity", opacity)
            "background" -> paint.put("background-opacity", opacity)
            "symbol" -> { paint.put("icon-opacity", opacity); paint.put("text-opacity", opacity) }
        }
    }

    private fun rasterSource(p: ProviderEntity, mbtilesDir: File): JSONObject {
        val src = JSONObject().put("type", "raster").put("tileSize", p.tileSize)
        if (p.maxZoom > 0) src.put("maxzoom", p.maxZoom)
        // Sans minzoom, MapLibre demande aussi les tuiles des petits zooms. Pour un WMS qui ne commence
        // qu'au zoom 13, chacune fait dessiner au serveur tout un pays a grande echelle : des rafales
        // couteuses, que le pare-feu du WMS portugais (retire depuis) sanctionnait (constate le 2026-11-29).
        if (p.type != "MBTILES" && p.minZoom > 0) src.put("minzoom", p.minZoom)
        when (p.type) {
            "MBTILES" -> {
                val path = if (p.urlTemplate.startsWith("mbtiles://")) p.urlTemplate
                else "mbtiles://" + File(mbtilesDir, p.urlTemplate).absolutePath
                src.put("tiles", JSONArray().put(path))
            }
            else -> src.put("tiles", JSONArray(tiles(p)))
        }
        p.attribution?.let { src.put("attribution", it) }
        return src
    }

    private fun demSource(p: ProviderEntity): JSONObject =
        JSONObject().put("type", "raster-dem").put("encoding", "terrarium")
            .put("tileSize", p.tileSize).put("tiles", JSONArray(tiles(p)))

    private fun rasterLayer(id: String, source: String, opacity: Float = 1f): JSONObject =
        JSONObject().put("id", id).put("type", "raster").put("source", source).also { applyOpacity(it, opacity) }

    /** Étend {s} (subdomains) et remplace {KEY}. Renvoie 1..n URLs. */
    private fun tiles(p: ProviderEntity): List<String> {
        val base = resolve(p.urlTemplate, p.apiKey)
        val subs = p.subdomains?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        return if (subs.isNullOrEmpty() || !base.contains("{s}")) listOf(base)
        else subs.map { base.replace("{s}", it) }
    }

    /** {LANG} : la langue des noms d'un style publie par langue (le fond Otakam), d'apres celle de l'application. */
    internal fun resolve(url: String, key: String?, appLanguage: String = java.util.Locale.getDefault().language): String =
        url.replace("{KEY}", key ?: "").replace("{LANG}", com.otakam.app.basemap.OtakamBasemap.styleLanguage(appLanguage))
}
