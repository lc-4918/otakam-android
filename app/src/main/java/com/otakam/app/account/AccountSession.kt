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

/** L'issue d'une suppression de compte. */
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
