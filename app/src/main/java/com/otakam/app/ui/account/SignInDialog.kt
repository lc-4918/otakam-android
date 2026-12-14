package com.otakam.app.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.otakam.app.OtakamApp
import com.otakam.app.R
import com.otakam.app.account.AccountSession
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.account.SignInOutcome
import com.otakam.app.ui.theme.secondaryButtonBorder
import com.otakam.app.ui.theme.secondaryButtonColors
import kotlinx.coroutines.launch

/** Le compte de l'application, ou null si l'application en cours n'en a pas (tests d'ecran isoles). */
@Composable
fun rememberAccountSession(): AccountSession? {
    val context = LocalContext.current
    return remember(context) { (context.applicationContext as? OtakamApp)?.accountSession }
}

/** Le message d'une connexion qui n'a pas abouti, ou null pour un succes. */
internal fun signInErrorText(outcome: SignInOutcome): Int? = when (outcome) {
    SignInOutcome.SUCCESS -> null
    SignInOutcome.REFUSED -> R.string.account_error_refused
    SignInOutcome.EXTERNAL_FAILED -> R.string.account_error_external
    SignInOutcome.OFFLINE -> R.string.account_error_offline
    SignInOutcome.UPDATE_REQUIRED -> R.string.account_error_update
    SignInOutcome.FAILED -> R.string.account_error_failed
}

/** Le nom d'un fournisseur tel qu'on l'ecrit sur son bouton. */
internal fun providerLabel(provider: String): String = when (provider) {
    "google" -> "Google"
    "apple" -> "Apple"
    else -> provider.replaceFirstChar { it.uppercase() }
}

/**
 * La fenetre de connexion : identifiant et mot de passe, puis Google et Apple s'ils sont proposes par le
 * serveur. L'inscription et le mot de passe oublie s'ouvrent sur le site, qui les fait deja (verification
 * d'adresse, protection contre les robots).
 *
 * Google et Apple passent par un onglet de navigateur ; la fenetre reste ouverte pendant ce temps et se
 * ferme quand la connexion aboutit (cf. AccountSession.externalOutcome).
 */
@Composable
fun SignInDialog(session: AccountSession, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var login by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordShown by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    var providers by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(session) { providers = session.providers() }

    val externalOutcome by session.externalOutcome.collectAsState()
    LaunchedEffect(externalOutcome) {
        val outcome = externalOutcome ?: return@LaunchedEffect
        session.consumeExternalOutcome()
        busy = false
        error = signInErrorText(outcome)
        if (outcome == SignInOutcome.SUCCESS) onDismiss()
    }

    fun submit() {
        if (busy || login.isBlank() || password.isEmpty()) return
        busy = true
        error = null
        scope.launch {
            val outcome = session.signIn(login, password)
            busy = false
            error = signInErrorText(outcome)
            if (outcome == SignInOutcome.SUCCESS) onDismiss()
        }
    }

    fun openSite(path: String) {
        if (!ExternalBrowser.open(context, session.sitePage(path))) error = R.string.account_error_no_browser
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("sign_in_dialog"),
        title = { Text(stringResource(R.string.account_sign_in_title)) },
        text = {
            // Defilant : clavier ouvert sur un petit ecran, les boutons du bas sortiraient du cadre.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = login, onValueChange = { login = it; error = null },
                    label = { Text(stringResource(R.string.account_login_label)) },
                    singleLine = true, enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().testTag("sign_in_login"),
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it; error = null },
                    label = { Text(stringResource(R.string.account_password_label)) },
                    singleLine = true, enabled = !busy,
                    visualTransformation = passwordTransformation(passwordShown),
                    trailingIcon = { PasswordRevealButton(passwordShown, "sign_in_password") { passwordShown = !passwordShown } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth().testTag("sign_in_password"),
                )
                error?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("sign_in_error"))
                }
                Button(
                    onClick = ::submit, enabled = !busy && login.isNotBlank() && password.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("sign_in_submit"),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.account_sign_in_action))
                }
                providers.forEach { provider ->
                    OutlinedButton(
                        onClick = {
                            error = null
                            if (!ExternalBrowser.open(context, session.beginExternalSignIn(provider))) {
                                error = R.string.account_error_no_browser
                            }
                        },
                        enabled = !busy, colors = secondaryButtonColors(), border = secondaryButtonBorder(),
                        modifier = Modifier.fillMaxWidth().testTag("sign_in_with_$provider"),
                    ) {
                        Text(stringResource(R.string.account_continue_with, providerLabel(provider)))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { openSite("/account/forgot-password") },
                        modifier = Modifier.testTag("sign_in_forgot")) {
                        Text(stringResource(R.string.account_forgot_password))
                    }
                    TextButton(onClick = { openSite("/account/register") },
                        modifier = Modifier.testTag("sign_in_register")) {
                        Text(stringResource(R.string.account_create))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}
