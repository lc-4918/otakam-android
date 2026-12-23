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
        val sourceDirectories = listOf("src/main", "src/github", "src/play").map(::File)
        assertTrue(sourceDirectories.all { it.isDirectory })
        val filesNamingTheRepository = sourceDirectories.flatMap { it.walkTopDown() }
            .filter { it.isFile && it.extension in setOf("kt", "xml", "json") }
            .filter { "lc-4918/" in it.readText() }
            .map { it.path }
        // Dans src/github seulement : la variante du Play Store ne lit rien sur GitHub.
        assertEquals(listOf("src/github/java/com/otakam/app/update/UpdateManager.kt"), filesNamingTheRepository)
    }

    @Test fun `l'index de lieux se lit sur le serveur d'Otakam`() {
        assertTrue(BrouterSegments.DEFAULT_GEOCODE_URL.startsWith("https://otakam.com/"))
    }
}
