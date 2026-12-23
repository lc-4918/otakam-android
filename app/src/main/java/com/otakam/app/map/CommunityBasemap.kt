package com.otakam.app.map

import com.otakam.app.R
import com.otakam.app.data.publication.HiddenAuthor
import org.json.JSONArray
import org.json.JSONObject

/**
 * La carte Communaute : les traces publiees sur otakam.com, une carte vectorielle en ligne du monde (choix de Luc,
 * 2026-12-22). Transparente comme l'AF3V : seule, elle montre les traces sans fond, et elle se superpose a une
 * autre carte dans un composite.
 *
 * Son adresse est la liste publique du serveur, en GeoJSON, que MapLibre lit et decoupe lui-meme. Le style est
 * ecrit ici, il n'y a pas de style.json a telecharger.
 */
object CommunityBasemap {
    const val PROVIDER_ID = "community"
    const val NAME = "Communauté"
    const val TRACKS_URL = "https://otakam.com/api/v1/publications/community"
    const val ATTRIBUTION = "Traces de la Communauté Otakam, CC BY-SA 4.0"

    private const val SOURCE_ID = "community"
    private const val CASING_LAYER_ID = "community-casing"
    private const val LINE_LAYER_ID = "community-line"
    private const val LINE_COLOR = "#7E57C2"
    private const val CASING_COLOR = "#FFFFFF"

    /** La miniature du gestionnaire : un dessin, les vraies traces etant trop rares a un endroit donne. */
    fun fixedThumbnail(providerId: String): Int? =
        if (providerId == PROVIDER_ID) R.drawable.community_map_preview else null

    /** La couche [layerId] de la carte porte-t-elle les traces ? Son identifiant est prefixe a la pose. */
    fun isTracksLayer(layerId: String): Boolean = layerId.endsWith("-$LINE_LAYER_ID")

    /** Le style de la carte : un trait violet borde de blanc, sur les traces de [tracksUrl], sauf celles des [hiddenAuthors]. */
    fun style(tracksUrl: String, hiddenAuthors: List<HiddenAuthor> = emptyList()): JSONObject = JSONObject()
        .put("version", 8)
        .put("sources", JSONObject().put(SOURCE_ID, JSONObject().put("type", "geojson").put("data", tracksUrl)))
        .put("layers", JSONArray()
            .put(line(CASING_LAYER_ID, CASING_COLOR, 2.4, 3.8, 5.4).withoutAuthors(hiddenAuthors))
            .put(line(LINE_LAYER_ID, LINE_COLOR, 1.2, 2.2, 3.4).withoutAuthors(hiddenAuthors)))

    /** Une trace filtree n'est ni dessinee ni touchee. */
    private fun JSONObject.withoutAuthors(authors: List<HiddenAuthor>): JSONObject {
        if (authors.isEmpty()) return this
        val (identified, namedOnly) = authors.partition { it.id.isNotEmpty() }
        return put("filter", JSONArray().put("!").put(JSONArray().put("any")
            .put(propertyIn("authorId", identified.map { it.id }))
            .put(propertyIn("author", namedOnly.map { it.name }))))
    }

    /** "to-string" : une trace sans cette propriete vaut un texte vide, et non une erreur d'expression. */
    private fun propertyIn(property: String, values: List<String>): JSONArray = JSONArray().put("in")
        .put(JSONArray().put("to-string").put(JSONArray().put("get").put(property)))
        .put(JSONArray().put("literal").put(JSONArray(values)))

    /** Un trait dont la largeur grandit du zoom 8 au zoom 16. */
    private fun line(id: String, color: String, widthAt8: Double, widthAt12: Double, widthAt16: Double): JSONObject {
        val width = JSONArray().put("interpolate").put(JSONArray().put("linear")).put(JSONArray().put("zoom"))
            .put(8).put(widthAt8).put(12).put(widthAt12).put(16).put(widthAt16)
        return JSONObject().put("id", id).put("type", "line").put("source", SOURCE_ID)
            .put("paint", JSONObject().put("line-color", color).put("line-width", width))
            .put("layout", JSONObject().put("line-cap", "round").put("line-join", "round"))
    }
}
