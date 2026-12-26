package com.otakam.app.ui.account

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountChangeOutcome
import com.otakam.app.account.AccountRules
import com.otakam.app.account.AccountSession
import com.otakam.app.account.ProfileImageStore
import com.otakam.app.account.ProfileImages
import com.otakam.app.account.ProfilePicture
import com.otakam.app.data.sync.AndroidPhotoCompressor
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/** Les images du profil gardees par l'application, ou null hors d'elle (tests d'ecran isoles). */
@Composable
internal fun rememberProfileImageStore(): ProfileImageStore? {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as? OtakamApp)?.profileImageStore }
}

@Composable
internal fun rememberProfileImages(account: Account): ProfileImages =
    rememberProfileImageStore()?.images?.collectAsState()?.value?.get(account.id) ?: ProfileImages()

/**
 * Le choix en cours pour une image, en texte pour survivre a une rotation : null ne change rien, vide revient a
 * l'image de l'application, sinon le chemin de la copie reduite, en attente dans le cache.
 */
private const val REMOVED_PICTURE = ""

private fun shownPicture(pendingPicture: String?, savedPicture: File?): File? = when (pendingPicture) {
    null -> savedPicture
    REMOVED_PICTURE -> null
    else -> File(pendingPicture)
}

/**
 * Le pseudonyme, la photo de profil et l'image de fond dans une seule fenetre, avec leur apercu (demande de Luc,
 * 2026-12-26). Rien ne change avant Enregistrer. Le pseudonyme et la photo de profil partent au serveur, l'image de
 * fond reste sur le telephone : sans reseau, elle seule peut changer.
 */
