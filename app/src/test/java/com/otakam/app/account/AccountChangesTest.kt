package com.otakam.app.account

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Les changements du compte depuis l'application : pseudonyme, adresse, mot de passe, archive. */
@RunWith(RobolectricTestRunner::class)
class AccountChangesTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val preferences = context.getSharedPreferences("account_changes_test", Context.MODE_PRIVATE)
    private val server = ScriptedServer()
    private val store = AccountStore(preferences, ReversibleCipher())
    private val jeanne = Account(7, "jeanne", "jeanne@example.org", hasPassword = true)

    /** Le serveur de l'archive : il note la derniere requete et rend [downloadReply] (statut, corps). */
    private var downloadReply: () -> Pair<Int, ByteArray> = { 500 to ByteArray(0) }
    private var downloadHeaders: Map<String, String>? = null
    private var downloadUrl: String? = null
    private val downloadTransport = DownloadTransport { url, headers, openSink ->
        downloadUrl = url
        downloadHeaders = headers
        val (status, body) = downloadReply()
        if (status in 200..299) DownloadResponse(status, ByteArray(0), copyToSink(body.inputStream(), openSink))
        else DownloadResponse(status, body, 0)
    }

    private fun session() = AccountSession(AccountApi("https://otakam.test", "0.52.0", server, downloadTransport), store,
        "com.otakam.app.debug:/oauth", Dispatchers.Unconfined)

    private fun problem(status: Int, code: String) = HttpResponse(status, emptyMap(), """{"status":$status,"code":"$code"}""")

    @Before fun signIn() {
        preferences.edit().clear().commit()
        store.saveSession("token-1", jeanne)
    }

    @Test fun `a new username is sent with the session and replaces the one on the phone`() = runBlocking {
        server.reply = { HttpResponse(200, emptyMap(), """{"id":7,"username":"jeanne.r","email":"jeanne@example.org","role":"USER","hasPassword":true}""") }
        val session = session()

        assertEquals(AccountChangeOutcome.DONE, session.changeUsername(" jeanne.r "))

        val request = server.requests.single()
        assertEquals("PUT", request.method)
        assertEquals("https://otakam.test/api/v1/me/username", request.url)
        assertEquals("""{"username":"jeanne.r"}""", request.body)
        assertEquals("token-1", request.headers["X-Auth-Token"])
        assertEquals("jeanne.r", (session.state.value as AccountState.SignedIn).account.username)
        assertEquals("jeanne.r", store.session()?.second?.username)
    }

    @Test fun `a username already taken keeps the old one`() = runBlocking {
        server.reply = { problem(409, "username_taken") }
        val session = session()
        assertEquals(AccountChangeOutcome.USERNAME_TAKEN, session.changeUsername("paul"))
        assertEquals("jeanne", (session.state.value as AccountState.SignedIn).account.username)
    }

    @Test fun `a new address is only requested, the account keeps its address`() = runBlocking {
        server.reply = { HttpResponse(202, emptyMap(), "") }
        val session = session()

        assertEquals(AccountChangeOutcome.DONE, session.changeEmail(" new@example.org "))

        val request = server.requests.single()
        assertEquals("https://otakam.test/api/v1/me/email", request.url)
        assertEquals("""{"email":"new@example.org"}""", request.body)
        assertEquals("jeanne@example.org", (session.state.value as AccountState.SignedIn).account.email)
    }

    @Test fun `a password change sends both passwords and tells a wrong current one`() = runBlocking {
        server.reply = { problem(403, "bad_credentials") }
        val session = session()

        assertEquals(AccountChangeOutcome.WRONG_PASSWORD, session.changePassword("old \"one\"", "a new long one"))

        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("https://otakam.test/api/v1/me/password", request.url)
        assertEquals("""{"currentPassword":"old \"one\"","newPassword":"a new long one"}""", request.body)

        server.reply = { HttpResponse(204, emptyMap(), "") }
        assertEquals(AccountChangeOutcome.DONE, session.changePassword("old", "a new long one"))
        assertTrue(session.state.value is AccountState.SignedIn)
    }

    @Test fun `refusals are told apart`() = runBlocking {
        val session = session()
        server.reply = { problem(400, "password_too_short") }
        assertEquals(AccountChangeOutcome.PASSWORD_TOO_SHORT, session.changePassword("old", "short"))
        server.reply = { problem(429, "too_many_requests") }
        assertEquals(AccountChangeOutcome.TOO_MANY_REQUESTS, session.changeEmail("new@example.org"))
        server.reply = { HttpResponse(400, emptyMap(), """{"status":400}""") }
        assertEquals(AccountChangeOutcome.INVALID, session.changeUsername("x"))
        server.reply = { HttpResponse(426, emptyMap(), "") }
        assertEquals(AccountChangeOutcome.UPDATE_REQUIRED, session.changeUsername("jeanne2"))
        server.reply = { HttpResponse(500, emptyMap(), "") }
        assertEquals(AccountChangeOutcome.FAILED, session.changeUsername("jeanne2"))
        server.offline = true
        assertEquals(AccountChangeOutcome.OFFLINE, session.changeUsername("jeanne2"))
        assertTrue(session.state.value is AccountState.SignedIn)
    }

    @Test fun `an expired session signs the phone out`() = runBlocking {
        server.reply = { HttpResponse(401, emptyMap(), "") }
        val session = session()
        assertEquals(AccountChangeOutcome.SIGNED_OUT, session.changeEmail("new@example.org"))
        assertEquals(AccountState.SignedOut, session.state.value)
        assertNull(store.session())
    }

    @Test fun `signed out, nothing is sent`() = runBlocking {
        store.clearSession()
        val session = session()
        assertEquals(AccountChangeOutcome.SIGNED_OUT, session.changeUsername("jeanne2"))
        assertEquals(AccountChangeOutcome.SIGNED_OUT, session.sendPasswordLink())
        assertTrue(session.exportData { ByteArrayOutputStream() } == DataExport.Failed(AccountChangeOutcome.SIGNED_OUT))
        assertTrue(server.requests.isEmpty())
    }

    @Test fun `the password link goes to the address of the account, without the session`() = runBlocking {
        server.reply = { HttpResponse(202, emptyMap(), "") }

        assertEquals(AccountChangeOutcome.DONE, session().sendPasswordLink())

        val request = server.requests.single()
        assertEquals("https://otakam.test/api/v1/auth/forgot-password", request.url)
        assertEquals("""{"email":"jeanne@example.org"}""", request.body)
        assertFalse(request.headers.containsKey("X-Auth-Token"))
    }

    @Test fun `the archive goes straight into the file, with the session`() = runBlocking {
        val zip = ByteArray(300_000) { (it % 251).toByte() }
        downloadReply = { 200 to zip }
        val file = ByteArrayOutputStream()

        val export = session().exportData { file }

        assertEquals(DataExport.Saved(zip.size.toLong()), export)
        assertArrayEquals(zip, file.toByteArray())
        assertEquals("https://otakam.test/api/v1/me/export", downloadUrl)
        assertEquals("token-1", downloadHeaders?.get("X-Auth-Token"))
        assertEquals("0.52.0", downloadHeaders?.get("X-Otakam-App-Version"))
    }

    @Test fun `a refusal never opens the file`() = runBlocking {
        downloadReply = { 429 to """{"code":"too_many_requests"}""".toByteArray() }
        var opened = false
        assertEquals(DataExport.Failed(AccountChangeOutcome.TOO_MANY_REQUESTS),
            session().exportData { opened = true; ByteArrayOutputStream() })
        assertFalse(opened)
    }

    @Test fun `a full disk is told apart from the network`() = runBlocking {
        downloadReply = { 200 to ByteArray(10) }
        val fullDisk = object : java.io.OutputStream() {
            override fun write(byte: Int) = throw IOException("no space left")
            override fun write(bytes: ByteArray, offset: Int, length: Int) = throw IOException("no space left")
        }
        assertEquals(DataExport.WriteFailed, session().exportData { fullDisk })
        assertEquals(DataExport.WriteFailed, session().exportData { throw IOException("cannot open") })
    }

    @Test fun `an archive asked twice in the hour is refused, and offline says so`() = runBlocking {
        downloadReply = { 429 to """{"code":"too_many_requests"}""".toByteArray() }
        assertEquals(DataExport.Failed(AccountChangeOutcome.TOO_MANY_REQUESTS), session().exportData { ByteArrayOutputStream() })
        downloadReply = { throw IOException("no network") }
        assertEquals(DataExport.Failed(AccountChangeOutcome.OFFLINE), session().exportData { ByteArrayOutputStream() })
    }

    @Test fun `the rules follow the server`() {
        assertTrue(AccountRules.isValidUsername("Jeanne_R.42-x"))
        assertTrue(AccountRules.isValidUsername("Élise"))
        assertFalse(AccountRules.isValidUsername("jo"))
        assertFalse(AccountRules.isValidUsername("jeanne r"))
        assertFalse(AccountRules.isValidUsername("a".repeat(41)))
        assertTrue(AccountRules.isPlausibleEmail(" jeanne@example.org "))
        assertFalse(AccountRules.isPlausibleEmail("jeanne"))
        assertFalse(AccountRules.isPlausibleEmail("@example.org"))
        assertFalse(AccountRules.isPlausibleEmail("jeanne @example.org"))
        assertTrue(AccountRules.isValidNewPassword("0123456789"))
        assertFalse(AccountRules.isValidNewPassword("012345678"))
        assertFalse(AccountRules.isValidNewPassword("a".repeat(129)))
    }

    @Test fun `the trial starts on the server and the returned account opens it on the phone`() = runBlocking {
        server.reply = {
            HttpResponse(200, emptyMap(), """{"id":7,"username":"jeanne","email":"jeanne@example.org","trialAvailable":false,"trialUntil":"2026-12-22T10:00:00Z"}""")
        }
        val session = session()

        assertEquals(TrialOutcome.STARTED, session.startTrial())

        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("https://otakam.test/api/v1/me/trial", request.url)
        assertEquals("token-1", request.headers["X-Auth-Token"])
        val account = (session.state.value as AccountState.SignedIn).account
        assertFalse(account.trialAvailable)
        assertEquals("2026-12-22T10:00:00Z", account.trialUntil)
        assertEquals("2026-12-22T10:00:00Z", store.session()?.second?.trialUntil)
    }

    @Test fun `a trial already used elsewhere rereads the account`() = runBlocking {
        server.reply = { request ->
            if (request.method == "POST") problem(409, "trial_used")
            else HttpResponse(200, emptyMap(), """{"id":7,"username":"jeanne","email":"jeanne@example.org","trialAvailable":false,"trialUntil":"2026-12-01T10:00:00Z"}""")
        }
        val session = session()

        assertEquals(TrialOutcome.ALREADY_USED, session.startTrial())

        assertEquals(listOf("POST", "GET"), server.requests.map { it.method })
        assertEquals("2026-12-01T10:00:00Z", (session.state.value as AccountState.SignedIn).account.trialUntil)
    }

    @Test fun `without network the trial does not start`() = runBlocking {
        server.offline = true
        assertEquals(TrialOutcome.OFFLINE, session().startTrial())
    }
}
