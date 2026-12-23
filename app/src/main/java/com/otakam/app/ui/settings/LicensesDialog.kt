package com.otakam.app.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.otakam.app.R

/** Les logiciels, drapeaux et polices embarques, puis les textes de licence entiers, en anglais comme leurs auteurs les publient. */
internal val LicenseAssets = listOf("licenses/third-party.txt", "licenses/outfit-OFL.txt", "licenses/apache-2.0.txt")

/** Un paragraphe par element, pour que la liste n'en compose que quelques-uns a la fois. */
internal fun licenseParagraphs(context: Context): List<String> = LicenseAssets.flatMap { asset ->
    context.assets.open(asset).bufferedReader().use { it.readText() }
        .split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
}

@Composable
internal fun LicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val paragraphs = remember { licenseParagraphs(context) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_licenses)) },
        text = {
            LazyColumn(Modifier.testTag("licenses_text"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paragraphs) { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}
