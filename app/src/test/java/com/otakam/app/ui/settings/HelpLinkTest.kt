package com.otakam.app.ui.settings

import com.otakam.app.data.LocalePrefs
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpLinkTest {

    @Test fun `une langue de l'aide s'ouvre telle quelle`() {
        HelpLanguages.forEach { assertEquals("https://otakam.com/help/android/$it/", helpUrl(it)) }
    }

    @Test fun `une langue sans aide ouvre une langue proche ou l'anglais`() {
        assertEquals("https://otakam.com/help/android/es/", helpUrl("ca"))
        assertEquals("https://otakam.com/help/android/es/", helpUrl("eu"))
        assertEquals("https://otakam.com/help/android/en/", helpUrl("pt"))
        assertEquals("https://otakam.com/help/android/en/", helpUrl("ja"))
    }

    @Test fun `la confidentialite s'ouvre dans la langue, ou une langue proche`() {
        HelpLanguages.forEach { assertEquals("https://otakam.com/$it/privacy", privacyUrl(it)) }
        assertEquals("https://otakam.com/es/privacy", privacyUrl("eu"))
        assertEquals("https://otakam.com/en/privacy", privacyUrl("pt"))
    }

    @Test fun `chaque langue de l'application mene a une aide ecrite`() {
        val content = listOf(File("../docs/help/content"), File("docs/help/content")).first { it.isDirectory }
        LocalePrefs.SELECTABLE.forEach { language ->
            val written = helpUrl(language).trimEnd('/').substringAfterLast('/')
            assertTrue("$language ouvre $written", File(content, "$written/index.md").exists())
        }
    }
}
