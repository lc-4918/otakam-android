package com.otakam.app.data.sync

import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountState
import com.otakam.app.data.db.AppDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Ce que l'onglet Profil montre de la synchronisation. */
data class SyncState(
    val running: Boolean = false,
    /** Le droit lu au dernier passage ; null : jamais lu. */
    val entitled: Boolean? = null,
    /** La fin du droit, en millisecondes ; null : sans fin, ou inconnue. */
    val until: Long? = null,
    val lastSuccessAt: Long? = null,
    /** Le code de la derniere erreur (cf. SyncEngine) ; null : aucune. */
    val lastError: String? = null,
    val wifiOnly: Boolean = false,
)

/**
 * Le chef d'orchestre de la synchronisation : un seul passage a la fois, les declencheurs, et l'etat que
 * l'ecran lit.
 *
 * Pas connecte, rien ne part. Connecte : un passage a la connexion et au demarrage, 10 s apres chaque
 * modification de la bibliotheque, toutes les 6 heures, et a la demande ("Synchroniser maintenant").
 */
class SyncCoordinator(
    private val database: AppDatabase,
    private val engine: SyncEngine,
    private val store: SyncStore,
    private val session: AccountSession,
    private val scheduler: SyncScheduler,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow(readState(running = false))
    val state: StateFlow<SyncState> = mutableState.asStateFlow()

    private fun readState(running: Boolean): SyncState {
        val entitlement = store.entitlement
        return SyncState(
            running = running, entitled = entitlement?.first, until = entitlement?.second,
            lastSuccessAt = store.lastSuccessAt, lastError = store.lastError, wifiOnly = store.wifiOnly,
        )
    }

    /** Branche les declencheurs ; a appeler une fois, au demarrage de l'application. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            session.state.map { it is AccountState.SignedIn }.distinctUntilChanged().collect { signedIn ->
                if (signedIn) {
                    scheduler.periodic(store.wifiOnly)
                    scheduler.now(store.wifiOnly)
                } else {
                    scheduler.cancel()
                }
                mutableState.value = readState(mutableState.value.running)
            }
        }
        scope.launch {
            // Une modification de plus que la derniere vue : un passage dans 10 s. Les ecritures de la
            // synchronisation elle-meme effacent des marques d'envoi et ne relancent donc rien.
            var latestSeen = Long.MIN_VALUE
            database.layers().lastPendingChange().collect { latest ->
                if (latest == null || latest <= latestSeen) return@collect
                latestSeen = latest
                if (session.state.value is AccountState.SignedIn) scheduler.soon(store.wifiOnly)
            }
        }
    }

    /**
     * Un passage, tout de suite ; attend la fin d'un passage deja en cours. Null : pas connecte.
     *
     * Hors du thread principal quel que soit l'appelant : l'ecran l'appelle depuis ce thread, ou Android
     * interdit le reseau (NetworkOnMainThreadException, qui n'est pas une IOException).
     */
    suspend fun runNow(): SyncOutcome? = withContext(io) {
        mutex.withLock {
            val (token, account) = session.currentSession() ?: return@withContext null
            mutableState.value = readState(running = true)
            val outcome = try {
                engine.run(token, account.id)
            } finally {
                mutableState.value = readState(running = false)
            }
            // La session a expire : la deconnexion garde la bibliotheque telle quelle (cf. AccountSession.refresh).
            if (outcome == SyncOutcome.Unauthorized) session.refresh()
            outcome
        }
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        store.wifiOnly = wifiOnly
        if (session.state.value is AccountState.SignedIn) scheduler.periodic(wifiOnly)
        mutableState.value = readState(mutableState.value.running)
    }

    /** Des modifications attendent-elles l'envoi ? Pour proposer de synchroniser avant de se deconnecter. */
    suspend fun hasPendingChanges(): Boolean = database.layers().pendingCount() > 0

    /**
     * La deconnexion. [keep] : les parcours restent sur le telephone et redeviennent locaux ; sinon ceux du
     * compte s'effacent (la demonstration reste). Dans les deux cas le compte, lui, ne change pas.
     */
    suspend fun signOut(keep: Boolean) {
        scheduler.cancel()
        mutex.withLock {
            if (keep) engine.detachKeeping() else engine.detachErasing()
            store.forget()
        }
        session.signOut()
        mutableState.value = readState(running = false)
    }
}
