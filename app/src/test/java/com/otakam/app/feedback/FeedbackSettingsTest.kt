package com.otakam.app.feedback

import com.otakam.app.data.db.SettingsEntity
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FeedbackSettingsTest {
    @Test fun `tous les parametres y sont, meme a leur valeur par defaut`() {
        val exported = FeedbackSettings.of(SettingsEntity(theme = "dark"))
        assertEquals(SettingsEntity.serializer().descriptor.elementsCount, exported.size)
        assertEquals(JsonPrimitive("dark"), exported["theme"])
        assertEquals(JsonPrimitive(200), exported["ambientCacheMb"])
    }

    @Test fun `ce qui est personnel est masque, et reste vide s'il l'etait`() {
        val exported = FeedbackSettings.of(SettingsEntity(lastLat = 45.8992, lastLon = 6.1294,
            plannerHistory = "12 rue des Lilas", elevationWorldKey = "cle-secrete", importDir = "content://Perso"))
        val text = exported.toString()
        listOf("45.8992", "6.1294", "Lilas", "cle-secrete", "Perso").forEach { assertFalse(it, it in text) }
        assertEquals(JsonPrimitive(FeedbackSettings.MASKED), exported["plannerHistory"])
        assertEquals(JsonPrimitive(""), exported["mbtilesDir"])
    }

    /**
     * Un reglage en texte ajoute plus tard partirait en public sans que personne y pense : ce test echoue
     * alors, et demande de le ranger, ici ou dans les champs masques.
     */
    @Test fun `chaque reglage en texte est declare public ou personnel`() {
        val textFields = FeedbackSettings.of(SettingsEntity()).filterValues { it is JsonPrimitive && it.isString }.keys
        assertEquals(emptySet<String>(), textFields - FeedbackSettings.PersonalFields - publicTextFields)
        val allFields = FeedbackSettings.of(SettingsEntity()).keys
        assertEquals(emptySet<String>(), FeedbackSettings.PersonalFields - allFields)
    }

    private val publicTextFields = setOf(
        "units", "sideMenuMode", "defaultBasemapId", "theme", "titleInfos", "cursorInfos", "poiSymbol",
        "basemapControlMode", "bubblePosition", "updateCheckMode", "geocodingUrl", "routeEngine", "routingUrl",
        "routingUrlBrouter", "routingProfile", "routePrefsRoad", "routePrefsGravel", "routePrefsHybrid",
        "routePrefsMtb", "routePrefsFoot", "poiHiddenCategories", "poiBikeGroups", "poiOsmUrl", "elevationIgnUrl",
        "elevationWorldUrl", "gpsMarkerStyle", "gpsMarkerColor", "dashboardHidden", "dashboardFontSizes",
        "profileVerticalScale", "recordingResumeMode", "mapButtonStyle", "drawerTrackInfos",
    )
}
