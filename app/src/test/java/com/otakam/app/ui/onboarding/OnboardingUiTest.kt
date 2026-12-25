package com.otakam.app.ui.onboarding

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountApi
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountStore
import com.otakam.app.account.HttpResponse
import com.otakam.app.account.ReversibleCipher
import com.otakam.app.account.ScriptedServer
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.data.imp.ImportInbox
import com.otakam.app.location.LocationHub
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.components.MapSurface
import com.otakam.app.ui.nav.AppRoot
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.theme.OtakamTheme
import com.otakam.app.ui.tour.GuidedTour
import com.otakam.app.ui.tour.GuidedTourPrefs
import com.otakam.app.ui.tour.GuidedTourState
import com.otakam.app.ui.tour.SnapshotChangesRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/** L'accueil du premier lancement, dans l'application entiere ; seule la carte est remplacee. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w412dp-h869dp-xhdpi", application = TestOtakamApp::class)
class OnboardingUiTest {
    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val tour get() = ViewModelProvider(compose.activity)[GuidedTourState::class.java]
    private var mapShown = false

    private val recordingMap = object : MapSurface {
        @Composable override fun Render(
            modifier: Modifier, controller: MapController, styleJson: String?, ambientCacheMb: Int, onReady: () -> Unit,
        ) { mapShown = true }
    }

    @Before fun freshInstall() {
        ImportInbox.clear()
        LocationHub.stopRequestedByUser()
        OnboardingPrefs.decide(app, databaseExists = false, versionCode = 1)
        runBlocking {
            app.repository.adminSettingsApplied = false
            app.repository.ensureSeed()
            val current = app.repository.settings.get() ?: SettingsEntity()
            app.repository.settings.upsert(current.copy(geocodingUrl = "http://127.0.0.1:1", routingUrl = "http://127.0.0.1:1"))
        }
    }

    @After fun emptyInbox() = ImportInbox.clear()

    private fun openApp() {
        compose.setContent { OtakamTheme { AppRoot(autoCheckUpdates = false, map = recordingMap) } }
        compose.waitForIdle()
    }

    private fun shown(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(15_000, condition)
    private fun touch(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()

    private fun skipToTours() {
        touch("onboarding_skip")
        waitFor { shown("onboarding_buttons") }
        compose.onNodeWithTag("onboarding_buttons_continue").performClick()
        waitFor { shown("onboarding_tours") }
    }

    private fun savedSettings() = runBlocking { app.repository.settings.get()!! }

    @Test fun `les boutons choisis s'allument a Continuer, les autres restent masques`() {
        openApp()
        touch("onboarding_skip")
        waitFor { shown("onboarding_buttons") }
        OptionalMapButton.entries.forEach { compose.onNodeWithTag("onboarding_button_${it.name}").assertIsOff() }
        touch("onboarding_button_PLACE_SEARCH")
        touch("onboarding_button_MEASURE")
        touch("onboarding_button_TRACK_EDIT")
        touch("onboarding_button_TRACK_EDIT")
        compose.onNodeWithTag("onboarding_button_PLACE_SEARCH").assertIsOn()
        assertTrue("rien ne s'ecrit avant Continuer", OptionalMapButton.shownIn(savedSettings()).isEmpty())
        compose.onNodeWithTag("onboarding_buttons_continue").performClick()
        val expected = setOf(OptionalMapButton.PLACE_SEARCH, OptionalMapButton.MEASURE)
        waitFor { OptionalMapButton.shownIn(savedSettings()) == expected }
    }

    /** Les points d'interet sont premium : l'accueil propose l'essai au lieu de les allumer (Luc, 2026-12-25). */
    @Test fun `hors premium, allumer les points d'interet propose l'essai`() {
        openApp()
        touch("onboarding_skip")
        waitFor { shown("onboarding_buttons") }
        touch("onboarding_button_POINTS_OF_INTEREST")
        waitFor { shown("premium_offer") }
        compose.onNodeWithTag("onboarding_button_POINTS_OF_INTEREST").assertIsOff()

        // La connexion a un compte premium ferme la popup et allume le bouton demande.
        app.setPremium(true)
        waitFor { !shown("premium_offer") }
        compose.onNodeWithTag("onboarding_button_POINTS_OF_INTEREST").assertIsOn()
        compose.onNodeWithTag("onboarding_buttons_continue").performClick()
        waitFor { savedSettings().poiEnabled }
    }

    @Test fun `continuer sans rien toucher ne change pas les reglages`() {
        openApp()
        val before = savedSettings()
        skipToTours()
        compose.waitForIdle()
        assertEquals(before, savedSettings())
    }

    @Test fun `sans compte, puis la carte, et l'accueil ne revient pas`() {
        openApp()
        compose.onNodeWithTag("onboarding_account").assertIsDisplayed()
        assertFalse("la carte demanderait la localisation", mapShown)
        skipToTours()
        assertTrue(OnboardingPrefs.pending(app))
        compose.onNodeWithTag("onboarding_open_map").performClick()
        waitFor { mapShown }
        assertFalse(shown("onboarding_tours"))
        assertFalse(OnboardingPrefs.pending(app))
    }

    private fun openMapFromOnboarding() {
        openApp()
        skipToTours()
        compose.onNodeWithTag("onboarding_open_map").performClick()
        waitForFindToursStep(0)
    }

    private fun waitForFindToursStep(index: Int) = waitFor {
        tour.running == GuidedTour.FIND_TOURS && tour.stepIndex == index && shown("tour_bubble") &&
            tour.target?.let { tour.boundsOf(it) } != null
    }

    @Test fun `aller a la carte montre ou retrouver les visites`() {
        openMapFromOnboarding()
        compose.onNodeWithTag("tour_hole").performClick()
        waitForFindToursStep(1)
        compose.onNodeWithTag("tour_next").performClick()
        waitForFindToursStep(2)
        assertTrue("les reglages s'ouvrent", shown("settings_logo"))
        compose.onNodeWithTag("tour_next").performClick()
        waitFor { shown("menu_guided_tours") }
        waitForFindToursStep(2)
        // Les autres entrees du menu ne font rien ; celle des visites termine.
        compose.onNodeWithTag("menu_about").performClick()
        compose.waitForIdle()
        assertEquals(GuidedTour.FIND_TOURS, tour.running)
        compose.onNodeWithTag("menu_guided_tours").performClick()
        waitFor { tour.running == null }
        compose.waitForIdle()
        assertFalse("les reglages se referment", shown("settings_logo"))
        assertFalse("pas de fenetre de fin", shown("tour_all"))
        assertFalse(shown("tour_start_dialog"))
        assertTrue(GuidedTourPrefs.completed(app).isEmpty())
    }

    @Test fun `apres une mise a jour, la carte s'ouvre sans la mini-visite`() {
        OnboardingPrefs.markDone(app)
        OnboardingPrefs.decide(app, databaseExists = true, versionCode = 2)
        openApp()
        touch("onboarding_skip")
        waitFor { shown("onboarding_tours") }
        compose.onNodeWithTag("onboarding_open_map").performClick()
        waitFor { mapShown }
        compose.waitForIdle()
        assertNull(tour.running)
        assertFalse(OnboardingPrefs.pending(app))
    }

    @Test fun `la mini-visite n'attend pas que la carte soit chargee`() {
        openApp()
        skipToTours()
        val before = compose.mainClock.currentTime
        // La carte de ce test ne se declare jamais prete : une visite qui l'attend y passerait quatre secondes.
        compose.onNodeWithTag("onboarding_open_map").performClick()
        waitForFindToursStep(0)
        val elapsedMs = compose.mainClock.currentTime - before
        assertTrue("$elapsedMs ms", elapsedMs < 1_000)
    }

    @Test fun `quittee menu ouvert, la mini-visite le referme`() {
        openMapFromOnboarding()
        compose.onNodeWithTag("tour_next").performClick()
        waitForFindToursStep(1)
        compose.onNodeWithTag("tour_quit").performClick()
        waitFor { tour.running == null }
        compose.waitForIdle()
        compose.onNodeWithTag("drawer_settings").assertIsNotDisplayed()
    }

    @Test fun `la mini-visite se quitte et rend la carte`() {
        openMapFromOnboarding()
        compose.onNodeWithTag("tour_quit").performClick()
        waitFor { tour.running == null }
        assertEquals(app.getString(R.string.tour_quit_message), ShadowToast.getTextOfLatestToast())
    }

    @Test fun `le retour du telephone revient des visites aux boutons, puis au compte`() {
        openApp()
        skipToTours()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor { shown("onboarding_buttons") }
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor { shown("onboarding_account") }
    }

    @Test fun `une visite choisie ouvre la carte et commence`() {
        openApp()
        skipToTours()
        touch("tour_row_ROUTE_PLANNER")
        waitFor { mapShown && shown("tour_bubble") }
        assertEquals(GuidedTour.ROUTE_PLANNER, tour.running)
        assertFalse(OnboardingPrefs.pending(app))
    }

    @Test fun `une visite hors de l'essentiel se choisit dans la liste complete`() {
        openApp()
        skipToTours()
        touch("tour_start_all")
        waitFor { shown("tour_list") }
        touch("tour_row_HYBRID_MAP")
        waitFor { mapShown && shown("tour_bubble") }
        assertEquals(GuidedTour.HYBRID_MAP, tour.running)
        assertFalse(OnboardingPrefs.pending(app))
    }

    @Test fun `un fichier ouvert passe d'abord, l'accueil attend le lancement suivant`() {
        ImportInbox.offer(listOf(Uri.parse("content://test/track.gpx")))
        openApp()
        waitFor { mapShown }
        assertFalse(shown("onboarding_account"))
        assertTrue(OnboardingPrefs.pending(app))
    }

    @Test fun `une application deja installee ouvre la carte`() {
        OnboardingPrefs.markDone(app)
        openApp()
        assertTrue(mapShown)
        assertFalse(shown("onboarding_account"))
    }

    // ---------- la page du compte, contre un serveur joue par le test ----------

    private val server = ScriptedServer()
    private val store = AccountStore(app.getSharedPreferences("onboarding_test", 0), ReversibleCipher())
    private val jeanneJson = """{"id":7,"username":"jeanne","email":"jeanne@example.org","role":"USER","hasPassword":true}"""

    private fun showScreen(showsButtonsPage: Boolean = true): AccountSession {
        val session = AccountSession(AccountApi("https://otakam.test", "0.57.0", server), store,
            "com.otakam.app.debug:/oauth", Dispatchers.Unconfined)
        compose.setContent {
            OtakamTheme { OnboardingScreen(session, showsButtonsPage, emptySet(), emptySet(), onButtonsChosen = {}, onChooseTour = {}, onAllTours = {}, onOpenMap = {}) }
        }
        return session
    }

    private fun openedAddress(): String? = shadowOf(compose.activity).nextStartedActivity
        ?.also { assertEquals(Intent.ACTION_VIEW, it.action) }?.dataString

    @Test fun `la page du compte dit gratuit, le site et l'essai de 7 jours`() {
        showScreen()
        listOf("gratuit", "otakam.com", "7 jours").forEach { promise ->
            compose.onNodeWithText(promise, substring = true).performScrollTo().assertIsDisplayed()
        }
        // Sur un telephone courant, tout tient sans defiler : le titre et le dernier lien se voient ensemble.
        compose.onNodeWithText(app.getString(R.string.onboarding_title)).assertIsDisplayed()
        compose.onNodeWithTag("onboarding_skip").assertIsDisplayed()
    }

    @Test fun `Google ouvre le navigateur, et son retour montre la carte du profil`() {
        server.reply = { request ->
            when {
                request.url.endsWith("/auth/providers") -> HttpResponse(200, emptyMap(), """["google"]""")
                request.url.endsWith("/exchange") -> HttpResponse(200, mapOf("X-Auth-Token" to "t"), jeanneJson)
                else -> HttpResponse(500, emptyMap(), "")
            }
        }
        val session = showScreen()
        touch("onboarding_google")
        compose.waitForIdle()
        assertTrue(openedAddress()!!.contains("/google"))
        runBlocking { session.handleExternalReturn("com.otakam.app.debug:/oauth?code=c") }
        waitFor { shown("onboarding_signed_in") }
        // L'issue est lue : laissee la, elle fermerait la prochaine fenetre de connexion.
        waitFor { session.externalOutcome.value == null }
    }

    @Test fun `sans reseau, Google le dit et n'ouvre rien`() {
        server.offline = true
        showScreen()
        touch("onboarding_google")
        compose.onNodeWithTag("onboarding_message").assertTextEquals(app.getString(R.string.account_error_external))
        assertNull(openedAddress())
    }

    @Test fun `une connexion Google abandonnee le dit sur la page du compte`() {
        val session = showScreen()
        runBlocking { session.handleExternalReturn("com.otakam.app.debug:/oauth?error=external") }
        waitFor { shown("onboarding_message") }
        compose.onNodeWithTag("onboarding_message").assertTextEquals(app.getString(R.string.account_error_external))
        compose.onNodeWithTag("onboarding_account").assertIsDisplayed()
    }

    @Test fun `creer un compte ouvre le site et dit comment finir`() {
        showScreen()
        touch("onboarding_register")
        assertEquals("https://otakam.test/account/register", openedAddress())
        compose.onNodeWithTag("onboarding_message").assertTextEquals(app.getString(R.string.onboarding_register_next))
    }

    // Sur le petit ecran par defaut : au grand format, les champs de cette fenetre, meme seule, ne laissent jamais
    // Compose au repos sous Robolectric.
    @Config(qualifiers = "fr")
    @Test fun `deja un compte ouvre la fenetre de connexion`() {
        showScreen()
        touch("onboarding_sign_in")
        compose.onNodeWithTag("sign_in_dialog").assertIsDisplayed()
    }

    private fun pressBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test fun `deja connecte, la carte du profil remplace le formulaire`() {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org", hasPassword = true))
        showScreen()
        waitFor { shown("onboarding_signed_in") }
        compose.onNodeWithText("jeanne").assertIsDisplayed()
        listOf("onboarding_google", "onboarding_register", "onboarding_sign_in", "onboarding_skip")
            .forEach { assertFalse(it, shown(it)) }
        touch("onboarding_account_continue")
        waitFor { shown("onboarding_buttons") }
        pressBack()
        waitFor { shown("onboarding_signed_in") }
    }

    @Test fun `application deja utilisee, le compte mene droit aux visites`() {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org", hasPassword = true))
        showScreen(showsButtonsPage = false)
        touch("onboarding_account_continue")
        waitFor { shown("onboarding_tours") }
        pressBack()
        waitFor { shown("onboarding_signed_in") }
    }
}
