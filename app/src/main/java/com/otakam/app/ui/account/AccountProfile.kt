package com.otakam.app.ui.account

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountApi
import com.otakam.app.account.AccountSession
import com.otakam.app.account.DataExport
import com.otakam.app.account.DeletionOutcome
import com.otakam.app.data.sync.SyncCoordinator
import com.otakam.app.ui.premium.LocalPremiumGate
import com.otakam.app.ui.premium.PremiumFeature
import com.otakam.app.ui.premium.PremiumFeatureIcon
import com.otakam.app.ui.premium.PremiumShowcaseItem
import com.otakam.app.ui.premium.PremiumZone
import com.otakam.app.ui.premium.freeLimitText
import com.otakam.app.ui.settings.DiscoverPremiumRow
import com.otakam.app.ui.settings.RowDivider
import com.otakam.app.ui.settings.SetRow
import com.otakam.app.ui.settings.SettingsCard
import com.otakam.app.ui.settings.ValueText
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** L'initiale affichee dans le bouton du compte une fois connecte. */
internal fun accountInitial(account: Account): String =
    account.username.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"

/**
 * Le contenu de l'onglet Profil des reglages : qui est connecte, et tous les gestes du compte.
 *
 * Tout se fait ici, sans passer par le site (decision du 2026-12-14) : le navigateur n'a pas la session
 * de l'application, il redemandait les identifiants et montrait le compte hors de l'application. Seuls
 * les liens recus par courriel (confirmer une adresse, choisir un mot de passe) ouvrent encore le site.
 */
@Composable
fun AccountProfile(session: AccountSession, account: Account, syncCoordinator: SyncCoordinator? = rememberSyncCoordinator()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Garde a la rotation : le selecteur de photos rend son choix a une fenetre encore ouverte.
    var editing by rememberSaveable { mutableStateOf<AccountEdit?>(null) }
    var choosingSignOut by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<Int?>(null) }
    val signOut = rememberSignOut(session, syncCoordinator, scope, onDone = {}) { choosingSignOut = true }
    // L'endroit d'abord, l'archive ensuite : le serveur n'en donne qu'une par heure, un abandon au choix
    // du dossier ne doit pas la gaspiller.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        exporting = true
        exportMessage = null
        scope.launch {
            val export = session.exportData { openArchive(context, uri) }
            if (export !is DataExport.Saved) discardArchive(context, uri)
            exportMessage = when (export) {
                is DataExport.Saved -> R.string.profile_export_done
                DataExport.WriteFailed -> R.string.profile_export_write_failed
                is DataExport.Failed -> changeErrorText(export.outcome)
            }
            exporting = false
        }
    }

    val premium = LocalPremiumGate.current.premium
    val premiumUntilMs = rememberBasemapAccess()?.state?.collectAsState()?.value?.untilMs
    Column {
        ProfileHeader(account, premium, premiumUntilMs, onCustomize = { editing = AccountEdit.CUSTOMIZE })
        Column(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard {
                SetRow(stringResource(R.string.profile_email), sub = account.email, onClick = { editing = AccountEdit.EMAIL })
                RowDivider()
                SetRow(stringResource(R.string.profile_password),
                    sub = stringResource(if (account.hasPassword) R.string.profile_password_change_sub else R.string.profile_password_none_sub),
                    onClick = { editing = AccountEdit.PASSWORD })
            }
            if (premium) {
                if (syncCoordinator != null) SettingsCard { SyncRows(syncCoordinator) }
                SettingsCard {
                    SetRow(stringResource(R.string.profile_basemap)) { ValueText(stringResource(R.string.profile_maps_unlimited)) }
                }
            } else {
                ProfilePremiumOffer()
            }
            SettingsCard {
                SetRow(stringResource(R.string.profile_export),
                    sub = exportMessage?.let { stringResource(it) },
                    info = stringResource(R.string.profile_export_info),
                    onClick = { if (!exporting) exportLauncher.launch(AccountApi.ARCHIVE_NAME) }) {
                    if (exporting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
            OutlinedButton(
                onClick = { signOut() }, colors = secondaryButtonColors(),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_sign_out"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.account_sign_out), style = MaterialTheme.typography.titleSmall)
            }
            // A part de la deconnexion, et en rouge : elle seule efface.
            TextButton(
                onClick = { editing = AccountEdit.DELETE },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(R.string.profile_delete)) }
        }
    }
    when (editing) {
        AccountEdit.CUSTOMIZE -> ProfileCustomizeDialog(session, account, onDismiss = { editing = null })
        AccountEdit.EMAIL -> EmailDialog(session, account, onDismiss = { editing = null })
        AccountEdit.PASSWORD ->
            if (account.hasPassword) PasswordDialog(session, onDismiss = { editing = null })
            else PasswordLinkDialog(session, account, onDismiss = { editing = null })
        AccountEdit.DELETE -> DeleteAccountDialog(session, account, onDismiss = { editing = null })
        null -> Unit
    }
    if (choosingSignOut && syncCoordinator != null) SignOutDialog(syncCoordinator, onDismiss = { choosingSignOut = false })
}

/**
 * L'encart Premium d'un compte gratuit, essai compris : l'essai n'ouvre ni la synchronisation ni les cartes
 * au-dela de la limite. Memes textes que la presentation du premium, qui disent ce qu'on y gagne.
 */
@Composable
private fun ProfilePremiumOffer() {
    val gate = LocalPremiumGate.current
    PremiumZone {
        SettingsCard {
            SetRow(stringResource(R.string.profile_sync), sub = stringResource(R.string.premium_showcase_sync_short),
                onClick = { gate.require(PremiumFeature.SYNC) {} },
                leading = { PremiumFeatureIcon(PremiumShowcaseItem.SYNC.icon) })
            RowDivider()
            SetRow(stringResource(R.string.profile_basemap),
                sub = stringResource(R.string.premium_showcase_maps_short, freeLimitText),
                onClick = { gate.browse() },
                leading = { PremiumFeatureIcon(PremiumShowcaseItem.OFFLINE_MAPS.icon) })
        }
        SettingsCard { DiscoverPremiumRow() }
    }
}

/** La fenetre ouverte depuis le profil. */
private enum class AccountEdit { CUSTOMIZE, EMAIL, PASSWORD, DELETE }

/** Ecrit l'archive a l'endroit choisi ; faux si le fichier n'a pas pu s'ecrire. */
/** Le fichier choisi pour l'archive, vide a l'ouverture. */
private fun openArchive(context: Context, uri: Uri): java.io.OutputStream =
    context.contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException("no stream for $uri")

/** Un export rate ne laisse pas un fichier vide ou tronque a l'endroit choisi. */
private suspend fun discardArchive(context: Context, uri: Uri) {
    withContext(Dispatchers.IO) {
        // Un fournisseur qui ne sait pas effacer laisse le fichier, vide ou incomplet.
        runCatching { android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri) }
    }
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

/**
 * La suppression du compte, exigee par Google Play. Avec le mot de passe, ou, pour un compte cree par
 * Google ou Apple, une connexion de moins de dix minutes (le serveur le verifie).
 */
@Composable
internal fun DeleteAccountDialog(session: AccountSession, account: Account, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var passwordShown by remember { mutableStateOf(false) }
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
                        visualTransformation = passwordTransformation(passwordShown),
                        trailingIcon = { PasswordRevealButton(passwordShown, "delete_account_password") { passwordShown = !passwordShown } },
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
