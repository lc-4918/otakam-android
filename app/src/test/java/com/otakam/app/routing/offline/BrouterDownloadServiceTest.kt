package com.otakam.app.routing.offline

import android.app.Notification
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.ui.routes.TestOtakamApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Google demande qu'un service au premier plan puisse etre arrete par l'utilisateur, et Android 15 qu'il cede a l'heure dite. */
@RunWith(RobolectricTestRunner::class)
@Config(application = TestOtakamApp::class)
class BrouterDownloadServiceTest {

    private val app = ApplicationProvider.getApplicationContext<TestOtakamApp>()
    private val service = Robolectric.buildService(BrouterDownloadService::class.java).create()

    @Test fun `la notification propose d'arreter le telechargement`() {
        service.get().onStartCommand(Intent(app, BrouterDownloadService::class.java), 0, 1)
        val notification: Notification = shadowOf(service.get()).lastForegroundNotification
        assertEquals(app.getString(R.string.routing_download_stop), notification.actions.single().title.toString())
        val stopIntent = shadowOf(notification.actions.single().actionIntent).savedIntent
        assertEquals(BrouterDownloadService.ACTION_STOP, stopIntent.action)
    }

    @Test fun `au bout du temps accorde, le service s'arrete`() {
        service.get().onTimeout(1, 0)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }
}
