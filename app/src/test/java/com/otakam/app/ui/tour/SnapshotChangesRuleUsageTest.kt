package com.otakam.app.ui.tour

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Une classe d'ecran sans [SnapshotChangesRule] echoue au hasard de l'ordre des classes, 60 s par test. */
class SnapshotChangesRuleUsageTest {
    @Test fun `every compose test class carries the snapshot rule`() {
        val composeTests = File("src/test").walk().filter { it.extension == "kt" && it.name != "SnapshotChangesRuleUsageTest.kt" }
            .map { it.name to it.readText() }.filter { (_, source) -> Regex("create(Android)?ComposeRule[<(]").containsMatchIn(source) }.toList()
        assertTrue(composeTests.isNotEmpty())
        assertEquals(emptyList<String>(), composeTests.filterNot { (_, source) -> "SnapshotChangesRule()" in source }.map { it.first })
    }
}
