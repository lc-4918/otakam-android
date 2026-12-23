package com.otakam.app

import com.otakam.app.routing.offline.BrouterSegments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Le depot GitHub fermera apres la publication sur le Play Store : l'application ne doit plus rien y lire, hors sa
 * propre mise a jour, qui disparaitra avec lui (cf. docs/roadmap/play-store/SUIVI.md).
 */
class PublicRepositoryUseTest {

    @Test fun `seule la mise a jour de l'application lit le depot GitHub`() {
        val sourceDirectory = listOf("src/main", "app/src/main").map(::File).first { it.isDirectory }
        val filesNamingTheRepository = sourceDirectory.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml", "json") }
            .filter { "lc-4918/" in it.readText() }
            .map { it.name }.toList()
        assertEquals(listOf("UpdateManager.kt"), filesNamingTheRepository)
    }

    @Test fun `l'index de lieux se lit sur le serveur d'Otakam`() {
        assertTrue(BrouterSegments.DEFAULT_GEOCODE_URL.startsWith("https://otakam.com/"))
    }
}
