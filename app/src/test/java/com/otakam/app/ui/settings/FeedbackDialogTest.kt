package com.otakam.app.ui.settings

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.account.HttpResponse
import com.otakam.app.account.HttpTransport
import com.otakam.app.feedback.FeedbackViewModel
import com.otakam.app.ui.routes.TestOtakamApp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Le formulaire "Bug ou suggestion", de la saisie a la confirmation. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w411dp-h891dp", application = TestOtakamApp::class)
class FeedbackDialogTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val viewModel by lazy { ViewModelProvider(compose.activity)[FeedbackViewModel::class.java] }

    private fun open() {
        compose.setContent { MaterialTheme { ProvideSettingsPalette(false) { FeedbackDialog(onDismiss = {}) } } }
    }

    private fun fill() {
        compose.onNodeWithTag(FeedbackTags.Send).assertIsNotEnabled()
        compose.onNodeWithTag(FeedbackTags.Title).performTextInput("Carte blanche")
        compose.onNodeWithTag(FeedbackTags.Send).assertIsNotEnabled()
        compose.onNodeWithTag(FeedbackTags.Description).performTextInput("Elle reste blanche.")
        compose.onNodeWithTag(FeedbackTags.Send).assertIsEnabled()
    }

    private fun waitForTag(tag: String) =
        compose.waitUntil(5_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun image(): Uri {
        val file = File.createTempFile("capture", ".png", app.cacheDir)
        file.outputStream().use {
            Bitmap.createBitmap(20, 40, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return Uri.fromFile(file)
    }

    @Test fun `un message rempli part avec ses captures et montre l'issue`() {
        var screenshotCount = -1
        app.feedbackTransport = HttpTransport { _, _, _, body ->
            screenshotCount = Json.parseToJsonElement(body!!.toString(Charsets.UTF_8)).jsonObject["screenshots"]!!.jsonArray.size
            HttpResponse(201, emptyMap(), """{"number":7,"url":"https://github.test/7"}""")
        }
        open()
        fill()
        // Cinq images choisies : quatre au plus.
        compose.runOnUiThread { viewModel.addScreenshots(List(5) { image() }) }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag(FeedbackTags.Screenshot).fetchSemanticsNodes().size == FeedbackViewModel.MAX_SCREENSHOTS
        }
        compose.onAllNodesWithTag(FeedbackTags.AddScreenshots).assertCountEquals(0)
        compose.onAllNodesWithTag(FeedbackTags.RemoveScreenshot).onFirst().performClick()
        compose.onAllNodesWithTag(FeedbackTags.Screenshot).assertCountEquals(3)

        compose.onNodeWithTag(FeedbackTags.Send).performClick()
        waitForTag(FeedbackTags.Open)
        compose.onNodeWithTag(FeedbackTags.Open).assertIsDisplayed()
        assertEquals(3, screenshotCount)
    }

    @Test fun `sans reseau le message reste dans le formulaire`() {
        open()
        fill()
        compose.onNodeWithTag(FeedbackTags.Send).performClick()
        waitForTag(FeedbackTags.Error)
        compose.onNodeWithTag(FeedbackTags.Error).assertTextEquals(app.getString(R.string.feedback_error_offline))
        compose.onNodeWithTag(FeedbackTags.Title).assertTextContains("Carte blanche")
        compose.onNodeWithTag(FeedbackTags.Send).assertIsEnabled()
    }

    @Test fun `trop d'envois se dit autrement qu'une panne`() {
        app.feedbackTransport = HttpTransport { _, _, _, _ -> HttpResponse(429, emptyMap(), "{}") }
        open()
        fill()
        compose.onNodeWithTag(FeedbackTags.Send).performClick()
        waitForTag(FeedbackTags.Error)
        compose.onNodeWithTag(FeedbackTags.Error).assertTextEquals(app.getString(R.string.feedback_error_too_many))
    }
}
