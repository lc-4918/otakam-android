package com.otakam.app.feedback

import android.app.Application
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.otakam.app.BuildConfig
import com.otakam.app.OtakamApp
import com.otakam.app.account.ApiResult
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.data.sync.AndroidPhotoCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class FeedbackError { OFFLINE, TOO_MANY, FAILED, UNREADABLE_IMAGE }

/** Une capture reduite, prete a l'envoi. Comparee par identite : deux captures pareilles restent deux captures. */
class FeedbackScreenshot(val jpeg: ByteArray)

data class FeedbackState(
    val kind: FeedbackKind = FeedbackKind.BUG,
    val title: String = "",
    val description: String = "",
    val screenshots: List<FeedbackScreenshot> = emptyList(),
    val sending: Boolean = false,
    val error: FeedbackError? = null,
    val published: PublishedFeedback? = null,
) {
    val canSend: Boolean get() = !sending && title.isNotBlank() && description.isNotBlank()
}

/**
 * Le formulaire "Bug ou suggestion". Dans un ViewModel : une rotation ne perd ni le texte ni la reponse d'un
 * envoi en cours, qu'on referait sinon en double. Un brouillon ferme sans l'envoyer se retrouve de meme.
 */
class FeedbackViewModel(app: Application) : AndroidViewModel(app) {
    private val mutableState = MutableStateFlow(FeedbackState())
    val state = mutableState.asStateFlow()

    fun setKind(kind: FeedbackKind) = mutableState.update { it.copy(kind = kind) }
    fun setTitle(title: String) = mutableState.update { it.copy(title = title.take(MAX_TITLE)) }
    fun setDescription(text: String) = mutableState.update { it.copy(description = text.take(MAX_DESCRIPTION)) }
    fun removeScreenshot(screenshot: FeedbackScreenshot) =
        mutableState.update { it.copy(screenshots = it.screenshots - screenshot) }

    /** Reduit les images choisies et les joint, dans la limite de [MAX_SCREENSHOTS]. */
    fun addScreenshots(uris: List<Uri>) {
        viewModelScope.launch {
            uris.take(MAX_SCREENSHOTS - state.value.screenshots.size).forEach { uri ->
                val jpeg = withContext(Dispatchers.IO) { reduce(uri) }
                mutableState.update {
                    when {
                        jpeg == null -> it.copy(error = FeedbackError.UNREADABLE_IMAGE)
                        it.screenshots.size >= MAX_SCREENSHOTS -> it
                        else -> it.copy(screenshots = it.screenshots + FeedbackScreenshot(jpeg), error = null)
                    }
                }
            }
        }
    }

    /** @param theme le theme affiche, tel que l'issue le dira (cf. [feedbackTheme]) */
    fun send(theme: String, settings: SettingsEntity) {
        val draft = state.value
        if (!draft.canSend) return
        mutableState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                getApplication<OtakamApp>().feedbackApi.send(messageOf(draft, theme, settings))
            }
            mutableState.update {
                when (result) {
                    is ApiResult.Success -> FeedbackState(published = result.value)
                    is ApiResult.Offline -> it.copy(sending = false, error = FeedbackError.OFFLINE)
                    is ApiResult.Refused -> it.copy(sending = false,
                        error = if (result.status == 429) FeedbackError.TOO_MANY else FeedbackError.FAILED)
                }
            }
        }
    }

    /** L'envoi confirme est lu : la prochaine ouverture montre un formulaire vide. */
    fun acknowledge() { mutableState.value = FeedbackState() }

    private fun messageOf(draft: FeedbackState, theme: String, settings: SettingsEntity) = FeedbackMessage(
        kind = draft.kind,
        title = draft.title.trim(),
        description = draft.description.trim(),
        screenshots = draft.screenshots.map { Base64.encodeToString(it.jpeg, Base64.NO_WRAP) },
        appVersion = BuildConfig.VERSION_NAME,
        system = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        device = "${Build.MANUFACTURER} ${Build.MODEL}",
        language = java.util.Locale.getDefault().language,
        theme = theme,
        settings = if (draft.kind == FeedbackKind.BUG) FeedbackSettings.of(settings) else null,
    )

    /** La reduction lit un fichier : l'image choisie passe par le cache, le temps de la lire. */
    private fun reduce(uri: Uri): ByteArray? {
        val context = getApplication<Application>()
        val copy = File.createTempFile("feedback", null, context.cacheDir)
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source -> copy.outputStream().use { source.copyTo(it) } }
            AndroidPhotoCompressor.compress(copy)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } finally {
            copy.delete()
        }
    }

    companion object {
        /** Les memes limites que le serveur (cf. FeedbackService). */
        const val MAX_TITLE = 120
        const val MAX_DESCRIPTION = 5000
        const val MAX_SCREENSHOTS = 4
    }
}
