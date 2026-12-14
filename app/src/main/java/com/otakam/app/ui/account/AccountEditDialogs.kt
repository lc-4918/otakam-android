package com.otakam.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountChangeOutcome
import com.otakam.app.account.AccountRules
import com.otakam.app.account.AccountSession
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.launch

/** Le texte d'un refus du serveur, pour les fenetres du compte. */
internal fun changeErrorText(outcome: AccountChangeOutcome): Int = when (outcome) {
    AccountChangeOutcome.USERNAME_TAKEN -> R.string.profile_username_taken
    AccountChangeOutcome.WRONG_PASSWORD -> R.string.profile_delete_wrong_password
    AccountChangeOutcome.PASSWORD_TOO_SHORT -> R.string.profile_password_too_short
    AccountChangeOutcome.INVALID -> R.string.profile_error_invalid
    AccountChangeOutcome.TOO_MANY_REQUESTS -> R.string.profile_error_too_many
    AccountChangeOutcome.SIGNED_OUT -> R.string.profile_error_signed_out
    AccountChangeOutcome.OFFLINE -> R.string.account_error_offline
    AccountChangeOutcome.UPDATE_REQUIRED -> R.string.account_error_update
    AccountChangeOutcome.DONE, AccountChangeOutcome.FAILED -> R.string.account_error_failed
}

/**
 * Le cadre commun des fenetres du compte : un titre, des champs, une erreur sous les champs, et le bouton
 * plein a cote d'Annuler en contour. Une fois la demande faite, [notice] remplace le tout, avec OK seul.
 */
