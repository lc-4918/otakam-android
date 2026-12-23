package com.otakam.app

import android.app.Application
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Une application du Play Store ne se met a jour que par lui. Le manifeste de la version publiee est controle a
 * part, a chaque construction (tache checkPlayPermissions).
 */
@RunWith(RobolectricTestRunner::class)
class PlayVariantTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun `la variante du Play Store ne demande pas a installer des applications`() {
        val declared = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertTrue("android.permission.INTERNET" in declared)
        assertEquals(emptyList<String>(), declared.filter { "INSTALL_PACKAGES" in it })
    }

    /** Un service de plus a justifier devant Google, avec sa video (choix de Luc, 2026-12-23). */
    @Test fun `l'envoi a la montre n'y est ni propose ni declare`() {
        assertEquals(false, StoreFeatures.WATCH_SEND)
        val packageInfo = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES)
        assertEquals(emptyList<String>(), packageInfo.requestedPermissions.orEmpty().filter { "BLUETOOTH" in it })
        assertEquals(emptyList<String>(), packageInfo.services.orEmpty().map { it.name }.filter { "watch" in it })
    }

    @Test fun `le mecanisme de mise a jour n'y est pas compile`() {
        assertEquals("play", BuildConfig.FLAVOR)
        listOf("UpdateManager", "UpdateInstaller", "UpdateDone", "UpdateInstallReceiver").forEach { name ->
            assertThrows(ClassNotFoundException::class.java) { Class.forName("com.otakam.app.update.$name") }
        }
    }
}
