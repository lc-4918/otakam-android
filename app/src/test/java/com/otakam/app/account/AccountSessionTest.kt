package com.otakam.app.account

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.net.URI

/** Un chiffrement reversible, pour les tests : Robolectric n'a pas de Keystore Android. */
class ReversibleCipher : TokenCipher {
    override fun encrypt(plain: String) = "enc:" + plain.reversed()
    override fun decrypt(encrypted: String) = if (encrypted.startsWith("enc:")) encrypted.removePrefix("enc:").reversed() else null
}

/** Un serveur joue par le test : il note les requetes et rend la reponse preparee. */
class ScriptedServer : HttpTransport {
    data class Request(val method: String, val url: String, val headers: Map<String, String>, val body: String?)

    val requests = mutableListOf<Request>()
    var reply: (Request) -> HttpResponse = { HttpResponse(500, emptyMap(), "") }
    var offline = false

    override fun send(method: String, url: String, headers: Map<String, String>, body: ByteArray?): HttpResponse {
        if (offline) throw IOException("no network")
        val request = Request(method, url, headers, body?.toString(Charsets.UTF_8))
        requests += request
        return reply(request)
    }
}

@RunWith(RobolectricTestRunner::class)
class AccountSessionTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val preferences = context.getSharedPreferences("account_test", Context.MODE_PRIVATE)
    private val server = ScriptedServer()
    private val store = AccountStore(preferences, ReversibleCipher())

    private fun session() = AccountSession(AccountApi("https://otakam.test", "0.52.0", server), store,
        "com.otakam.app.debug:/oauth", Dispatchers.Unconfined)

    private val jeanne = """{"id":7,"username":"jeanne","email":"jeanne@example.org","role":"USER",""" +
        """"emailVerified":true,"disabled":false,"hasPassword":false,"createdAt":"2026-12-14T10:00:00Z"}"""

    private fun ok(body: String, token: String? = null) =
        HttpResponse(200, if (token == null) emptyMap() else mapOf("X-Auth-Token" to token), body)

    private fun problem(status: Int, code: String) = HttpResponse(status, emptyMap(), """{"status":$status,"code":"$code"}""")

    @Before fun clear() {
        preferences.edit().clear().commit()
    }

    @Test fun `a password sign-in keeps the session encrypted and sends the app version`() = runBlocking {
        server.reply = { ok(jeanne, token = "session-1") }
        val session = session()

        assertEquals(SignInOutcome.SUCCESS, session.signIn(" jeanne ", "secret & long"))

        val request = server.requests.single()
        assertEquals("https://otakam.test/api/v1/auth/login", request.url)
        assertEquals("login=jeanne&password=secret+%26+long", request.body)
        assertEquals("0.52.0", request.headers["X-Otakam-App-Version"])
        assertEquals(AccountState.SignedIn(Account(7, "jeanne", "jeanne@example.org", "USER", false)), session.state.value)
        assertFalse(preferences.all.values.any { it == "session-1" })
        assertEquals("session-1", store.session()?.first)
    }

    @Test fun `a refused sign-in stays signed out`() = runBlocking {
        server.reply = { problem(401, "authentication_failed") }
        val session = session()
        assertEquals(SignInOutcome.REFUSED, session.signIn("jeanne", "wrong"))
        assertEquals(AccountState.SignedOut, session.state.value)
    }

    @Test fun `no network and an outdated app are told apart`() = runBlocking {
        server.offline = true
        assertEquals(SignInOutcome.OFFLINE, session().signIn("jeanne", "secret"))
        server.offline = false
        server.reply = { problem(426, "app_update_required") }
        assertEquals(SignInOutcome.UPDATE_REQUIRED, session().signIn("jeanne", "secret"))
    }

    @Test fun `a browser sign-in sends the challenge and exchanges the code with its secret`() = runBlocking {
        val session = session()
        val url = session.beginExternalSignIn("google")
        val query = URI(url).rawQuery.split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
        assertTrue(url.startsWith("https://otakam.test/api/auth/app/google?"))
        assertEquals("com.otakam.app.debug%3A%2Foauth", query["redirect_uri"])

        server.reply = { ok(jeanne, token = "session-2") }
        assertEquals(SignInOutcome.SUCCESS, session.completeExternalSignIn("com.otakam.app.debug:/oauth?code=abc"))

        val exchange = server.requests.single()
        assertEquals("https://otakam.test/api/v1/auth/app/exchange", exchange.url)
        val verifier = Regex("\"verifier\":\"([^\"]+)\"").find(exchange.body!!)!!.groupValues[1]
        assertEquals(query["challenge"], Pkce.challengeOf(verifier))
        assertTrue(exchange.body!!.contains("\"code\":\"abc\""))
        assertEquals("session-2", store.session()?.first)
    }

    @Test fun `a browser return with an error or without a pending sign-in fails`() = runBlocking {
        val session = session()
        session.beginExternalSignIn("google")
        assertEquals(SignInOutcome.EXTERNAL_FAILED, session.completeExternalSignIn("com.otakam.app.debug:/oauth?error=external"))
        // Le secret a ete consomme : un second retour ne trouve plus rien a echanger.
        assertEquals(SignInOutcome.EXTERNAL_FAILED, session.completeExternalSignIn("com.otakam.app.debug:/oauth?code=abc"))
        assertTrue(server.requests.isEmpty())
    }

    @Test fun `only our own return address is recognised`() {
        val session = session()
        assertTrue(session.isExternalReturn("com.otakam.app.debug:/oauth?code=abc"))
        assertFalse(session.isExternalReturn("com.otakam.app:/oauth?code=abc"))
        assertFalse(session.isExternalReturn("https://otakam.com/oauth?code=abc"))
    }

    @Test fun `an expired session signs out on refresh`() = runBlocking {
        store.saveSession("old", Account(7, "jeanne", "jeanne@example.org"))
        server.reply = { problem(401, "session_expired") }
        val session = session()
        assertTrue(session.state.value is AccountState.SignedIn)
        session.refresh()
        assertEquals(AccountState.SignedOut, session.state.value)
        assertNull(store.session())
    }

    @Test fun `a refresh offline keeps the session`() = runBlocking {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org"))
        server.offline = true
        val session = session()
        session.refresh()
        assertTrue(session.state.value is AccountState.SignedIn)
    }

    @Test fun `signing out forgets the session even offline`() = runBlocking {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org"))
        server.offline = true
        val session = session()
        session.signOut()
        assertEquals(AccountState.SignedOut, session.state.value)
        assertNull(store.session())
    }

    @Test fun `deleting the account tells a wrong password and a stale sign-in apart`() = runBlocking {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org"))
        val session = session()
        server.reply = { problem(403, "bad_credentials") }
        assertEquals(DeletionOutcome.WRONG_PASSWORD, session.deleteAccount("wrong"))
        server.reply = { problem(403, "recent_sign_in_required") }
        assertEquals(DeletionOutcome.RECENT_SIGN_IN_REQUIRED, session.deleteAccount(null))
        assertEquals("{}", server.requests.last().body)

        server.reply = { HttpResponse(204, emptyMap(), "") }
        assertEquals(DeletionOutcome.DELETED, session.deleteAccount("right"))
        assertEquals("DELETE", server.requests.last().method)
        assertEquals("token", server.requests.last().headers["X-Auth-Token"])
        assertEquals(AccountState.SignedOut, session.state.value)
    }

    private val profileImages = ProfileImageStore(java.io.File(context.cacheDir, "profile_images_test").apply { deleteRecursively() })

    /** Le SHA-256 de "photo", comme le serveur le rend. */
    private val photoSha256 = java.security.MessageDigest.getInstance("SHA-256").digest("photo".toByteArray())
        .joinToString("") { "%02x".format(it) }

    private fun jeanneWith(avatar: String?) = Account(7, "jeanne", "jeanne@example.org", avatar = avatar)

    /** Une session qui garde les images ; [download] : la photo que rend le serveur, null hors ligne. */
    private fun sessionWithImages(avatar: String?, download: String? = null): AccountSession {
        store.saveSession("token", jeanneWith(avatar))
        val downloads = DownloadTransport { _, _, openSink ->
            val content = download ?: throw IOException("no network")
            DownloadResponse(200, ByteArray(0), copyToSink(content.byteInputStream(), openSink))
        }
        return AccountSession(AccountApi("https://otakam.test", "0.52.0", server, downloads), store,
            "com.otakam.app.debug:/oauth", Dispatchers.Unconfined, profileImages)
    }

    private fun localAvatar() = profileImages.images.value[7]?.avatar?.readText()
    private fun photoFile() = java.io.File(context.cacheDir, "photo.jpg").apply { writeText("photo") }

    @Test fun `only a deleted account loses its images, not a signed out one`() = runBlocking {
        profileImages.replace(7, ProfilePicture.COVER, photoFile())
        server.reply = { problem(403, "bad_credentials") }
        sessionWithImages(null).deleteAccount("wrong")
        server.reply = { HttpResponse(204, emptyMap(), "") }
        sessionWithImages(null).signOut()
        assertEquals("photo", profileImages.images.value[7]?.cover?.readText())
        sessionWithImages(null).deleteAccount("right")
        assertNull(profileImages.images.value[7])
    }

    @Test fun `the avatar goes to the server, then stays on the phone`() = runBlocking {
        val session = sessionWithImages(null)
        server.reply = { ok(jeanne.dropLast(1) + ""","avatar":"$photoSha256"}""") }
        assertEquals(AccountChangeOutcome.DONE, session.changeAvatar(photoFile()))
        val request = server.requests.last()
        assertEquals("PUT https://otakam.test/api/v1/me/avatar", "${request.method} ${request.url}")
        assertEquals("image/jpeg", request.headers["Content-Type"])
        assertEquals("photo", request.body)
        assertEquals("photo", localAvatar())
        assertEquals(photoSha256, (session.state.value as AccountState.SignedIn).account.avatar)

        server.reply = { ok(jeanne) }
        assertEquals(AccountChangeOutcome.DONE, session.changeAvatar(null))
        assertEquals("DELETE", server.requests.last().method)
        assertNull(localAvatar())
    }

    @Test fun `an avatar changed on the site is known once the account is read again`() = runBlocking {
        val session = sessionWithImages(null, download = "photo")
        server.reply = { ok(jeanne.dropLast(1) + ""","avatar":"$photoSha256"}""") }
        session.refresh()
        session.syncAvatar()
        assertEquals("photo", localAvatar())
    }

    @Test fun `an avatar the server did not take changes nothing on the phone`() = runBlocking {
        server.offline = true
        assertEquals(AccountChangeOutcome.OFFLINE, sessionWithImages(null).changeAvatar(photoFile()))
        assertNull(localAvatar())
    }

    @Test fun `the avatar of the account comes to a new phone and leaves with its removal`() = runBlocking {
        sessionWithImages(photoSha256, download = null).syncAvatar()
        assertNull(localAvatar())
        sessionWithImages(photoSha256, download = "truncated").syncAvatar()
        assertNull(localAvatar())
        sessionWithImages(photoSha256, download = "photo").syncAvatar()
        assertEquals("photo", localAvatar())
        // Deja a jour : rien a telecharger, meme hors ligne.
        sessionWithImages(photoSha256, download = null).syncAvatar()
        assertEquals("photo", localAvatar())
        sessionWithImages(null).syncAvatar()
        assertNull(localAvatar())
    }

    @Test fun `a session that no longer decrypts is forgotten`() {
        store.saveSession("token", Account(7, "jeanne", "jeanne@example.org"))
        preferences.edit().putString("session_token", "garbage").commit()
        assertNull(store.session())
        assertEquals(AccountState.SignedOut, session().state.value)
    }

    @Test fun `a pending secret serves once and not when too old`() {
        store.savePendingVerifier("secret")
        assertEquals("secret", store.takePendingVerifier())
        assertNull(store.takePendingVerifier())

        store.savePendingVerifier("secret")
        assertNull(store.takePendingVerifier(now = System.currentTimeMillis() + 11 * 60 * 1000L))
    }

    @Test fun `the challenge is the base64url sha-256 of the verifier`() {
        // Meme valeur que le test du serveur (AppExternalLoginTests), calculee a part avec python3 et hashlib.
        assertEquals("4TuZ1MLVxYG6O6KBiTcgfVKZPW6-ReehFT2gS82fr4g", Pkce.challengeOf("dBjftJeZ4CK-W6Kr6SFZiqbBydDkHYv7xVJTPlbpqh0"))
        val verifier = Pkce.newVerifier()
        assertEquals(43, verifier.length)
        assertNotNull(Regex("[A-Za-z0-9_-]{43}").matchEntire(verifier))
    }
}
