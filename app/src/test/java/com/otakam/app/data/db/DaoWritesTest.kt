package com.otakam.app.data.db

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Chaque UPDATE des dossiers et des couches pose `updatedAt` et la marque d'envoi : une modification qui les
 * oublierait ne partirait jamais vers le compte. Seuls les champs purement locaux en sont dispenses.
 *
 * Les annotations de Room ne se lisent pas a l'execution : on lit le SQL dans la source des DAO.
 */
class DaoWritesTest {

    /** Les champs purement locaux, et la tenue de la synchronisation, qui n'est pas une modification. */
    private val localOnlyColumns = setOf(
        "visible", "slopeColored", "localOnly", "pendingSync",
        "serverRevision", "geometryVersion", "geometrySyncedAt", "uuid",
        // La publication sur otakam.com : propre a l'appareil, hors synchronisation (base 105).
        "publicationId",
    )

    private fun updateQueries(): List<String> {
        val source = File("src/main/java/com/otakam/app/data/db/Daos.kt").readText()
        return Regex("\"(UPDATE (folders|layers) SET [^\"]*)\"").findAll(source).map { it.groupValues[1] }.toList()
    }

    /** Les colonnes affectees, en coupant aux virgules hors parentheses (`COALESCE(a, 0)` reste entier). */
    private fun assignedColumns(query: String): List<String> {
        val assignments = mutableListOf<String>()
        var depth = 0
        val current = StringBuilder()
        for (character in query.substringAfter(" SET ").substringBefore(" WHERE ")) {
            when {
                character == '(' -> depth++
                character == ')' -> depth--
                character == ',' && depth == 0 -> {
                    assignments += current.toString()
                    current.clear()
                    continue
                }
            }
            current.append(character)
        }
        assignments += current.toString()
        return assignments.map { it.substringBefore("=").trim() }
    }

    @Test fun `the DAO source has update queries to check`() {
        assertTrue(updateQueries().size >= 8)
    }

    @Test fun `every update of a synchronised field sets updatedAt and pendingSync`() {
        updateQueries().forEach { query ->
            val columns = assignedColumns(query)
            if (columns.all { it in localOnlyColumns }) return@forEach
            assertTrue(query, "updatedAt" in columns)
            assertTrue(query, "pendingSync" in columns)
        }
    }

    @Test fun `every synchronised field written by a query gets its own date`() {
        val fieldDates = mapOf(
            "name" to "nameUpdatedAt", "parentId" to "positionUpdatedAt", "folderId" to "positionUpdatedAt",
            "sortKey" to "positionUpdatedAt", "color" to "colorUpdatedAt", "schemaJson" to "geometryUpdatedAt",
            "description" to "descriptionUpdatedAt", "link" to "linkUpdatedAt", "routingProfile" to "disciplineUpdatedAt",
        )
        updateQueries().forEach { query ->
            val columns = assignedColumns(query)
            columns.mapNotNull { fieldDates[it] }.forEach { date -> assertTrue("$date : $query", date in columns) }
        }
    }
}
