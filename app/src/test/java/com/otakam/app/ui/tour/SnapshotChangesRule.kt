package com.otakam.app.ui.tour

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.rules.ExternalResource
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Annonce a Compose les etats modifies hors de la composition, comme il le fait lui-meme sur un telephone.
 *
 * Compose confie cette annonce a un objet unique par processus, qui passe par la file de messages principale.
 * Robolectric vide cette file entre deux classes de tests : si une annonce s'y trouvait, l'objet l'attend pour
 * toujours et n'en envoie plus d'autre. L'ecran ne se stabilise alors jamais, et le test echoue au bout de 60 s.
 */
class SnapshotChangesRule : ExternalResource() {
    private val announced = AtomicBoolean(false)
    private var observer: AutoCloseable? = null

    override fun before() {
        val mainHandler = Handler(Looper.getMainLooper())
        val handle = Snapshot.registerGlobalWriteObserver {
            if (announced.compareAndSet(false, true)) mainHandler.post {
                announced.set(false)
                Snapshot.sendApplyNotifications()
            }
        }
        observer = AutoCloseable { handle.dispose() }
        Snapshot.sendApplyNotifications()
    }

    override fun after() {
        observer?.close()
    }
}
