package com.otakam.app.data.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.otakam.app.OtakamApp
import java.util.concurrent.TimeUnit

/**
 * Quand la synchronisation passe, sans l'application ouverte : par WorkManager, qui attend le reseau (le
 * Wi-Fi seul si le reglage le demande) et reprend apres un redemarrage du telephone.
 *
 * - [soon] : 10 s apres une modification, chaque nouvelle modification repoussant l'echeance.
 * - [periodic] : toutes les 6 heures, pour ce qui vient du site ou d'un autre appareil.
 * - [now] : a la connexion et au demarrage.
 */
class SyncScheduler(private val context: Context) {

    private fun workManager(): WorkManager? = try {
        WorkManager.getInstance(context)
    } catch (notReady: IllegalStateException) {
        // Pas de WorkManager (tests JVM) : la synchronisation reste possible a la main.
        Log.w(TAG, "WorkManager indisponible", notReady)
        null
    }

    private fun constraints(wifiOnly: Boolean) = Constraints.Builder()
        .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
        .build()

    fun now(wifiOnly: Boolean) = enqueue(NOW, wifiOnly, delaySeconds = 0, ExistingWorkPolicy.KEEP)

    fun soon(wifiOnly: Boolean) = enqueue(SOON, wifiOnly, delaySeconds = SOON_DELAY_SECONDS, ExistingWorkPolicy.REPLACE)

    private fun enqueue(name: String, wifiOnly: Boolean, delaySeconds: Long, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints(wifiOnly))
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        workManager()?.enqueueUniqueWork(name, policy, request)
    }

    fun periodic(wifiOnly: Boolean) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(PERIOD_HOURS, TimeUnit.HOURS)
            .setConstraints(constraints(wifiOnly))
            .build()
        workManager()?.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel() {
        workManager()?.let { manager -> listOf(NOW, SOON, PERIODIC).forEach(manager::cancelUniqueWork) }
    }

    private companion object {
        const val TAG = "SyncScheduler"
        const val NOW = "sync-now"
        const val SOON = "sync-soon"
        const val PERIODIC = "sync-periodic"
        const val SOON_DELAY_SECONDS = 10L
        const val PERIOD_HOURS = 6L
    }
}

/** Un passage de synchronisation, lance par WorkManager (cf. [SyncScheduler]). */
class SyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val coordinator = (applicationContext as? OtakamApp)?.syncCoordinator ?: return Result.success()
        return when (coordinator.runNow()) {
            // Le serveur injoignable alors que le reseau est la : on reessaie un peu plus tard.
            SyncOutcome.Offline -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
            else -> Result.success()
        }
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}
