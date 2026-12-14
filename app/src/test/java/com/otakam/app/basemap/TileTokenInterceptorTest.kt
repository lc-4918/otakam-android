package com.otakam.app.basemap

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le jeton ne part qu'avec les archives de tuiles du fond Otakam, et un refus se signale. */
class TileTokenInterceptorTest {

    private val seen = mutableListOf<Request>()
    private val refused = mutableListOf<String>()
    private var status = 206
    private var token: String? = "jeton-1"

    private val client = OkHttpClient.Builder()
        .addInterceptor(TileTokenInterceptor(OtakamBasemap.tokenPrefixes("https://otakam.com"), { token }, { refused += it }))
        // Le "reseau" du test : il note la requete et rend la reponse preparee.
        .addInterceptor { chain ->
            seen += chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(status).message("")
                .body(ByteArray(0).toResponseBody()).build()
        }
        .build()

    private fun get(url: String) = client.newCall(Request.Builder().url(url).build()).execute().close()

    @Test fun `the token goes only with the basemap tile archives`() {
        get("https://otakam.com/fond/tiles/openmaptiles-france-border-20261213.pmtiles")
        get("https://otakam.com/fond/xyz/openmaptiles-france-border-20261213/14/8529/5974.mvt")
        get("https://otakam.com/fond/xyz/openmaptiles-france-border-20261213.json")
        get("https://otakam.com/fond/style/basemap-fr.json")
        get("https://tile.openstreetmap.org/1/0/0.png")
        get("https://evil.example/fond/tiles/x.pmtiles?https://otakam.com/fond/tiles/")
        seen.take(3).forEach { assertEquals("Bearer jeton-1", it.header("Authorization")) }
        seen.drop(3).forEach { assertNull(it.url.toString(), it.header("Authorization")) }
    }

    @Test fun `without a token the request goes as it is`() {
        token = null
        get("https://otakam.com/fond/tiles/a.pmtiles")
        assertNull(seen.single().header("Authorization"))
    }

    @Test fun `a refused tile reports the token it used`() {
        status = 401
        get("https://otakam.com/fond/tiles/a.pmtiles")
        assertEquals(listOf("jeton-1"), refused)
        status = 403
        get("https://otakam.com/fond/style/basemap-fr.json")
        assertTrue(refused.size == 1)
    }
}
