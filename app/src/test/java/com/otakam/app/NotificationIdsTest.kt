package com.otakam.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Deux notifications au meme numero s'effacent l'une l'autre : l'alerte d'eloignement et un telechargement l'ont fait. */
class NotificationIdsTest {

    @Test fun `chaque notification a son propre numero`() {
        val declaration = Regex("""const val \w*_ID = (49\d\d)\b""")
        val identifiers = listOf("src/main", "src/github").map(::File).flatMap { it.walkTopDown() }
            .filter { it.extension == "kt" }
            .flatMap { file -> declaration.findAll(file.readText()).map { it.groupValues[1] } }
        assertTrue(identifiers.size >= 8)
        assertEquals(emptyList<String>(), identifiers.groupBy { it }.filterValues { it.size > 1 }.keys.toList())
    }
}
