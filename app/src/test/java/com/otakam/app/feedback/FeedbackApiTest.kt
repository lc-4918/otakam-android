package com.otakam.app.feedback

import com.otakam.app.account.ApiResult
import com.otakam.app.account.HttpResponse
import com.otakam.app.account.HttpTransport
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class FeedbackApiTest {
    private val message = FeedbackMessage(FeedbackKind.SUGGESTION, "Titre", "Texte", listOf("QUJD"), "1.0",
        "Android 12", "samsung", "fr", "clair", null)

    private fun api(transport: HttpTransport) = FeedbackApi("https://otakam.test", "1.0", transport)

    @Test fun `le message part au serveur et rend l'adresse de l'issue`() {
        var sent = ""
        val result = api { method, url, _, body ->
            assertEquals("POST https://otakam.test/api/v1/feedback", "$method $url")
            sent = body!!.toString(Charsets.UTF_8)
            HttpResponse(201, emptyMap(), """{"number":7,"url":"https://github.test/7"}""")
        }.send(message)
        assertEquals(PublishedFeedback(7, "https://github.test/7"), (result as ApiResult.Success).value)
        assertEquals("SUGGESTION", Json.parseToJsonElement(sent).jsonObject["kind"]!!.jsonPrimitive.content)
    }

    @Test fun `un refus porte son code, une reponse illisible aussi`() {
        assertEquals(ApiResult.Refused(429, "too_many_requests"),
            api { _, _, _, _ -> HttpResponse(429, emptyMap(), """{"code":"too_many_requests"}""") }.send(message))
        assertEquals(ApiResult.Refused(201, "unreadable_response"),
            api { _, _, _, _ -> HttpResponse(201, emptyMap(), "<html>") }.send(message))
    }

    @Test fun `le theme systeme rappelle celui de l'appareil`() {
        assertEquals("clair", feedbackTheme("light", systemDark = true))
        assertEquals("sombre", feedbackTheme("dark", systemDark = false))
        assertEquals("système (sombre)", feedbackTheme("system", systemDark = true))
        assertEquals("système (clair)", feedbackTheme("system", systemDark = false))
    }

    @Test fun `sans reseau le dit`() {
        assertEquals(ApiResult.Offline, api { _, _, _, _ -> throw IOException() }.send(message))
    }
}
