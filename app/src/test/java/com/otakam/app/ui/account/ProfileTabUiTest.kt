package com.otakam.app.ui.account

import com.otakam.app.ui.tour.SnapshotChangesRule
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountApi
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountState
import com.otakam.app.account.AccountStore
import com.otakam.app.account.HttpResponse
import com.otakam.app.account.ReversibleCipher
import com.otakam.app.account.ScriptedServer
import com.otakam.app.data.sync.SyncCoordinator
import com.otakam.app.premium.PremiumStatus
import com.otakam.app.ui.premium.LocalPremiumGate
import com.otakam.app.ui.premium.PremiumFeature
import com.otakam.app.ui.premium.PremiumGate
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.settings.ProvideSettingsPalette
import com.otakam.app.ui.settings.settingsPalette
import com.otakam.app.ui.theme.OtakamTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** L'onglet Profil : la mention d'un compte premium, l'encart des comptes gratuits, la deconnexion. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w412dp-h1000dp", application = TestOtakamApp::class)
class ProfileTabUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val jeanne = Account(7, "jeanne", "jeanne@example.org", hasPassword = true)
    private val server = ScriptedServer()
    private lateinit var session: AccountSession
    private lateinit var gate: PremiumGate

    @Before fun setUp() {
        val preferences = app.getSharedPreferences("profile_tab_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        server.reply = { HttpResponse(204, emptyMap(), "") }
        val store = AccountStore(preferences, ReversibleCipher())
        store.saveSession("token", jeanne)
        session = AccountSession(AccountApi("https://otakam.test", "0.52.0", server), store,
            "com.otakam.app.debug:/oauth", Dispatchers.Unconfined)
    }

    private fun showProfile(status: PremiumStatus, coordinator: SyncCoordinator? = null, dark: Boolean = false) {
        gate = PremiumGate { status }
        compose.setContent {
            OtakamTheme(if (dark) "dark" else "light") {
                ProvideSettingsPalette(dark = dark) {
                    CompositionLocalProvider(LocalPremiumGate provides gate) {
                        Column(Modifier.background(settingsPalette.screen).verticalScroll(rememberScrollState())) {
                            AccountProfile(session, jeanne, coordinator)
                        }
                    }
                }
            }
        }
    }

    @Test fun `a free account sees the premium zone and no badge`() {
        showProfile(PremiumStatus(signedIn = true))
        compose.onNodeWithTag("profile_header").assertIsDisplayed()
        compose.onNodeWithTag("premium_badge").assertDoesNotExist()
        compose.onNodeWithTag("premium_zone").assertExists()
        compose.onNodeWithText(app.getString(R.string.premium_showcase_discover)).assertExists()
    }

    @Test fun `the trial keeps the premium zone`() {
        showProfile(PremiumStatus(signedIn = true, trialActive = true, trialUntilMs = Long.MAX_VALUE))
        compose.onNodeWithTag("premium_zone").assertExists()
        compose.onNodeWithTag("premium_badge").assertDoesNotExist()
    }

    @Test fun `a premium account has its badge and no premium zone`() {
        showProfile(PremiumStatus(premium = true, signedIn = true), app.syncCoordinator)
        compose.onNodeWithTag("premium_badge").assertIsDisplayed()
        compose.onNodeWithTag("premium_zone").assertDoesNotExist()
        compose.onNodeWithText(app.getString(R.string.sync_now)).assertExists()
        compose.onNodeWithText(app.getString(R.string.profile_maps_unlimited)).assertExists()
    }

    @Test fun `the dark theme shows the same tab`() {
        showProfile(PremiumStatus(signedIn = true), dark = true)
        compose.onNodeWithTag("premium_zone").assertExists()
    }

    @Test fun `the header tells when premium ends only if it does`() {
        compose.setContent { OtakamTheme { ProfileHeader(jeanne, premium = true, premiumUntilMs = 1_813_000_000_000L, onEditUsername = {}) } }
        compose.onNodeWithTag("profile_premium_until").assertIsDisplayed()
    }

    @Test fun `the sync row offers its premium feature`() {
        showProfile(PremiumStatus(signedIn = true))
        compose.onNodeWithText(app.getString(R.string.profile_sync)).performScrollTo().performClick()
        assertEquals(PremiumFeature.SYNC, gate.offered)
    }

    @Test fun `the maps row and the discover row present premium`() {
        showProfile(PremiumStatus(signedIn = true))
        for (label in listOf(R.string.profile_basemap, R.string.premium_showcase_discover)) {
            compose.onNodeWithText(app.getString(label)).performScrollTo().performClick()
            assertTrue(gate.browsing)
            gate.dismiss()
        }
    }

    @Test fun `the username is only written on the photo`() {
        showProfile(PremiumStatus(signedIn = true))
        compose.onNodeWithText(app.getString(R.string.profile_username)).assertDoesNotExist()
        compose.onAllNodesWithText(jeanne.username).assertCountEquals(1)
    }

    @Test fun `the content of the archive is told behind the info button`() {
        showProfile(PremiumStatus(signedIn = true))
        val archiveContent = app.getString(R.string.profile_export_info)
        compose.onNodeWithText(archiveContent).assertDoesNotExist()
        compose.onNode(hasTestTag("info_tip") and hasContentDescription(archiveContent)).performScrollTo().performClick()
        compose.onNodeWithText(archiveContent).assertIsDisplayed()
    }

    @Test fun `the sign out button signs out`() {
        showProfile(PremiumStatus(signedIn = true))
        compose.onNodeWithTag("profile_sign_out").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccountState.SignedOut, session.state.value)
    }
}
