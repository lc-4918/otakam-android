package com.otakam.app.basemap

import com.otakam.app.account.ApiResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.format.DateTimeParseException

/** D'ou vient le droit au fond Otakam. */
enum class BasemapRight { PREMIUM, TRIAL, NONE }

/**
 * Le droit au fond Otakam tel que l'application le connait.
 *
 * @param untilMs la fin du droit ; nulle sans fin, ou sans droit
 * @param trialAvailable vrai si ce telephone n'a jamais lance son essai
 * @param tokenRevision augmente quand un jeton refuse par le serveur est remplace : la carte se redessine
 *   pour redemander les tuiles refusees
 */
data class BasemapAccessState(
    val right: BasemapRight = BasemapRight.NONE,
    val untilMs: Long? = null,
    val trialAvailable: Boolean = true,
    val tokenRevision: Int = 0,
) {
    fun entitledAt(nowMs: Long): Boolean = right != BasemapRight.NONE && (untilMs == null || untilMs > nowMs)

    /** Les jours d'essai qui restent, entames compris ; null hors essai. */
    fun trialDaysLeft(nowMs: Long): Int? {
        if (right != BasemapRight.TRIAL || untilMs == null || untilMs <= nowMs) return null
        return ((untilMs - nowMs + DAY_MS - 1) / DAY_MS).toInt()
    }

    private companion object {
        const val DAY_MS = 24L * 3600 * 1000
    }
}

/** L'issue du bouton "Essayer 7 jours". */
enum class TrialOutcome {
    STARTED,
    /** L'essai de ce telephone a deja servi. */
    ALREADY_USED,
    /** L'application n'est pas reconnue comme authentique (installee hors du Play Store, telephone modifie). */
    NOT_GENUINE,
    /** Le serveur ne peut pas verifier l'application pour le moment. */
    UNAVAILABLE,
    OFFLINE,
    FAILED,
}

/** L'attestation de l'application authentique : le jeton de Google pour ce defi, ou null s'il n'a pas pu etre obtenu. */
fun interface IntegrityAttestor {
    suspend fun attest(nonce: String): String?
}

/**
 * Le droit au fond Otakam et le jeton de tuiles qui va avec (TM-22).
 *
 * Rien ne se decide ici : le serveur dit le droit, et c'est son jeton qui ouvre les tuiles. Ce qui est garde
 * sur le telephone ne sert qu'a afficher la carte avant sa reponse. Une application modifiee peut changer
 * l'affichage, pas obtenir de jeton : l'essai exige l'attestation de Google, un compte premium sa session.
 *
 * Le jeton dure quelques heures ; il se renouvelle avant sa fin (cf. [start]), et aussitot si une tuile est
 * refusee.
 */
