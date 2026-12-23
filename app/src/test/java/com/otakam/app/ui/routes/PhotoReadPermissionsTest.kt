package com.otakam.app.ui.routes

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Les permissions de lecture des photos citees par un fichier importe, selon la version d'Android. */
@RunWith(RobolectricTestRunner::class)
class PhotoReadPermissionsTest {

    @Test fun `avant Android 13, la lecture du stockage`() {
        assertEquals(listOf(Manifest.permission.READ_EXTERNAL_STORAGE), photoReadPermissions(32))
    }

    @Test fun `sur Android 13, les images seules`() {
        assertEquals(listOf(Manifest.permission.READ_MEDIA_IMAGES), photoReadPermissions(33))
    }

    /** L'acces complet en tete : c'est lui qui dispense de redemander. */
    @Test fun `depuis Android 14, l'acces partiel se demande avec l'acces complet`() {
        assertEquals(
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED),
            photoReadPermissions(34),
        )
    }

    /** Une permission absente du manifeste est refusee sans que rien ne s'affiche. */
    @Test fun `les permissions demandees sont declarees au manifeste`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val declared = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertTrue(declared.containsAll(photoReadPermissions(34)))
    }
}
