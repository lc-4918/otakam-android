package com.otakam.app.account

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLDecoder

/** Connecte ou non. */
sealed interface AccountState {
    data object SignedOut : AccountState
    data class SignedIn(val account: Account) : AccountState
}

/** L'issue d'une connexion. */
enum class SignInOutcome {
    SUCCESS,

    /** Identifiant ou mot de passe faux, OU adresse pas encore verifiee : le serveur ne dit pas lequel. */
    REFUSED,

    /** Le navigateur est revenu sans succes (refus chez Google ou Apple, adresse non certifiee...). */
    EXTERNAL_FAILED,
    OFFLINE,
    UPDATE_REQUIRED,
    FAILED,
}

/** L'issue d'un changement du compte (pseudonyme, adresse, mot de passe, export). */
enum class AccountChangeOutcome {
    DONE,
    USERNAME_TAKEN,
    WRONG_PASSWORD,
    PASSWORD_TOO_SHORT,

    /** Refuse par la validation du serveur (pseudonyme, adresse ou mot de passe mal forme). */
    INVALID,

    /** Trop de demandes dans l'heure. */
    TOO_MANY_REQUESTS,

    /** La session a expire : le telephone est deconnecte. */
    SIGNED_OUT,
    OFFLINE,
    UPDATE_REQUIRED,
    FAILED,
}

/** L'archive des donnees, ou pourquoi elle n'est pas venue. */
sealed interface DataExport {
    /** L'archive est dans le fichier choisi. */
    data class Saved(val bytes: Long) : DataExport

    /** Le serveur l'a envoyee, mais le fichier n'a pas pu l'ecrire (place, droits). */
    data object WriteFailed : DataExport
    data class Failed(val outcome: AccountChangeOutcome) : DataExport
}

/** L'issue d'une suppression de compte. */
/** Ce qu'a donne la demande de l'essai de 7 jours des fonctions premium. */
enum class TrialOutcome { STARTED, ALREADY_USED, SIGNED_OUT, OFFLINE, FAILED }

enum class DeletionOutcome { DELETED, WRONG_PASSWORD, RECENT_SIGN_IN_REQUIRED, OFFLINE, FAILED }

/**
 * Le compte de l'application : qui est connecte, et les gestes qui le changent.
 *
 * Pas connecte, l'application reste entierement locale, comme avant les comptes : rien ne part vers le
 * serveur.
 *
 * @param redirectUri l'adresse ou le navigateur rend la main apres Google ou Apple,
 *                    `<applicationId>:/oauth` (le serveur n'admet que celles de l'application)
 */