@Composable
private fun AccountEditDialog(
    title: String, testTag: String, busy: Boolean, error: Int?, notice: String?,
    confirmLabel: String, confirmEnabled: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = Modifier.testTag(testTag),
        title = { Text(title) },
        text = {
            // Defilant : trois champs, leurs aides et le clavier ne tiennent pas toujours a l'ecran.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (notice != null) {
                    Text(notice, modifier = Modifier.testTag("${testTag}_notice"))
                } else {
                    content()
                    error?.let {
                        Text(stringResource(it), color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("${testTag}_error"))
                    }
                }
            }
        },
        confirmButton = {
            if (notice != null) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) }
            } else {
                Button(onClick = onConfirm, enabled = !busy && confirmEnabled,
                    modifier = Modifier.testTag("${testTag}_confirm")) { Text(confirmLabel) }
            }
        },
        dismissButton = {
            if (notice == null) {
                OutlinedButton(onClick = onDismiss, enabled = !busy, colors = secondaryButtonColors(),
                    border = secondaryButtonBorder()) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

@Composable
private fun AccountTextField(
    value: String, onValueChange: (String) -> Unit, label: String, testTag: String, enabled: Boolean,
    password: Boolean = false, keyboardType: KeyboardType = KeyboardType.Text, supporting: String? = null,
) {
    var shown by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = true, enabled = enabled,
        visualTransformation = if (password) passwordTransformation(shown) else VisualTransformation.None,
        trailingIcon = if (password) { { PasswordRevealButton(shown, testTag) { shown = !shown } } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
        supportingText = supporting?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
}

/** Le pseudonyme : pris tout de suite, la fenetre se ferme. */
@Composable
internal fun UsernameDialog(session: AccountSession, account: Account, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf(account.username) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    val changed = username.trim() != account.username
    AccountEditDialog(
        title = stringResource(R.string.profile_username_title), testTag = "username_dialog", busy = busy,
        error = error, notice = null, confirmLabel = stringResource(R.string.action_save),
        confirmEnabled = changed && AccountRules.isValidUsername(username),
        onConfirm = {
            busy = true
            scope.launch {
                val outcome = session.changeUsername(username)
                busy = false
                if (outcome == AccountChangeOutcome.DONE) onDismiss() else error = changeErrorText(outcome)
            }
        },
        onDismiss = onDismiss,
    ) {
        AccountTextField(username, { username = it; error = null }, stringResource(R.string.profile_username),
            "username_field", enabled = !busy, supporting = stringResource(R.string.profile_username_hint))
    }
}

/** La nouvelle adresse : elle ne remplace l'ancienne qu'au clic sur le lien qu'elle recoit. */
@Composable
internal fun EmailDialog(session: AccountSession, account: Account, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var sentTo by remember { mutableStateOf<String?>(null) }
    AccountEditDialog(
        title = stringResource(R.string.profile_email_title), testTag = "email_dialog", busy = busy, error = error,
        notice = sentTo?.let { stringResource(R.string.profile_email_sent, it) },
        confirmLabel = stringResource(R.string.profile_email_confirm),
        confirmEnabled = AccountRules.isPlausibleEmail(email) && !email.trim().equals(account.email, ignoreCase = true),
        onConfirm = {
            busy = true
            scope.launch {
                val outcome = session.changeEmail(email)
                busy = false
                if (outcome == AccountChangeOutcome.DONE) sentTo = email.trim() else error = changeErrorText(outcome)
            }
        },
        onDismiss = onDismiss,
    ) {
        Text(stringResource(R.string.profile_email_current, account.email), style = MaterialTheme.typography.bodyMedium)
        AccountTextField(email, { email = it; error = null }, stringResource(R.string.profile_email_new),
            "email_field", enabled = !busy, keyboardType = KeyboardType.Email,
            supporting = stringResource(R.string.profile_email_hint))
    }
}

/** Le mot de passe : l'actuel, le nouveau deux fois. Les autres sessions du compte se ferment. */
@Composable
internal fun PasswordDialog(session: AccountSession, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var fresh by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var done by remember { mutableStateOf(false) }
    val mismatch = confirmation.isNotEmpty() && confirmation != fresh
    AccountEditDialog(
        title = stringResource(R.string.profile_password_title), testTag = "password_dialog", busy = busy,
        error = error ?: if (mismatch) R.string.profile_password_mismatch else null,
        notice = if (done) stringResource(R.string.profile_password_changed) else null,
        confirmLabel = stringResource(R.string.action_save),
        confirmEnabled = current.isNotEmpty() && AccountRules.isValidNewPassword(fresh) && fresh == confirmation,
        onConfirm = {
            busy = true
            scope.launch {
                val outcome = session.changePassword(current, fresh)
                busy = false
                if (outcome == AccountChangeOutcome.DONE) done = true else error = changeErrorText(outcome)
            }
        },
        onDismiss = onDismiss,
    ) {
        AccountTextField(current, { current = it; error = null }, stringResource(R.string.profile_password_current),
            "password_current", enabled = !busy, password = true)
        AccountTextField(fresh, { fresh = it; error = null }, stringResource(R.string.profile_password_new),
            "password_new", enabled = !busy, password = true, supporting = stringResource(R.string.profile_password_hint))
        AccountTextField(confirmation, { confirmation = it; error = null }, stringResource(R.string.profile_password_confirm),
            "password_confirmation", enabled = !busy, password = true)
    }
}

/**
 * Un compte cree par Google ou Apple n'a pas de mot de passe : il en choisit un par le lien envoye a son
 * adresse, comme un mot de passe oublie.
 */
@Composable
internal fun PasswordLinkDialog(session: AccountSession, account: Account, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var sent by remember { mutableStateOf(false) }
    AccountEditDialog(
        title = stringResource(R.string.profile_password_title), testTag = "password_link_dialog", busy = busy,
        error = error, notice = if (sent) stringResource(R.string.profile_password_link_sent, account.email) else null,
        confirmLabel = stringResource(R.string.profile_password_send_link), confirmEnabled = true,
        onConfirm = {
            busy = true
            scope.launch {
                val outcome = session.sendPasswordLink()
                busy = false
                if (outcome == AccountChangeOutcome.DONE) sent = true else error = changeErrorText(outcome)
            }
        },
        onDismiss = onDismiss,
    ) {
        Text(stringResource(R.string.profile_password_none_text, account.email))
    }
}
