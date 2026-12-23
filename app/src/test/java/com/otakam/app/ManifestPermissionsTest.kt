package com.otakam.app

import android.app.Application
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Google Play reserve la lecture des photos aux applications centrees sur elles (cf. CitedPhotos). */
@RunWith(RobolectricTestRunner::class)
class ManifestPermissionsTest {

    @Test fun `aucune permission de lecture des photos ou du stockage`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val declared = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertTrue("android.permission.INTERNET" in declared)
        assertEquals(emptyList<String>(), declared.filter { "READ_MEDIA" in it || "EXTERNAL_STORAGE" in it })
    }
}