@Composable
internal fun ProfileCustomizeDialog(
    session: AccountSession, account: Account, onDismiss: () -> Unit,
    imageStore: ProfileImageStore? = rememberProfileImageStore(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedImages = imageStore?.images?.collectAsState()?.value?.get(account.id) ?: ProfileImages()
    var username by rememberSaveable { mutableStateOf(account.username) }
    var pendingAvatar by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCover by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }

    fun importPicture(uri: Uri?, picture: ProfilePicture, onReady: (String) -> Unit) {
        if (uri == null) return
        busy = true
        error = null
        scope.launch {
            val draft = preparePicture(context, uri, picture)
            if (draft == null) error = R.string.feedback_error_image else onReady(draft.path)
            busy = false
        }
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        importPicture(uri, ProfilePicture.AVATAR) { pendingAvatar = it }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        importPicture(uri, ProfilePicture.COVER) { pendingCover = it }
    }
    val imageOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

    val close = {
        discardDrafts(context)
        onDismiss()
    }
    val usernameChanged = username.trim() != account.username
    val shownImages = ProfileImages(
        avatar = shownPicture(pendingAvatar, savedImages.avatar), cover = shownPicture(pendingCover, savedImages.cover),
    )
    AccountEditDialog(
        title = stringResource(R.string.profile_customize_title), testTag = "profile_customize_dialog", busy = busy,
        error = error, notice = null, confirmLabel = stringResource(R.string.action_save),
        confirmEnabled = (usernameChanged || pendingAvatar != null || pendingCover != null) &&
            (!usernameChanged || AccountRules.isValidUsername(username)),
        onConfirm = {
            busy = true
            scope.launch {
                error = try {
                    // Ce que le serveur peut refuser d'abord ; ce qui est passe n'est pas renvoye a l'essai suivant.
                    var outcome = if (usernameChanged) session.changeUsername(username) else AccountChangeOutcome.DONE
                    if (outcome == AccountChangeOutcome.DONE && pendingAvatar != null) {
                        outcome = session.changeAvatar(shownPicture(pendingAvatar, savedPicture = null))
                        if (outcome == AccountChangeOutcome.DONE) pendingAvatar = null
                    }
                    if (outcome == AccountChangeOutcome.DONE && imageStore != null) saveCover(imageStore, account.id, pendingCover)
                    if (outcome == AccountChangeOutcome.DONE) null else changeErrorText(outcome)
                } catch (_: IOException) {
                    R.string.profile_picture_save_failed
                }
                if (error == null) close()
                busy = false
            }
        },
        onDismiss = close,
    ) {
        ProfilePreview(account.copy(username = username.trim()), shownImages)
        AccountTextField(username, { username = it; error = null }, stringResource(R.string.profile_username),
            "username_field", enabled = !busy, supporting = stringResource(R.string.profile_username_hint))
        if (imageStore != null) {
            PictureChoice(
                label = stringResource(R.string.profile_avatar), testTag = "profile_avatar", enabled = !busy,
                removable = shownImages.avatar != null, onChoose = { avatarPicker.launch(imageOnly) },
                onRemove = { pendingAvatar = if (savedImages.avatar == null) null else REMOVED_PICTURE },
            )
            PictureChoice(
                label = stringResource(R.string.profile_cover), testTag = "profile_cover", enabled = !busy,
                removable = shownImages.cover != null, onChoose = { coverPicker.launch(imageOnly) },
                onRemove = { pendingCover = if (savedImages.cover == null) null else REMOVED_PICTURE },
            )
            Text(stringResource(R.string.profile_pictures_scope), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** L'en-tete en petit, tel qu'il sera. */
@Composable
private fun ProfilePreview(account: Account, images: ProfileImages) {
    Box(Modifier.fillMaxWidth().height(120.dp).clip(MaterialTheme.shapes.medium).testTag("profile_preview"),
        contentAlignment = Alignment.BottomStart) {
        ProfileCover(images.cover, Modifier.matchParentSize())
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileAvatar(account, images.avatar)
            Text(account.username, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge.copy(shadow = PhotoTextShadow))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PictureChoice(
    label: String, testTag: String, enabled: Boolean, removable: Boolean, onChoose: () -> Unit, onRemove: () -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onChoose, enabled = enabled, colors = secondaryButtonColors(),
                border = secondaryButtonBorder(), modifier = Modifier.testTag("${testTag}_choose")) {
                Text(stringResource(R.string.profile_picture_choose))
            }
            if (removable) {
                TextButton(onClick = onRemove, enabled = enabled, modifier = Modifier.testTag("${testTag}_remove")) {
                    Text(stringResource(R.string.profile_picture_remove))
                }
            }
        }
    }
}

private fun draftDirectory(context: Context) = File(context.cacheDir, "profile_drafts")

private fun discardDrafts(context: Context) {
    draftDirectory(context).listFiles().orEmpty().forEach(File::delete)
}

/** La photo choisie, copiee, redressee et reduite dans le cache ; null si elle ne se lit pas. */
internal suspend fun preparePicture(context: Context, uri: Uri, picture: ProfilePicture): File? = withContext(Dispatchers.IO) {
    val directory = draftDirectory(context).apply { mkdirs() }
    val original = File(directory, "${UUID.randomUUID()}.original")
    try {
        val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
        input.use { source -> original.outputStream().use { source.copyTo(it) } }
        val reduced = AndroidPhotoCompressor.compress(original, picture.maxSide) ?: return@withContext null
        File(directory, "${UUID.randomUUID()}.jpg").apply { writeBytes(reduced) }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        // L'acces a la photo a ete retire entre le choix et la lecture.
        null
    } finally {
        original.delete()
    }
}

/** @throws IOException si l'image ne s'ecrit pas */
private suspend fun saveCover(imageStore: ProfileImageStore, accountId: Long, pendingCover: String?) = withContext(Dispatchers.IO) {
    when (pendingCover) {
        null -> Unit
        REMOVED_PICTURE -> imageStore.remove(accountId, ProfilePicture.COVER)
        else -> imageStore.replace(accountId, ProfilePicture.COVER, File(pendingCover))
    }
}
