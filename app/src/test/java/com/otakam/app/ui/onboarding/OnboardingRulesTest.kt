package com.otakam.app.ui.onboarding

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Qui voit l'accueil du premier lancement, et ou se pose le voile sous son texte. */
@RunWith(RobolectricTestRunner::class)
class OnboardingRulesTest {
    private val context: Context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun `une installation neuve montre l'accueil, jusqu'a ce qu'il soit passe`() {
        OnboardingPrefs.decide(context, databaseExists = false, versionCode = 1)
        assertTrue(OnboardingPrefs.pending(context))
        assertTrue(OnboardingPrefs.showsButtonsPage(context))
        // Quitte en route : la base existe desormais, et l'accueil revient quand meme.
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 1)
        assertTrue(OnboardingPrefs.pending(context))
        OnboardingPrefs.markDone(context)
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 1)
        assertFalse(OnboardingPrefs.pending(context))
    }

    @Test fun `une mise a jour le montre, une fois pour cette version, sans la page des boutons`() {
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 1)
        assertTrue(OnboardingPrefs.pending(context))
        assertFalse(OnboardingPrefs.showsButtonsPage(context))
        OnboardingPrefs.markDone(context)
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 1)
        assertFalse(OnboardingPrefs.pending(context))
    }

    @Test fun `il revient a chaque nouvelle version, sans la page des boutons`() {
        OnboardingPrefs.decide(context, databaseExists = false, versionCode = 1)
        OnboardingPrefs.markDone(context)
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 2)
        assertTrue(OnboardingPrefs.pending(context))
        assertFalse(OnboardingPrefs.showsButtonsPage(context))
        // Quitte en route, puis encore une version : toujours sans les boutons.
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 3)
        assertTrue(OnboardingPrefs.pending(context))
        assertFalse(OnboardingPrefs.showsButtonsPage(context))
    }

    private fun savePendingFromOlderVersion(pending: Boolean) {
        context.getSharedPreferences("onboarding_prefs", Context.MODE_PRIVATE).edit().putBoolean("pending", pending).commit()
    }

    @Test fun `ecarte par une version precedente, il se montre quand meme`() {
        savePendingFromOlderVersion(false)
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 1)
        assertTrue(OnboardingPrefs.pending(context))
        assertFalse(OnboardingPrefs.showsButtonsPage(context))
    }

    @Test fun `quitte en route avant la mise a jour, il garde la page des boutons`() {
        savePendingFromOlderVersion(true)
        OnboardingPrefs.decide(context, databaseExists = true, versionCode = 1)
        assertTrue(OnboardingPrefs.pending(context))
        assertTrue(OnboardingPrefs.showsButtonsPage(context))
    }

    @Test fun `le voile est plein peu apres le debut du texte, a toute hauteur`() {
        val (start, full) = veilRange(0.5f)
        assertEquals(0.36f, start, 0.001f)
        assertEquals(0.60f, full, 0.001f)
        for (textTop in listOf(0f, 0.05f, 0.9f, 1f)) {
            val (from, to) = veilRange(textTop)
            assertTrue("$textTop", from >= 0f && from < to && to < 1f)
        }
    }
}