class AccountSession(
    private val api: AccountApi,
    private val store: AccountStore,
    private val redirectUri: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutableState = MutableStateFlow(
        store.session()?.let { (_, account) -> AccountState.SignedIn(account) } ?: AccountState.SignedOut)
    val state: StateFlow<AccountState> = mutableState.asStateFlow()

    /** La session en cours : le jeton et le compte, pour la synchronisation des parcours ; null deconnecte. */
    fun currentSession(): Pair<String, Account>? = store.session()

    suspend fun providers(): List<String> = withContext(io) {
        (api.providers() as? ApiResult.Success)?.value.orEmpty()
    }

    suspend fun signIn(login: String, password: String): SignInOutcome = withContext(io) {
        settle(api.signIn(login.trim(), password), refusedAs = SignInOutcome.REFUSED)
    }

    /** L'adresse a ouvrir dans le navigateur. Le secret reste sur le telephone jusqu'au retour. */
    fun beginExternalSignIn(provider: String): String {
        val verifier = Pkce.newVerifier()
        store.savePendingVerifier(verifier)
        return api.externalSignInUrl(provider, Pkce.challengeOf(verifier), redirectUri)
    }

    /** Ce retour du navigateur nous est-il destine ? */
    fun isExternalReturn(uri: String): Boolean = uri.substringBefore('?') == redirectUri

    private val mutableExternalOutcome = MutableStateFlow<SignInOutcome?>(null)

    /**
     * L'issue de la derniere connexion par navigateur, pour la fenetre de connexion restee ouverte pendant
     * le passage chez Google ou Apple. A consommer par [consumeExternalOutcome].
     */
    val externalOutcome: StateFlow<SignInOutcome?> = mutableExternalOutcome.asStateFlow()

    fun consumeExternalOutcome() {
        mutableExternalOutcome.value = null
    }

    /** Le retour du navigateur, tel que l'activite le recoit : echange le code et publie l'issue. */
    suspend fun handleExternalReturn(uri: String) {
        mutableExternalOutcome.value = completeExternalSignIn(uri)
    }

    /** La fin de la connexion par Google ou Apple, avec l'adresse de retour du navigateur. */
    suspend fun completeExternalSignIn(uri: String): SignInOutcome = withContext(io) {
        val parameters = queryOf(uri)
        val verifier = store.takePendingVerifier()
        val code = parameters["code"]
        if (code == null || verifier == null) return@withContext SignInOutcome.EXTERNAL_FAILED
        settle(api.exchange(code, verifier), refusedAs = SignInOutcome.EXTERNAL_FAILED)
    }

    /** Relit le compte (pseudonyme ou adresse changes sur le site). Une session expiree deconnecte. */
    suspend fun refresh() = withContext(io) {
        val token = store.session()?.first ?: return@withContext
        when (val result = api.me(token)) {
            is ApiResult.Success -> {
                store.saveAccount(result.value)
                mutableState.value = AccountState.SignedIn(result.value)
            }
            is ApiResult.Refused -> if (result.status == 401) forget()
            ApiResult.Offline -> Unit
        }
    }

    /**
     * Commence l'essai de 7 jours des fonctions premium du compte connecte. Le compte rendu par le serveur
     * remplace celui du telephone, ce qui ouvre les fonctions aussitot. Deja eu (sur un autre telephone par
     * exemple) : le compte est relu, pour que l'application sache que l'essai est passe.
     */
    suspend fun startTrial(): TrialOutcome = withContext(io) {
        val token = store.session()?.first ?: return@withContext TrialOutcome.SIGNED_OUT
        when (val result = api.startTrial(token)) {
            is ApiResult.Success -> {
                store.saveAccount(result.value)
                mutableState.value = AccountState.SignedIn(result.value)
                TrialOutcome.STARTED
            }
            is ApiResult.Refused -> when {
                result.status == 409 -> {
                    refresh()
                    TrialOutcome.ALREADY_USED
                }
                result.status == 401 -> {
                    forget()
                    TrialOutcome.SIGNED_OUT
                }
                else -> TrialOutcome.FAILED
            }
            ApiResult.Offline -> TrialOutcome.OFFLINE
        }
    }

    /** Ferme la session, sur le serveur si possible, sur le telephone dans tous les cas. */
    suspend fun signOut() = withContext(io) {
        store.session()?.first?.let(api::signOut)
        forget()
    }

    suspend fun deleteAccount(password: String?): DeletionOutcome = withContext(io) {
        val token = store.session()?.first ?: return@withContext DeletionOutcome.FAILED
        when (val result = api.deleteAccount(token, password?.takeIf { it.isNotEmpty() })) {
            is ApiResult.Success -> {
                forget()
                DeletionOutcome.DELETED
            }
            is ApiResult.Refused -> when (result.code) {
                "recent_sign_in_required" -> DeletionOutcome.RECENT_SIGN_IN_REQUIRED
                "bad_credentials" -> DeletionOutcome.WRONG_PASSWORD
                else -> if (result.status == 401) {
                    forget()
                    DeletionOutcome.FAILED
                } else {
                    DeletionOutcome.FAILED
                }
            }
            ApiResult.Offline -> DeletionOutcome.OFFLINE
        }
    }

    /** Le nouveau pseudonyme, pris tout de suite : le compte se met a jour sur le telephone. */
    suspend fun changeUsername(username: String): AccountChangeOutcome = withToken { token ->
        when (val result = api.changeUsername(token, username.trim())) {
            is ApiResult.Success -> {
                store.saveAccount(result.value)
                mutableState.value = AccountState.SignedIn(result.value)
                AccountChangeOutcome.DONE
            }
            else -> failure(result)
        }
    }

    /** DONE : le lien de confirmation est parti vers la nouvelle adresse, qui ne remplace l'ancienne qu'a son clic. */
    suspend fun changeEmail(email: String): AccountChangeOutcome = withToken { token ->
        settleChange(api.changeEmail(token, email.trim()))
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): AccountChangeOutcome =
        withToken { token -> settleChange(api.changePassword(token, currentPassword, newPassword)) }

    /**
     * Pour un compte cree par Google ou Apple, qui n'a pas de mot de passe : le lien pour en choisir un,
     * envoye a l'adresse du compte.
     */
    suspend fun sendPasswordLink(): AccountChangeOutcome = withContext(io) {
        val account = store.session()?.second ?: return@withContext AccountChangeOutcome.SIGNED_OUT
        settleChange(api.requestPasswordReset(account.email))
    }

    /**
     * Les donnees du compte en archive ZIP, ecrites au fil de l'eau dans le flux de [openSink] (ouvert
     * seulement si le serveur accepte). Rien n'est garde en memoire : avec les photos, l'archive peut peser
     * plusieurs gigaoctets.
     */
    suspend fun exportData(openSink: () -> java.io.OutputStream): DataExport = withContext(io) {
        val token = store.session()?.first ?: return@withContext DataExport.Failed(AccountChangeOutcome.SIGNED_OUT)
        val result = try {
            api.exportData(token, openSink)
        } catch (_: ArchiveWriteException) {
            return@withContext DataExport.WriteFailed
        }
        when (result) {
            is ApiResult.Success -> DataExport.Saved(result.value)
            else -> DataExport.Failed(failure(result))
        }
    }

    private suspend fun withToken(block: (String) -> AccountChangeOutcome): AccountChangeOutcome = withContext(io) {
        val token = store.session()?.first ?: return@withContext AccountChangeOutcome.SIGNED_OUT
        block(token)
    }

    private fun settleChange(result: ApiResult<Unit>): AccountChangeOutcome =
        if (result is ApiResult.Success) AccountChangeOutcome.DONE else failure(result)

    /** Ce que dit un refus. Une session expiree deconnecte le telephone. */
    private fun failure(result: ApiResult<*>): AccountChangeOutcome = when (result) {
        is ApiResult.Success -> AccountChangeOutcome.DONE
        ApiResult.Offline -> AccountChangeOutcome.OFFLINE
        is ApiResult.Refused -> when {
            result.code == "username_taken" -> AccountChangeOutcome.USERNAME_TAKEN
            result.code == "bad_credentials" -> AccountChangeOutcome.WRONG_PASSWORD
            result.code == "password_too_short" -> AccountChangeOutcome.PASSWORD_TOO_SHORT
            result.code == "too_many_requests" || result.status == 429 -> AccountChangeOutcome.TOO_MANY_REQUESTS
            result.status == 401 -> {
                forget()
                AccountChangeOutcome.SIGNED_OUT
            }
            result.status == 426 -> AccountChangeOutcome.UPDATE_REQUIRED
            result.status == 400 -> AccountChangeOutcome.INVALID
            else -> AccountChangeOutcome.FAILED
        }
    }

    /** Une page du site (inscription, mot de passe oublie), a ouvrir dans le navigateur. */
    fun sitePage(path: String): String = api.sitePage(path)

    private fun settle(result: ApiResult<Account>, refusedAs: SignInOutcome): SignInOutcome = when (result) {
        is ApiResult.Success -> {
            val token = result.sessionToken
            if (token == null) {
                SignInOutcome.FAILED
            } else {
                store.saveSession(token, result.value)
                mutableState.value = AccountState.SignedIn(result.value)
                SignInOutcome.SUCCESS
            }
        }
        is ApiResult.Refused -> when (result.status) {
            401 -> refusedAs
            426 -> SignInOutcome.UPDATE_REQUIRED
            else -> SignInOutcome.FAILED
        }
        ApiResult.Offline -> SignInOutcome.OFFLINE
    }

    private fun forget() {
        store.clearSession()
        mutableState.value = AccountState.SignedOut
    }

    private companion object {
        fun queryOf(uri: String): Map<String, String> {
            val query = try {
                URI(uri).rawQuery
            } catch (_: java.net.URISyntaxException) {
                null
            } ?: return emptyMap()
            return query.split('&').mapNotNull { pair ->
                val equals = pair.indexOf('=')
                if (equals <= 0) null
                else pair.substring(0, equals) to URLDecoder.decode(pair.substring(equals + 1), "UTF-8")
            }.toMap()
        }
    }
}
