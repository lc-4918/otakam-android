package com.otakam.app.data.publication

import com.otakam.app.domain.model.RoutingProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/**
 * Ce qui part du telephone quand on publie une couche.
 *
 * Les lignes seules, coordonnees et altitudes : ni les points (ils portent des photos, citees par leur
 * chemin sur le telephone), ni les attributs (temps de passage, noms de fichiers). Le serveur n'en garderait
 * rien (la trace publique ne dit pas quand l'auteur y etait) : autant qu'ils ne voyagent pas.
 */
object PublicationDocument {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Le document a publier tire du GeoJSON de la couche, ou null s'il ne porte aucune ligne de deux points
     * au moins.
     *
     * @throws IllegalArgumentException si [geoJson] ne se lit pas
     */
    fun linesOnly(geoJson: String): JsonObject? {
        val root = json.parseToJsonElement(geoJson).jsonObject
        val features = (root["features"] as? JsonArray).orEmpty()
        val lines = features.mapNotNull { feature ->
            val geometry = (feature as? JsonObject)?.get("geometry") as? JsonObject ?: return@mapNotNull null
            val type = (geometry["type"] as? JsonPrimitive)?.content
            val coordinates = geometry["coordinates"] as? JsonArray ?: return@mapNotNull null
            val kept = when (type) {
                "LineString" -> coordinates.takeIf { it.size >= 2 }
                "MultiLineString" -> JsonArray(coordinates.filter { part -> part is JsonArray && part.size >= 2 })
                    .takeIf { it.isNotEmpty() }
                else -> null
            } ?: return@mapNotNull null
            buildJsonObject {
                put("type", "Feature")
                put("properties", JsonObject(emptyMap()))
                put("geometry", buildJsonObject {
                    put("type", type)
                    put("coordinates", kept)
                })
            }
        }
        if (lines.isEmpty()) return null
        return buildJsonObject {
            put("type", "FeatureCollection")
            put("features", JsonArray(lines))
        }
    }

    /**
     * La discipline proposee pour une couche : celle de son enregistrement, sinon la discipline par defaut
     * des reglages. Le velo de route et le gravel n'ont pas de branche a eux dans la Bibliotheque : VTC.
     */
    fun disciplineOf(layerProfile: String?, defaultProfile: String?): PublicationDiscipline =
        when (RoutingProfile.of(layerProfile ?: defaultProfile)) {
            RoutingProfile.FOOT -> PublicationDiscipline.HIKING
            RoutingProfile.MOUNTAIN_BIKE -> PublicationDiscipline.MOUNTAIN_BIKE
            RoutingProfile.ROAD_BIKE, RoutingProfile.HYBRID_BIKE, RoutingProfile.GRAVEL -> PublicationDiscipline.TREKKING_BIKE
        }
}

