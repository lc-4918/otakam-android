package com.otakam.app.help

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import com.otakam.app.OtakamApp
import com.otakam.app.premium.PremiumStatus
import com.otakam.app.ui.onboarding.OnboardingPrefs
import kotlinx.coroutines.flow.MutableStateFlow

/** Lance l'application des captures a la place de la vraie. Choisi par -PhelpCapture (cf. build.gradle.kts). */
class HelpCaptureRunner : AndroidJUnitRunner() {
    override fun newApplication(loader: ClassLoader, className: String, context: Context): Application =
        super.newApplication(loader, HelpCaptureApp::class.java.name, context)
}

/** L'application, avec un statut premium que le scenario choisit : aucun compte reel n'est necessaire. */
class HelpCaptureApp : OtakamApp() {
    private val chosenStatus = MutableStateFlow(PremiumStatus())
    override val premiumStatus get() = chosenStatus

    fun setPremium(premium: Boolean, watchApp: Boolean = false) {
        chosenStatus.value = PremiumStatus(premium = premium, watchApp = watchApp, signedIn = premium)
    }

    /** Les captures partent de la carte ; celles de l'accueil le demandent (cf. [showOnboarding]). */
    override fun decideOnboarding() = OnboardingPrefs.markDone(this)

    fun showOnboarding() {
        getSharedPreferences("onboarding_prefs", Context.MODE_PRIVATE).edit().putBoolean("pending", true).commit()
    }

    override fun checkZoneUpdates() = Unit
}