class BasemapAccess(
    private val api: BasemapAccessApi,
    private val store: BasemapAccessStore,
    private val deviceId: () -> String,
    /** La session du compte connecte, ou null. */
    private val session: () -> String?,
    private val attestor: IntegrityAttestor,
    private val nowMs: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val saved = store.load()
    private val mutableState = MutableStateFlow(
        saved?.let { BasemapAccessState(it.right, it.untilMs, it.trialAvailable) } ?: BasemapAccessState(),
    )
    val state: StateFlow<BasemapAccessState> = mutableState.asStateFlow()

    @Volatile private var token: String? = saved?.token
    @Volatile private var tokenExpiresAtMs: Long? = saved?.tokenExpiresAtMs
    private val mutex = Mutex()
    private val refusals = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Le jeton a joindre aux tuiles, s'il est encore valable et le droit en cours ; null sinon. */
    fun currentToken(): String? {
        val now = nowMs()
        val current = token ?: return null
        val expiresAt = tokenExpiresAtMs ?: return null
        return current.takeIf { expiresAt > now && state.value.entitledAt(now) }
    }

    /** Ce que le serveur dit du droit, puis un jeton s'il en faut un. Hors ligne, le dernier etat connu reste. */
    suspend fun refresh() = withContext(io) {
        mutex.withLock {
            val answer = api.status(deviceId(), session())
            if (answer is ApiResult.Success) apply(answer.value)
            if (state.value.entitledAt(nowMs())) fetchTokenIfDue() else dropToken()
        }
    }

    /** Lance l'essai de 7 jours de ce telephone (bouton "Essayer 7 jours"). */
    suspend fun startTrial(): TrialOutcome = withContext(io) {
        mutex.withLock {
            val device = deviceId()
            val nonce = when (val challenge = api.challenge(device)) {
                is ApiResult.Success -> challenge.value
                ApiResult.Offline -> return@withLock TrialOutcome.OFFLINE
                is ApiResult.Refused -> return@withLock TrialOutcome.FAILED
            }
            when (val answer = api.startTrial(device, nonce, attestor.attest(nonce), session())) {
                is ApiResult.Success -> {
                    apply(answer.value)
                    TrialOutcome.STARTED
                }
                ApiResult.Offline -> TrialOutcome.OFFLINE
                is ApiResult.Refused -> when (answer.code) {
                    "trial_used" -> {
                        mutableState.update { it.copy(trialAvailable = false) }
                        save()
                        TrialOutcome.ALREADY_USED
                    }
                    "device_not_genuine", "invalid_challenge" -> TrialOutcome.NOT_GENUINE
                    "integrity_unavailable" -> TrialOutcome.UNAVAILABLE
                    else -> TrialOutcome.FAILED
                }
            }
        }
    }

    /**
     * Renouvelle le jeton s'il manque ou finit bientot. Un droit arrive a sa fin, meme hors ligne, se ferme ici :
     * la carte quitte le fond Otakam sans attendre le serveur.
     */
    suspend fun renewIfDue() = withContext(io) {
        mutex.withLock {
            if (state.value.entitledAt(nowMs())) {
                fetchTokenIfDue()
            } else if (state.value.right != BasemapRight.NONE) {
                mutableState.update { it.copy(right = BasemapRight.NONE, untilMs = null) }
                dropToken()
            }
        }
    }

    /**
     * Une tuile lue avec [usedToken] a ete refusee (401) : ce jeton n'est plus bon. Appelee depuis le fil
     * reseau de la carte : elle ne fait que le signaler, [start] s'occupe du reste.
     */
    fun onTileRefused(usedToken: String) {
        if (usedToken == token) refusals.tryEmit(usedToken)
    }

    /**
     * Les declencheurs : chaque changement de compte (et le lancement), un controle regulier du jeton, et les
     * refus de tuiles.
     */
    fun start(scope: CoroutineScope, accountChanges: Flow<Any?>) {
        scope.launch { accountChanges.distinctUntilChanged().collect { runCatching { refresh() } } }
        scope.launch {
            while (isActive) {
                delay(CHECK_INTERVAL_MS)
                runCatching { renewIfDue() }
            }
        }
        scope.launch {
            refusals.collect { refused ->
                runCatching { replaceRefused(refused) }
                // Une rafale de tuiles refusees ne relance pas l'attestation a chaque fois.
                delay(REFUSAL_PAUSE_MS)
            }
        }
    }

    internal suspend fun replaceRefused(refused: String) = withContext(io) {
        mutex.withLock {
            if (refused != token) return@withLock
            tokenExpiresAtMs = 0
            if (state.value.entitledAt(nowMs()) && fetchToken()) {
                mutableState.update { it.copy(tokenRevision = it.tokenRevision + 1) }
            }
        }
    }

    private suspend fun fetchTokenIfDue() {
        val expiresAt = tokenExpiresAtMs
        if (token != null && expiresAt != null && expiresAt - nowMs() > RENEW_BEFORE_MS) return
        fetchToken()
    }

    /** Vrai si un jeton neuf est arrive. L'essai exige une attestation fraiche ; un compte premium s'en passe. */
    private suspend fun fetchToken(): Boolean {
        val device = deviceId()
        var nonce: String? = null
        var integrity: String? = null
        if (state.value.right != BasemapRight.PREMIUM) {
            nonce = (api.challenge(device) as? ApiResult.Success)?.value ?: return false
            integrity = attestor.attest(nonce)
        }
        return when (val answer = api.token(device, nonce, integrity, session())) {
            is ApiResult.Success -> {
                apply(answer.value)
                true
            }
            is ApiResult.Refused -> {
                if (answer.code == "basemap_not_entitled") {
                    mutableState.update { it.copy(right = BasemapRight.NONE, untilMs = null) }
                    dropToken()
                }
                false
            }
            ApiResult.Offline -> false
        }
    }

    private fun apply(grant: AccessGrant) {
        val right = BasemapRight.entries.firstOrNull { it.name == grant.access } ?: BasemapRight.NONE
        mutableState.update { it.copy(right = right, untilMs = epochMs(grant.until), trialAvailable = grant.trialAvailable) }
        if (grant.token != null) {
            token = grant.token
            tokenExpiresAtMs = epochMs(grant.tokenExpiresAt) ?: 0
        }
        if (right == BasemapRight.NONE) dropToken() else save()
    }

    private fun dropToken() {
        token = null
        tokenExpiresAtMs = null
        save()
    }

    private fun save() {
        val current = state.value
        store.save(BasemapAccessStore.Saved(current.right, current.untilMs, current.trialAvailable, token, tokenExpiresAtMs))
    }

    private fun epochMs(iso: String?): Long? = iso?.let {
        try {
            Instant.parse(it).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    internal companion object {
        /** Un jeton qui finit dans moins d'une demi-heure se renouvelle. */
        const val RENEW_BEFORE_MS = 30L * 60 * 1000
        const val CHECK_INTERVAL_MS = 5L * 60 * 1000
        const val REFUSAL_PAUSE_MS = 30_000L
    }
}
