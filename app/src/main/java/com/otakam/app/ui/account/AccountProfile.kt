package com.otakam.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountSession
import com.otakam.app.account.DeletionOutcome
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.data.sync.SyncCoordinator
import com.otakam.app.ui.settings.RowDivider
import com.otakam.app.ui.settings.SetRow
import com.otakam.app.ui.settings.SettingsCard
import com.otakam.app.ui.settings.ValueText
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** L'initiale affichee dans le bouton du compte une fois connecte. */
internal fun accountInitial(account: Account): String =
    account.username.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"

/**
 * Le contenu de l'onglet Profil des reglages : qui est connecte, et les gestes du compte.
 *
 * Le pseudonyme, l'adresse et le mot de passe se changent sur le site, qui demande deja les verifications
 * voulues (mot de passe actuel, courriel de confirmation). La synchronisation des parcours se regle ici.
 */
@Composable
fun AccountProfile(session: AccountSession, account: Account, syncCoordinator: SyncCoordinator? = rememberSyncCoordinator()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf(false) }
    var choosingSignOut by remember { mutableStateOf(false) }
    val signOut = rememberSignOut(session, syncCoordinator, scope, onDone = {}) { choosingSignOut = true }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCard {
            SetRow(stringResource(R.string.profile_username)) { ValueText(account.username) }
            RowDivider()
            SetRow(stringResource(R.string.profile_email), sub = account.email)
        }
        if (syncCoordinator != null) SettingsCard { SyncRows(syncCoordinator) }
        SettingsCard {
            SetRow(stringResource(R.string.account_manage_on_site),
                onClick = { ExternalBrowser.open(context, session.sitePage("/account")) })
            RowDivider()
            SetRow(stringResource(R.string.account_sign_out), onClick = { signOut() })
            RowDivider()
            SetRow(stringResource(R.string.profile_delete), onClick = { deleting = true })
        }
    }
    if (deleting) DeleteAccountDialog(session, account, onDismiss = { deleting = false })
    if (choosingSignOut && syncCoordinator != null) SignOutDialog(syncCoordinator, onDismiss = { choosingSignOut = false })
}

/**
 * Le geste "Se deconnecter" : la fenetre du choix ([onChoice]) si la bibliotheque a deja suivi le compte,
 * sinon la deconnexion tout de suite, les parcours gardes, puis [onDone].
 */
@Composable
private fun rememberSignOut(
    session: AccountSession, coordinator: SyncCoordinator?, scope: CoroutineScope, onDone: () -> Unit,
    onChoice: () -> Unit,
): () -> Unit {
    val state = coordinator?.state?.collectAsState()
    return {
        when {
            coordinator == null -> scope.launch { session.signOut(); onDone() }
            state != null && needsSignOutChoice(state.value) -> onChoice()
            else -> scope.launch { coordinator.signOut(keep = true); onDone() }
        }
    }
}

/** Le compte connecte, pour qui n'a pas d'onglet Profil (l'administrateur) : de quoi se deconnecter. */
@Composable
fun SignedInDialog(session: AccountSession, account: Account, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncCoordinator = rememberSyncCoordinator()
    var choosingSignOut by remember { mutableStateOf(false) }
    val signOut = rememberSignOut(session, syncCoordinator, scope, onDone = onDismiss) { choosingSignOut = true }
    if (choosingSignOut && syncCoordinator != null) {
        SignOutDialog(syncCoordinator, onDismiss = { choosingSignOut = false; onDismiss() })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("signed_in_dialog"),
        title = { Text(stringResource(R.string.account_signed_in_as, account.username)) },
        text = { Text(account.email) },
        confirmButton = {
            Button(onClick = signOut,
                modifier = Modifier.testTag("signed_in_sign_out")) {
                Text(stringResource(R.string.account_sign_out))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = { ExternalBrowser.open(context, session.sitePage("/account")); onDismiss() },
                colors = secondaryButtonColors(), border = secondaryButtonBorder()) {
                Text(stringResource(R.string.account_manage_short))
            }
        },
    )
}

/**
 * La suppression du compte, exigee par Google Play. Avec le mot de passe, ou, pour un compte cree par
 * Google ou Apple, une connexion de moins de dix minutes (le serveur le verifie).
 */
@Composable
private fun DeleteAccountDialog(session: AccountSession, account: Account, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = Modifier.testTag("delete_account_dialog"),
        title = { Text(stringResource(R.string.profile_delete_title)) },
        text = {
            Column {
                Text(stringResource(R.string.profile_delete_text))
                Spacer(Modifier.height(10.dp))
                if (account.hasPassword) {
                    OutlinedTextField(
                        value = password, onValueChange = { password = it; error = null },
                        label = { Text(stringResource(R.string.account_password_label)) },
                        singleLine = true, enabled = !busy,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth().testTag("delete_account_password"),
                    )
                } else {
                    Text(stringResource(R.string.profile_delete_no_password), style = MaterialTheme.typography.bodySmall)
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("delete_account_error"))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        val outcome = session.deleteAccount(if (account.hasPassword) password else null)
                        busy = false
                        error = when (outcome) {
                            DeletionOutcome.DELETED -> null
                            DeletionOutcome.WRONG_PASSWORD -> R.string.profile_delete_wrong_password
                            DeletionOutcome.RECENT_SIGN_IN_REQUIRED -> R.string.profile_delete_reconnect
                            DeletionOutcome.OFFLINE -> R.string.account_error_offline
                            DeletionOutcome.FAILED -> R.string.account_error_failed
                        }
                        if (outcome == DeletionOutcome.DELETED) onDismiss()
                    }
                },
                enabled = !busy && (!account.hasPassword || password.isNotEmpty()),
                modifier = Modifier.testTag("delete_account_confirm"),
            ) { Text(stringResource(R.string.profile_delete_confirm)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !busy, colors = secondaryButtonColors(),
                border = secondaryButtonBorder()) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
