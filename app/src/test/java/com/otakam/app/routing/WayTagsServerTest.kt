package com.otakam.app.routing

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Les attributs des voies sur le serveur Otakam : ce qui part, et ce qu'on lit de la reponse. */
class WayTagsServerTest {

    @Test fun `only way numbers are sent`() {
        assertEquals("https://otakam.com/api/v1/ways/attributes", WayTagsServer.url("https://otakam.com/"))
        assertEquals("""{"ids":[807287666,1569218497]}""", WayTagsServer.body(listOf(807287666L, 1_569_218_497L)))
    }

    @Test fun `the answer is read by way`() {
        assertEquals(mapOf(1_569_218_497L to "highway=track surface=gravel"),
            WayTagsServer.parse("""{"ways":{"1569218497":"highway=track surface=gravel"}}"""))
        assertEquals(emptyMap<Long, String>(), WayTagsServer.parse("""{"ways":{}}"""))
    }

    /** La page d'un wifi d'hotel repond elle aussi. */
    @Test fun `a foreign page is not an answer`() {
        assertNull(WayTagsServer.parse("<html>Wifi</html>"))
        assertNull(WayTagsServer.parse("{}"))
        assertNull(WayTagsServer.parse(null))
    }

    @Test fun `many ways are asked in batches without repeating any`() = runBlocking {
        val sizes = mutableListOf<Int>()
        val wayIds = (1L..WayTagsServer.WAYS_PER_REQUEST + 1L).toList()
        val tags = WayTagsServer.tagsOf(wayIds + wayIds) { body ->
            sizes += body.count { it == ',' } + 1
            """{"ways":{"${sizes.size}":"highway=path"}}"""
        }
        assertEquals(listOf(WayTagsServer.WAYS_PER_REQUEST, 1), sizes)
        assertEquals(mapOf(1L to "highway=path", 2L to "highway=path"), tags)
    }

    @Test fun `one failed batch fails the whole request`() = runBlocking {
        var requests = 0
        assertNull(WayTagsServer.tagsOf((1L..WayTagsServer.WAYS_PER_REQUEST + 1L).toList()) {
            if (requests++ == 0) """{"ways":{}}""" else null
        })
    }
}
