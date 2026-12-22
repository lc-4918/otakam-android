package com.otakam.app.ui.settings

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.otakam.app.R
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.feedback.FeedbackError
import com.otakam.app.feedback.FeedbackKind
import com.otakam.app.feedback.FeedbackScreenshot
import com.otakam.app.feedback.FeedbackViewModel
import com.otakam.app.feedback.feedbackTheme
import com.otakam.app.ui.components.CompactOutlinedTextField
import com.otakam.app.ui.components.layermanager.LayerChip
import com.otakam.app.ui.components.layermanager.LocalLayerPanelPalette
import com.otakam.app.ui.components.layermanager.layerPanelPalette
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors

internal object FeedbackTags {
    const val Dialog = "feedback_dialog"
    const val Kind = "feedback_kind_"
    const val Title = "feedback_title"
    const val Description = "feedback_description"
    const val AddScreenshots = "feedback_add_screenshots"
    const val Screenshot = "feedback_screenshot"
    const val RemoveScreenshot = "feedback_remove_screenshot"
    const val SettingsNotice = "feedback_settings_notice"
    const val Error = "feedback_error"
    const val Send = "feedback_send"
    const val Open = "feedback_open"
}

/** "Bug ou suggestion" : un formulaire qui devient une issue publique du depot, avec ses captures. */
@Composable
internal fun FeedbackDialog(settings: SettingsEntity, onDismiss: () -> Unit, viewModel: FeedbackViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val theme = feedbackTheme(settings.theme, isSystemInDarkTheme())

    state.published?.let { published ->
        val close = { viewModel.acknowledge(); onDismiss() }
        AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.feedback_sent_title)) },
            text = { Text(stringResource(R.string.feedback_sent_text)) },
            confirmButton = {
                Button(onClick = { ExternalBrowser.open(context, published.url); close() },
                    modifier = Modifier.testTag(FeedbackTags.Open)) { Text(stringResource(R.string.feedback_open)) }
            },
            dismissButton = {
                OutlinedButton(onClick = close, colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
        return
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(FeedbackViewModel.MAX_SCREENSHOTS)) { viewModel.addScreenshots(it) }
    SettingsPopup(
        title = stringResource(R.string.feedback_title),
        onDismiss = onDismiss,
        modifier = Modifier.testTag(FeedbackTags.Dialog),
        actions = {
            Spacer(Modifier.weight(1f))
            if (state.sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Button(enabled = state.canSend, onClick = { viewModel.send(theme, settings) }, modifier = Modifier.testTag(FeedbackTags.Send)) {
                Text(stringResource(R.string.feedback_send))
            }
        },
    ) {
        SettingsCard {
            ChipRow {
                // Les puces Monde / Pays du gestionnaire de cartes, elles-memes.
                CompositionLocalProvider(LocalLayerPanelPalette provides layerPanelPalette()) {
                    FeedbackKind.entries.forEach { kind ->
                        LayerChip(
                            label = stringResource(when (kind) {
                                FeedbackKind.BUG -> R.string.feedback_kind_bug
                                FeedbackKind.SUGGESTION -> R.string.feedback_kind_suggestion
                            }),
                            selected = state.kind == kind, role = Role.RadioButton, onClick = { viewModel.setKind(kind) },
                            modifier = Modifier.testTag(FeedbackTags.Kind + kind.name),
                        )
                    }
                }
            }
            RowDivider()
            FieldRow(stringResource(R.string.feedback_field_title)) {
                CompactOutlinedTextField(state.title, viewModel::setTitle, singleLine = true, enabled = !state.sending,
                    modifier = Modifier.fillMaxWidth().testTag(FeedbackTags.Title))
            }
            RowDivider()
            FieldRow(stringResource(R.string.publish_description)) {
                CompactOutlinedTextField(state.description, viewModel::setDescription, enabled = !state.sending,
                    placeholder = {
                        Text(stringResource(when (state.kind) {
                            FeedbackKind.BUG -> R.string.feedback_hint_bug
                            FeedbackKind.SUGGESTION -> R.string.feedback_hint_suggestion
                        }), style = MaterialTheme.typography.bodyMedium)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).testTag(FeedbackTags.Description))
            }
            RowDivider()
            FieldRow(stringResource(R.string.feedback_screenshots, state.screenshots.size, FeedbackViewModel.MAX_SCREENSHOTS)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.screenshots.isNotEmpty()) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.screenshots.forEach { screenshot ->
                                ScreenshotThumbnail(screenshot, removable = !state.sending) { viewModel.removeScreenshot(screenshot) }
                            }
                        }
                    }
                    if (!state.sending && state.screenshots.size < FeedbackViewModel.MAX_SCREENSHOTS) {
                        Box(Modifier.testTag(FeedbackTags.AddScreenshots)) {
                            InlineButton(stringResource(R.string.feedback_add_screenshots), Icons.Filled.Add) {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.feedback_public_notice), style = MaterialTheme.typography.bodySmall,
            color = settingsPalette.subtle, modifier = Modifier.padding(horizontal = 4.dp))
        if (state.kind == FeedbackKind.BUG) {
            Text(stringResource(R.string.feedback_settings_notice), style = MaterialTheme.typography.bodySmall,
                color = settingsPalette.subtle, modifier = Modifier.padding(horizontal = 4.dp).testTag(FeedbackTags.SettingsNotice))
        }
        state.error?.let { error ->
            Text(stringResource(when (error) {
                FeedbackError.OFFLINE -> R.string.feedback_error_offline
                FeedbackError.TOO_MANY -> R.string.feedback_error_too_many
                FeedbackError.FAILED -> R.string.feedback_error_failed
                FeedbackError.UNREADABLE_IMAGE -> R.string.feedback_error_image
            }), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp).testTag(FeedbackTags.Error))
        }
    }
}

@Composable
private fun ScreenshotThumbnail(screenshot: FeedbackScreenshot, removable: Boolean, onRemove: () -> Unit) {
    val image = remember(screenshot) {
        BitmapFactory.decodeByteArray(screenshot.jpeg, 0, screenshot.jpeg.size,
            BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
    }
    Box(Modifier.size(width = 72.dp, height = 104.dp).clip(MaterialTheme.shapes.small)
        .background(settingsPalette.fieldBg).testTag(FeedbackTags.Screenshot)) {
        if (image != null) Image(image, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        if (removable) {
            // La cible depasse le rond : 40 dp au doigt pour 22 a l'oeil.
            Box(Modifier.align(Alignment.TopEnd).size(40.dp).clickable(onClick = onRemove)
                .testTag(FeedbackTags.RemoveScreenshot), contentAlignment = Alignment.TopEnd) {
                Icon(Icons.Filled.Close, stringResource(R.string.feedback_remove_screenshot), tint = Color.White,
                    modifier = Modifier.padding(4.dp).size(22.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(4.dp))
            }
        }
    }
}
