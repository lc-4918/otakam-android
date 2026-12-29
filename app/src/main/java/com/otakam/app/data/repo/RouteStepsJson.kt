package com.otakam.app.data.repo

import com.otakam.app.domain.model.RouteStep
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/**
 * Les etapes d'un itineraire dans le GeoJSON de sa couche : la propriete [PROPERTY] de sa ligne.
 *
 * `{"version":1,"steps":[{"name":["Refuge","Vizille"],"lon":5.7,"lat":45.1,"alongM":1200.0,"mapPicked":true}]}`
 *
 * Une propriete de la ligne, et non des points : une version plus ancienne de l'application et le site lisent
 * la trace sans la voir, et rien n'apparait parmi les marqueurs.
 */
internal object RouteStepsJson {
    const val PROPERTY = "routeSteps"
    private const val VERSION = 1

    fun write(steps: List<RouteStep>): JsonObject = buildJsonObject {
        put("version", VERSION)
        put("steps", buildJsonArray {
            steps.forEach { step ->
                add(buildJsonObject {
                    put("name", JsonArray(step.lines.map { JsonPrimitive(it) }))
                    put("lon", step.lon)
                    put("lat", step.lat)
                    put("alongM", step.alongM)
                    if (step.mapPicked) put("mapPicked", true)
                })
            }
        })
    }

    /**
     * Les etapes portees par les proprietes d'une ligne, ou une liste vide : aucune, une version inconnue, ou
     * un contenu abime. Jamais d'erreur : des etapes illisibles ne doivent pas empecher de lire la trace.
     */
    fun read(properties: JsonObject?): List<RouteStep> {
        val stored = properties?.get(PROPERTY) as? JsonObject ?: return emptyList()
        if ((stored["version"] as? JsonPrimitive)?.intOrNull != VERSION) return emptyList()
        val items = stored["steps"] as? JsonArray ?: return emptyList()
        val steps = items.map { readStep(it) ?: return emptyList() }
        val ordered = steps.zipWithNext().all { (previous, next) -> previous.alongM <= next.alongM }
        return if (steps.size >= 2 && ordered) steps else emptyList()
    }

    private fun readStep(item: JsonElement): RouteStep? {
        val step = item as? JsonObject ?: return null
        fun number(key: String) = (step[key] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() }
        val lon = number("lon")?.takeIf { it in -180.0..180.0 } ?: return null
        val lat = number("lat")?.takeIf { it in -90.0..90.0 } ?: return null
        val alongM = number("alongM")?.takeIf { it >= 0.0 } ?: return null
        val name = (step["name"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        val mapPicked = (step["mapPicked"] as? JsonPrimitive)?.contentOrNull == "true"
        return RouteStep(name, lon, lat, mapPicked, alongM)
    }

    /** [document] sans les etapes de ses lignes, le reste a l'identique. */
    fun without(document: JsonObject): JsonObject {
        val features = document["features"] as? JsonArray ?: return document
        return JsonObject(document + ("features" to JsonArray(features.map { feature ->
            val properties = (feature as? JsonObject)?.get("properties") as? JsonObject
            if (properties == null || PROPERTY !in properties) feature
            else JsonObject(feature + ("properties" to JsonObject(properties - PROPERTY)))
        })))
    }
}
