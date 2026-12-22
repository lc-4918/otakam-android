package com.otakam.app.ui.routes

import androidx.lifecycle.ViewModelProvider
import com.otakam.app.OtakamApp
import com.otakam.app.account.Account
import com.otakam.app.account.AccountStore
import com.otakam.app.account.HttpTransport
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.feedback.FeedbackApi
import com.otakam.app.premium.PremiumStatus
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * La vraie application, moins les trois choses qu'un test JVM ne peut pas subir.
 *
 * Le moteur natif de la carte, qui ne se charge pas sur la JVM. Et le demarrage en tache de fond, dont
 * le semis ecrit les reglages a un moment qu'on ne choisit pas : le test appelle `ensureSeed` lui-meme,
 * puis pose les siens, sans course. Et la verification des zones d'itineraire, qui interroge le serveur.
 *
 * Tout le reste est de production : le depot, la base, les DAO, les reglages.
 *
 * **Une base neuve a chaque test.** Robolectric cree l'application avant chaque methode, mais la base est un
 * singleton : elle passait d'une classe a l'autre, au gre de leur repartition entre les JVM de test. Les
 * traces et les reglages laisses par d'autres classes faisaient echouer un test une passe sur deux.
 *
 * **Et des ViewModel branches sur CETTE application.** La fabrique d'AndroidX garde en statique la premiere
 * application vue : tous les ViewModel suivants de la JVM lisaient les reglages d'un test precedent.
 */
class TestOtakamApp : OtakamApp() {
    override fun onCreate() {
        AppDatabase.forgetInstanceForTest()
        forgetViewModelFactory()
        super.onCreate()
    }

    /** Le champ est prive : s'il change de nom dans une version d'AndroidX, l'echec se dit ici. */
    private fun forgetViewModelFactory() {
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance")
            .apply { isAccessible = true }
            .set(null, null)
    }

    override fun initMapEngine() { /* pas de bibliotheques natives sur la JVM */ }
    override fun decideOnboarding() { /* les tests partent de la carte ; ceux de l'accueil le demandent */ }
    override fun startBackgroundWork() { /* le test decide quand semer */ }
    override fun checkZoneUpdates() { /* pas de serveur sous test */ }

    /** Ce que le serveur repond a un bug ou une suggestion ; sans reponse posee par le test, pas de reseau. */
    var feedbackTransport = HttpTransport { _, _, _, _ -> throw java.io.IOException("pas de reseau sous test") }
    override val feedbackApi by lazy {
        FeedbackApi("https://otakam.test", "1.0", HttpTransport { method, url, headers, body ->
            feedbackTransport.send(method, url, headers, body)
        })
    }

    override fun accountStore() = AccountStore(this, com.otakam.app.account.ReversibleCipher())

    /**
     * Ce que le compte ouvre, pose par le test : ni serveur ni droit au fond sous test. Sans premium par
     * defaut, comme une installation neuve ; [setPremium] ouvre les fonctions premium et les reglages avances.
     */
    private val testPremiumStatus = MutableStateFlow(PremiumStatus())
    override val premiumStatus get() = testPremiumStatus

    fun setPremium(premium: Boolean, watchApp: Boolean = false) {
        testPremiumStatus.value = PremiumStatus(premium = premium, watchApp = watchApp)
    }

    /** Un compte connecte en essai de 7 jours : les fonctions qui s'essaient, pas l'itineraire hors ligne. */
    fun setTrialActive() {
        testPremiumStatus.value = PremiumStatus(signedIn = true, trialActive = true, trialUntilMs = Long.MAX_VALUE)
    }

    /**
     * Un compte administrateur connecte, comme sur le telephone de Luc : l'onglet Parcours n'existe qu'avec lui
     * (cf. SettingsAccess). A appeler avant le premier usage de [accountSession].
     */
    fun signInAsAdministrator() {
        accountStore().saveSession("token-admin", Account(1, "admini", "admin@otakam.com", role = "ADMIN"))
    }
}
