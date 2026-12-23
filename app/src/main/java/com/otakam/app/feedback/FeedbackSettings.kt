package com.otakam.app.feedback

import com.otakam.app.data.db.SettingsEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Tous les parametres de l'application, joints a un bug. L'issue est publique : ce qui dit ou l'on est, ce
 * qu'on a cherche, comment ses dossiers s'appellent ou ouvre un service est masque. Un champ masque garde sa
 * place, et reste vide s'il l'etait : savoir qu'il est rempli suffit a comprendre un bug.
 */
object FeedbackSettings {
    const val MASKED = "(masqué)"

    /** Un reglage personnel ajoute a [SettingsEntity] doit rejoindre cette liste (cf. FeedbackSettingsTest). */
    val PersonalFields = setOf(
        "lastLat", "lastLon", "plannerHistory", "customTitle", "avatarSource", "mbtilesDir", "importDir",
        "offTrackAlertSoundUri", "elevationWorldKey", "hiddenAuthors",
    )

    private val json = Json { encodeDefaults = true }

    fun of(settings: SettingsEntity): JsonObject =
        JsonObject(json.encodeToJsonElement(SettingsEntity.serializer(), settings).jsonObject.mapValues { (name, value) ->
            if (name in PersonalFields && value != JsonPrimitive("")) JsonPrimitive(MASKED) else value
        })
}
