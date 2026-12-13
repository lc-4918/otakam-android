package com.tunturo.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OtakamTransitionTest {

    private val release = ReleaseInfo(
        version = "0.51.0", versionCode = 5100, releaseDate = "2026-12-14",
        apkUrl = "https://example.org/otakam-v0.51.0.apk",
        apkUrls = mapOf("arm64-v8a" to "https://example.org/otakam-v0.51.0-arm64-v8a.apk"),
    )

    @Test
    fun saysNothingWhileOtakamIsNotPublished() {
        assertEquals(OtakamTransition.Stage.Silent, OtakamTransition.stage(null, otakamInstalled = false, abis = listOf("arm64-v8a")))
    }

    @Test
    fun offersTheApkOfThisDeviceOnceOtakamIsPublished() {
        assertEquals(
            OtakamTransition.Stage.Install("https://example.org/otakam-v0.51.0-arm64-v8a.apk"),
            OtakamTransition.stage(release, otakamInstalled = false, abis = listOf("arm64-v8a", "armeabi-v7a")),
        )
        assertEquals(
            OtakamTransition.Stage.Install("https://example.org/otakam-v0.51.0.apk"),
            OtakamTransition.stage(release, otakamInstalled = false, abis = listOf("x86_64")),
        )
    }

    @Test
    fun installedOtakamWinsEvenWithoutNetwork() {
        assertEquals(OtakamTransition.Stage.Installed, OtakamTransition.stage(null, otakamInstalled = true, abis = emptyList()))
        assertEquals(OtakamTransition.Stage.Installed, OtakamTransition.stage(release, otakamInstalled = true, abis = emptyList()))
    }

    @Test
    fun readsTheManifestOtakamPublishesOnTheSameRepository() {
        assertTrue(OtakamTransition.MANIFEST_URL.endsWith("/releases/latest/download/otakam-release.json"))
        assertEquals("com.otakam.app", OtakamTransition.OTAKAM_PACKAGE)
    }
}
