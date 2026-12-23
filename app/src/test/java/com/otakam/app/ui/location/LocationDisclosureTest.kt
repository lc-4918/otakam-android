package com.otakam.app.ui.location

import android.Manifest
import android.app.Application
import android.content.Context
import android.location.LocationManager
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import com.otakam.app.R
import com.otakam.app.location.LocationHub
import com.otakam.app.ui.components.MapController
import com.otakam.app.ui.tour.SnapshotChangesRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Google veut l'usage de la position explique dans l'application, juste avant la demande d'Android. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LocationDisclosureTest {

    @get:Rule(order = 0) val snapshotChanges = SnapshotChangesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val requested = mutableListOf<String>()
    private lateinit var controls: LocationControls
    private var actionCount = 0

    @Before fun createControls() {
        controls = newControls()
    }

    private fun newControls(): LocationControls {
        val locationManager = compose.activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        shadowOf(locationManager).setLocationEnabled(true)
        return LocationControls(compose.activity, MapController(), locationManager,
            mutableStateOf(false), mutableStateOf<LocationHub.Fix?>(null)).apply {
            locationPermissionLauncher = object : ActivityResultLauncher<String>() {
                override val contract: ActivityResultContract<String, *> = ActivityResultContracts.RequestPermission()
                override fun launch(input: String, options: ActivityOptionsCompat?) { requested += input }
                override fun unregister() = Unit
            }
            refreshSensorEnabled()
        }
    }

    private fun showDialog() = compose.setContent {
        if (controls.showPermissionDisclosure) {
            LocationDisclosureDialog(controls::acceptPermissionDisclosure, controls::declinePermissionDisclosure)
        }
    }

    @Test fun `la demande d'Android ne part qu'apres Continuer`() {
        showDialog()
        controls.withLocationPermission { actionCount++ }
        compose.onNodeWithText(compose.activity.getString(R.string.location_disclosure_title)).assertExists()
        assertEquals(emptyList<String>(), requested)
        compose.onNodeWithText(compose.activity.getString(R.string.action_continue)).performClick()
        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), requested)
        controls.onPermissionResult(true)
        assertEquals(1, actionCount)
    }

    @Test fun `Plus tard ne demande rien, et la boite ne revient pas toute seule`() {
        showDialog()
        controls.startAutomatically()
        assertTrue(controls.showPermissionDisclosure)
        compose.onNodeWithText(compose.activity.getString(R.string.update_action_later)).performClick()
        assertEquals(emptyList<String>(), requested)

        controls = newControls()
        controls.startAutomatically()
        assertFalse("au lancement suivant", controls.showPermissionDisclosure)
        controls.withLocationPermission { actionCount++ }
        assertTrue("un geste la rouvre", controls.showPermissionDisclosure)
        assertEquals(0, actionCount)
    }
}
