package com.otakam.app.ui.account

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.account.Account
import com.otakam.app.account.AccountApi
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountStore
import com.otakam.app.account.HttpResponse
import com.otakam.app.account.ProfilePicture
import com.otakam.app.account.ReversibleCipher
import com.otakam.app.account.ScriptedServer
import com.otakam.app.ui.routes.TestOtakamApp
import com.otakam.app.ui.theme.OtakamTheme
import com.otakam.app.ui.tour.SnapshotChangesRule
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * La fenetre du pseudonyme et des images du profil. Sur un petit ecran : sous Robolectric, un champ de texte dans
 * une fenetre ne se stabilise jamais sur un ecran de 412 x 1000 dp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-w320dp-h470dp", application = TestOtakamApp::class)
class ProfileCustomizeUiTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val jeanne = Account(7, "jeanne", "jeanne@example.org", hasPassword = true)
    private val server = ScriptedServer()
    private lateinit var session: AccountSession

    @Before fun setUp() {
        val preferences = app.getSharedPreferences("profile_customize_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        val store = AccountStore(preferences, ReversibleCipher())
        store.saveSession("token", jeanne)
        session = AccountSession(AccountApi("https://otakam.test", "0.52.0", server), store,
            "com.otakam.app.debug:/oauth", Dispatchers.Unconfined, app.profileImageStore)
    }

    private fun showProfile() = compose.setContent {
        OtakamTheme { Column(Modifier.verticalScroll(rememberScrollState())) { AccountProfile(session, jeanne, null) } }
    }

    /** Un aplat rouge, tel que le selecteur de photos l'aurait rendu. */
    private fun pictureFile() = File(app.cacheDir, "chosen.jpg").apply {
        outputStream().use {
            Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
                .compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
    }

    @Test fun `the button of the header opens the username and both pictures`() {
        showProfile()
        compose.onNodeWithTag("profile_customize").performClick()
        for (tag in listOf("profile_preview", "username_field", "profile_avatar_choose", "profile_cover_choose")) {
            compose.onNodeWithTag(tag).assertExists()
        }
        compose.onNodeWithTag("profile_avatar_remove").assertDoesNotExist()
        compose.onNodeWithTag("profile_customize_dialog_confirm").assertIsNotEnabled()
    }

    @Test fun `the avatar is removed only once the server took it`() {
        app.profileImageStore.replace(jeanne.id, ProfilePicture.AVATAR, pictureFile())
        server.offline = true
        showProfile()
        compose.onNodeWithTag("profile_avatar_image").assertExists()
        compose.onNodeWithTag("profile_customize").performClick()
        compose.onNodeWithTag("profile_avatar_remove").performScrollTo().performClick()
        compose.onNodeWithTag("profile_customize_dialog_confirm").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("profile_customize_dialog_error").fetchSemanticsNodes().isNotEmpty() }
        assertNotNull(app.profileImageStore.images.value[jeanne.id]?.avatar)

        server.offline = false
        server.reply = { HttpResponse(200, emptyMap(), """{"id":7,"username":"jeanne","email":"jeanne@example.org"}""") }
        compose.onNodeWithTag("profile_customize_dialog_confirm").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("profile_customize_dialog").fetchSemanticsNodes().isEmpty() }
        assertNull(app.profileImageStore.images.value[jeanne.id]?.avatar)
        compose.onNodeWithTag("profile_avatar_image").assertDoesNotExist()
    }

    @Test fun `a background image is previewed, then saved without the server`() {
        server.offline = true
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                dispatchResult(requestCode, Uri.fromFile(pictureFile()))
            }
        }
        val owner = object : ActivityResultRegistryOwner { override val activityResultRegistry = registry }
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                OtakamTheme { ProfileCustomizeDialog(session, jeanne, onDismiss = {}) }
            }
        }
        compose.onNodeWithTag("profile_cover_choose").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("profile_cover_image").fetchSemanticsNodes().isNotEmpty() }
        assertNull(app.profileImageStore.images.value[jeanne.id]?.cover)
        compose.onNodeWithTag("profile_customize_dialog_confirm").performClick()
        compose.waitUntil(5_000) { app.profileImageStore.images.value[jeanne.id]?.cover != null }
    }
}
