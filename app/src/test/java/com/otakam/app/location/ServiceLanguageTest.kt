package com.otakam.app.location

import android.app.Application
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.R
import com.otakam.app.data.LocalePrefs
import com.otakam.app.routing.offline.BrouterDownloadService
import com.otakam.app.watch.WatchExportService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Telephone en francais, application en anglais : les notifications des services suivent l'application. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class ServiceLanguageTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val initialLocale = Locale.getDefault()

    @Before fun chooseEnglish() = LocalePrefs.set(context, "en")

    @After fun restoreLanguage() {
        LocalePrefs.set(context, "fr")
        Locale.setDefault(initialLocale)
    }

    private fun <T : Service> service(type: Class<T>): T = Robolectric.buildService(type).get()

    @Test fun `chaque service parle la langue de l'application`() {
        val services = listOf(LocationService::class.java, BrouterDownloadService::class.java, WatchExportService::class.java)
        services.forEach { type ->
            assertEquals(type.simpleName, "en", service(type).resources.configuration.locales[0].language)
        }
        val english = LocalePrefs.wrap(context).getString(R.string.alert_off_track_silence)
        assertEquals(english, service(LocationService::class.java).getString(R.string.alert_off_track_silence))
    }

    /** Un canal deja cree dans l'autre langue change de nom : Android le montre dans ses reglages. */
    @Test fun `le nom du canal suit le changement de langue`() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        fun channelName(): String {
            service(BrouterDownloadService::class.java).ensureChannel()
            return manager.getNotificationChannel("donnees-itineraire").name.toString()
        }
        LocalePrefs.set(context, "fr")
        assertEquals(LocalePrefs.wrap(context).getString(R.string.routing_download_channel_name), channelName())
        LocalePrefs.set(context, "en")
        assertEquals(LocalePrefs.wrap(context).getString(R.string.routing_download_channel_name), channelName())
    }
}
