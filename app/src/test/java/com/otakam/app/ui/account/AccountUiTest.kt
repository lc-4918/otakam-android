package com.otakam.app.ui.account

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La fenetre de connexion et la suppression du compte, contre un serveur joue par le test. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class AccountUiTest {

    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val preferences = context.getSharedPreferences("account_ui_test", Context.MODE_PRIVATE)
    private val server = ScriptedServer()
    private val store = AccountStore(preferences, ReversibleCipher())
    private lateinit var session: AccountSession

    private val jeanneJson = """{"id":7,"username":"jeanne","email":"jeanne@example.org","role":"USER","hasPassword":true}"""

    @Before fun setUp() {
        preferences.edit().clear().commit()
        server.reply = { request ->
            when {
                request.url.endsWith("/auth/providers") -> HttpResponse(200, emptyMap(), """["google","apple"]""")
                else -> HttpResponse(500, emptyMap(), "")
            }
        }
        session = AccountSession(AccountApi("https://otakam.test", "0.52.0", server), store,
            "com.otakam.app.debug:/oauth", Dispatchers.Unconfined)
    }

    @Test fun `the dialog offers the providers of the server`() {
        compose.setContent { SignInDialog(session, onDismiss = {}) }
        compose.onNodeWithText(context.getString(R.string.account_continue_with, "Google")).assertExists()
        compose.onNodeWithText(context.getString(R.string.account_continue_with, "Apple")).assertExists()
    }

    @Test fun `the sign-in button waits for both fields`() {
        compose.setContent { SignInDialog(session, onDismiss = {}) }
        compose.onNodeWithTag("sign_in_submit").assertIsNotEnabled()
        compose.onNodeWithTag("sign_in_login").performTextInput("jeanne")
        compose.onNodeWithTag("sign_in_password").performTextInput("secret")
        compose.onNodeWithTag("sign_in_submit").assertIsEnabled()
    }

    @Test fun `a refused sign-in says why and keeps the dialog`() {
        var dismissed = false
        val previous = server.reply
        server.reply = { request ->
            if (request.url.endsWith("/auth/login")) HttpResponse(401, emptyMap(), """{"code":"authentication_failed"}""")
            else previous(request)
        }
        compose.setContent { SignInDialog(session, onDismiss = { dismissed = true }) }
        compose.onNodeWithTag("sign_in_login").performTextInput("jeanne")
        compose.onNodeWithTag("sign_in_password").performTextInput("wrong")
        compose.onNodeWithTag("sign_in_submit").performClick()
        compose.onNodeWithText(context.getString(R.string.account_error_refused)).assertIsDisplayed()
        assertFalse(dismissed)
    }

    @Test fun `a successful sign-in closes the dialog`() {
        var dismissed = false
        val previous = server.reply
        server.reply = { request ->
            if (request.url.endsWith("/auth/login")) HttpResponse(200, mapOf("X-Auth-Token" to "t"), jeanneJson)
            else previous(request)
        }
        compose.setContent { SignInDialog(session, onDismiss = { dismissed = true }) }
        compose.onNodeWithTag("sign_in_login").performTextInput("jeanne")
        compose.onNodeWithTag("sign_in_password").performTextInput("secret")
        compose.onNodeWithTag("sign_in_submit").performClick()
        compose.waitForIdle()
        assertTrue(dismissed)
        assertTrue(session.state.value is AccountState.SignedIn)
    }

    @Test fun `deleting with a wrong password says so, and the right one signs out`() {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org", hasPassword = true))
        val signedIn = AccountSession(AccountApi("https://otakam.test", "0.52.0", server), store,
            "com.otakam.app.debug:/oauth", Dispatchers.Unconfined)
        var answer = HttpResponse(403, emptyMap(), """{"code":"bad_credentials"}""")
        server.reply = { answer }
        compose.setContent {
            AccountProfile(signedIn, Account(7, "jeanne", "jeanne@example.org", hasPassword = true))
        }
        compose.onNodeWithText(context.getString(R.string.profile_delete)).performClick()
        compose.onNodeWithTag("delete_account_confirm").assertIsNotEnabled()
        compose.onNodeWithTag("delete_account_password").performTextInput("wrong")
        compose.onNodeWithTag("delete_account_confirm").performClick()
        compose.onNodeWithText(context.getString(R.string.profile_delete_wrong_password)).assertIsDisplayed()

        answer = HttpResponse(204, emptyMap(), "")
        compose.onNodeWithTag("delete_account_confirm").performClick()
        compose.waitForIdle()
        assertEquals(AccountState.SignedOut, signedIn.state.value)
        compose.onNodeWithTag("delete_account_dialog").assertDoesNotExist()
    }

    @Test fun `an account without password is told it must have signed in recently`() {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org", hasPassword = false))
        compose.setContent { AccountProfile(session, Account(7, "jeanne", "jeanne@example.org", hasPassword = false)) }
        compose.onNodeWithText(context.getString(R.string.profile_delete)).performClick()
        compose.onNodeWithText(context.getString(R.string.profile_delete_no_password)).assertIsDisplayed()
        compose.onNodeWithTag("delete_account_confirm").assertIsEnabled()
    }

    @Test fun `the initial is the first letter or digit of the username`() {
        assertEquals("J", accountInitial(Account(1, "jeanne", "j@example.org")))
        assertEquals("4", accountInitial(Account(1, "_42", "j@example.org")))
        assertEquals("?", accountInitial(Account(1, "", "j@example.org")))
    }
}
