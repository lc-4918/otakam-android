package com.otakam.app

import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.sync.AndroidPhotoCompressor
import com.otakam.app.data.sync.SyncApi
import com.otakam.app.data.sync.SyncCoordinator
import com.otakam.app.data.sync.SyncEngine
import com.otakam.app.data.sync.SyncPhotos
import com.otakam.app.data.sync.SyncScheduler
import com.otakam.app.data.sync.SyncStore
import com.otakam.app.routing.BrouterLocal
import com.otakam.app.routing.offline.BrouterDownloadService
import com.otakam.app.routing.offline.BrouterDownloads
import com.otakam.app.routing.offline.ZoneUpdateCheck
import com.otakam.app.routing.offline.BrouterSegments
import android.app.Application
import android.content.Context
import coil3.ImageLoader
import com.otakam.app.map.FlagStore
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.GifDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.svg.SvgDecoder
import com.otakam.app.account.AccountApi
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountState
import com.otakam.app.account.AccountStore
import com.otakam.app.basemap.BasemapAccess
import com.otakam.app.basemap.BasemapAccessApi
import com.otakam.app.basemap.DeviceIdentity
import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.basemap.PreferencesBasemapAccessStore
import com.otakam.app.basemap.TileTokenInterceptor
import com.otakam.app.basemap.offline.AndroidKeystoreVault
import com.otakam.app.basemap.offline.OfflineTileInterceptor
import com.otakam.app.basemap.offline.OfflineZoneDownloader
import com.otakam.app.map.AmbientCache
import com.otakam.app.basemap.offline.OfflineZoneStore
import com.otakam.app.basemap.offline.PublicFileCache
import com.otakam.app.data.LocalePrefs
import com.otakam.app.data.repo.LocalImagePath
import com.otakam.app.data.repo.OtakamRepository
import com.otakam.app.location.RecordingSession
import com.otakam.app.location.TrackRecorder
import com.otakam.app.map.offline.TileHttp
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import com.otakam.app.premium.PremiumStatus
import org.maplibre.android.module.http.HttpRequestUtil
import com.otakam.app.ui.onboarding.OnboardingPrefs
import com.otakam.app.update.AppUpdates
import com.otakam.app.watch.WatchExportService
import com.otakam.app.watch.WatchExportSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre

/**
 * Ouverte, avec deux points d'entree separes du reste : c'est ce qui permet a un test d'interface de
 * monter la VRAIE application - meme depot, memes reglages, meme ViewModel - sans les deux choses qui
 * l'en empechaient.
 *
 * [initMapEngine] isole le seul appel natif : les bibliotheques de MapLibre ne se chargent pas sur la JVM
 * (cf. `MapSurface`).
 *
 * [startBackgroundWork] isole ce que le demarrage lance en tache de fond. Le semis y ecrit les reglages
 * s'ils manquent, sur un autre thread et a un moment qu'on ne choisit pas : un test qui pose les siens
 * juste apres court contre lui, et perd une fois sur dix. Le test appelle donc `ensureSeed` lui-meme,
 * puis ecrit - dans cet ordre, et sans course.
 */
open class OtakamApp : Application(), SingletonImageLoader.Factory {
    lateinit var repository: OtakamRepository
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Les donnees de BRouter pour le calcul hors ligne, et leur file de telechargement.
     *
     * Ici et non dans un ecran : un transfert de deux cents megaoctets doit survivre a l'ecran qui l'a
     * lance, et les reglages comme le telechargement d'une zone passent par la meme file (cf.
     * BrouterDownloads).
     */
    val brouterData: BrouterDownloads by lazy {
        BrouterDownloads(BrouterSegments({ BrouterLocal.segmentDir(this) }), scope,
            onBusy = { BrouterDownloadService.start(this) })
    }

    /**
     * L'envoi de tuiles vers la montre Garmin. Ici pour la meme raison que [brouterData] : il doit survivre
     * a l'ecran qui l'a lance, le temps qu'on passe sur la montre.
     */
    val watchExport: WatchExportSession by lazy {
        WatchExportSession(scope, onStarted = { WatchExportService.start(this) })
    }

    /**
     * Les gestes de l'enregistrement de trace et le rangement des parcours. Ici pour la raison de
     * [brouterData] : la pause peut venir de la notification, sans ecran, et le parcours doit se ranger.
     */
    val recordingSession: RecordingSession by lazy { RecordingSession(this, repository, scope) }

    /**
     * Le compte Otakam. Pas connecte, l'application reste entierement locale (cf. AccountSession). La
     * version envoyee au serveur est celle du tag, sans le suffixe "-debug" qu'il ne saurait pas lire.
     */
    val accountSession: AccountSession by lazy {
        AccountSession(
            AccountApi(BuildConfig.OTAKAM_SERVER_URL, BuildConfig.VERSION_NAME.substringBefore('-')),
            accountStore(),
            redirectUri = "${BuildConfig.APPLICATION_ID}:/oauth",
            profileImages = profileImageStore,
        )
    }

    /** La photo de profil (copie de celle du compte) et l'image de fond, sur ce telephone seulement. */
    val profileImageStore: com.otakam.app.account.ProfileImageStore by lazy {
        com.otakam.app.account.ProfileImageStore(java.io.File(filesDir, "profile_images"))
    }

    /** Le stockage de la session ; les tests JVM, sans Keystore, en donnent un autre chiffrement. */
    protected open fun accountStore(): AccountStore = AccountStore(this)

    /**
     * La synchronisation des parcours avec le compte (cf. SyncCoordinator) : rien ne part sans connexion ni
     * abonnement.
     */
    val syncCoordinator: SyncCoordinator by lazy {
        val store = SyncStore(this)
        val engine = SyncEngine(
            database = AppDatabase.get(this),
            api = SyncApi(BuildConfig.OTAKAM_SERVER_URL, BuildConfig.VERSION_NAME.substringBefore('-')),
            store = store,
            files = repository,
            photos = SyncPhotos(java.io.File(filesDir, "images"), store, AndroidPhotoCompressor),
        )
        SyncCoordinator(AppDatabase.get(this), engine, store, accountSession, SyncScheduler(this))
    }

    /** Les bugs et suggestions, publies en issues du depot par le serveur. */
    open val feedbackApi: com.otakam.app.feedback.FeedbackApi by lazy {
        com.otakam.app.feedback.FeedbackApi(
            BuildConfig.OTAKAM_SERVER_URL, BuildConfig.VERSION_NAME.substringBefore('-'))
    }

    /** Publier une trace sur otakam.com (premium, sans essai), la mettre a jour, la retirer. */
    val layerPublisher: com.otakam.app.data.publication.LayerPublisher by lazy {
        com.otakam.app.data.publication.LayerPublisher(
            api = com.otakam.app.data.publication.PublicationApi(
                BuildConfig.OTAKAM_SERVER_URL, BuildConfig.VERSION_NAME.substringBefore('-')),
            layers = AppDatabase.get(this).layers(),
            files = repository,
            token = { accountSession.currentSession()?.first },
        )
    }

    private val publicationApi by lazy {
        com.otakam.app.data.publication.PublicationApi(
            BuildConfig.OTAKAM_SERVER_URL, BuildConfig.VERSION_NAME.substringBefore('-'))
    }

    /** La fiche d'une trace de la Communaute : son trace complet et le signalement. */
    val communityTrackService: com.otakam.app.data.publication.CommunityTrackService by lazy {
        com.otakam.app.data.publication.CommunityTrackService(publicationApi) { accountSession.currentSession()?.first }
    }

    /**
     * Le droit au fond Otakam (gratuit pour tous, compte premium reconnu) et le jeton que la carte joint a ses
     * tuiles (cf. basemap/BasemapAccess, TM-22).
     */
    val basemapAccess: BasemapAccess by lazy {
        BasemapAccess(
            api = BasemapAccessApi(BuildConfig.OTAKAM_SERVER_URL, BuildConfig.VERSION_NAME.substringBefore('-')),
            store = PreferencesBasemapAccessStore(this),
            deviceId = { DeviceIdentity.of(this) },
            session = { accountSession.currentSession()?.first },
            offlineZones = offlineZones,
        )
    }

    /**
     * Ce que le compte ouvre : le premium (d'apres le droit au fond, que le serveur donne) et l'application
     * de la montre (d'apres le compte). Ouverte pour que les tests d'ecran posent le leur.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    open val premiumStatus: StateFlow<PremiumStatus> by lazy {
        combine(basemapAccess.state, accountSession.state) { access, account -> access to account }
            .transformLatest { (access, account) ->
                emit(PremiumStatus.of(access, account, System.currentTimeMillis()))
                // L'essai se ferme a son heure, application ouverte ou non.
                val trialEnd = PremiumStatus.trialEndOf(account)
                val now = System.currentTimeMillis()
                if (trialEnd != null && trialEnd > now) {
                    kotlinx.coroutines.delay(trialEnd - now + 1)
                    emit(PremiumStatus.of(access, account, System.currentTimeMillis()))
                }
            }
            .stateIn(
            scope, SharingStarted.Eagerly,
            PremiumStatus.of(basemapAccess.state.value, accountSession.state.value, System.currentTimeMillis()),
        )
    }

    /**
     * Les zones hors ligne du fond Otakam (TL-16) : tuiles chiffrees, cle enveloppee par le Keystore jusqu'a la
     * fin du droit.
     */
    val offlineZones: OfflineZoneStore by lazy {
        OfflineZoneStore(java.io.File(filesDir, "otakam_offline"), AndroidKeystoreVault())
    }

    /** Les TileJSON du fond et les polices de la carte, gardes pour le hors ligne. */
    val mapPublicCopies: PublicFileCache by lazy { PublicFileCache(java.io.File(filesDir, "map_public_copies")) }

    /** Le telechargement des zones du fond Otakam ; les fichiers publics passent par le client de la carte. */
    val offlineZoneDownloader: OfflineZoneDownloader by lazy {
        OfflineZoneDownloader(
            serverUrl = BuildConfig.OTAKAM_SERVER_URL,
            token = { basemapAccess.currentToken() },
            zoneGrant = { basemapAccess.zoneGrant(it) },
            store = offlineZones,
            prefetch = { url ->
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    mapHttpClient.newCall(okhttp3.Request.Builder().url(url).build()).execute().close()
                }
            },
        )
    }

    /**
     * Le retour du navigateur apres Google ou Apple. Dans la portee de l'application et non de l'activite :
     * une rotation pendant l'echange ne doit pas l'interrompre, le code ne sert qu'une fois.
     */
    fun handleAccountReturn(uri: String) {
        scope.launch { accountSession.handleExternalReturn(uri) }
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocalePrefs.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        initMapEngine()
        // Avant que la base ne s'ouvre : son absence dit l'installation neuve.
        decideOnboarding()
        repository = OtakamRepository(this)
        // L'enregistrement de trace repris du disque AVANT que quiconque le lise : la carte qui s'ouvre
        // doit retrouver le bouton dans l'etat ou on l'a laisse (cf. TrackRecorder).
        TrackRecorder.attach(filesDir)
        // Les chemins d'images d'une sauvegarde Trailog designent le dossier de Trailog (cf. LocalImagePath).
        LocalImagePath.imagesDirectory = java.io.File(filesDir, "images")
        // Les drapeaux livres, et le dossier de ceux qu'une carte importee fait telecharger (cf. FlagStore).
        FlagStore.init(
            bundled = assets.list("flags").orEmpty().map { it.removeSuffix(".svg") }.toSet(),
            directory = java.io.File(filesDir, "flags"),
        )
        // Les styles des fonds vectoriels, gardes pour s'afficher hors connexion.
        com.otakam.app.map.VectorStyleStore.directory = java.io.File(filesDir, "vector_styles")
        startBackgroundWork()
    }

    /** L'accueil est-il a montrer (installation, nouvelle version) ? Ouverte : les tests d'ecran partent de la carte. */
    protected open fun decideOnboarding() =
        OnboardingPrefs.decide(this, databaseExists = getDatabasePath(AppDatabase.FILE_NAME).exists(),
            versionCode = BuildConfig.VERSION_CODE)

    /** Ce que le demarrage lance en tache de fond. Separee et ouverte : voir la note de classe. */
    protected open fun startBackgroundWork() {
        scope.launch {
            repository.ensureSeed()  // providers + réglages au 1er lancement
            runCatching { repository.downloadMissingFlags() }
        }
        scope.launch { AppUpdates.sweepDownloads(this@OtakamApp) }
        // Le compte relu au lancement : pseudonyme ou adresse changes sur le site, session expiree.
        accountRefreshedAtMs = android.os.SystemClock.elapsedRealtime()
        scope.launch { runCatching { accountSession.refresh() } }
        // La photo de profil suit le compte : a la connexion, et quand il est relu avec une autre photo.
        scope.launch {
            accountSession.state.map { (it as? AccountState.SignedIn)?.account?.let { account -> account.id to account.avatar } }
                .distinctUntilChanged()
                .collectLatest { runCatching { accountSession.syncAvatar() } }
        }
        // Les declencheurs de la synchronisation des parcours : connexion, demarrage, modifications.
        syncCoordinator.start(scope)
        // Le droit au fond Otakam, relu au lancement et a chaque connexion ou deconnexion du compte. A la fin du
        // droit, le cache de tuiles de MapLibre est vide : il garde en clair ce qu'il a affiche du fond Otakam (en
        // ligne ou depuis une zone), que la carte montrerait encore hors ligne. Les autres fonds y passent aussi et
        // s'y remettent a l'usage (choix de Luc, 2026-12-14). Le vidage passe par le fil principal (MapLibre).
        basemapAccess.start(scope, accountSession.state.map { (it as? AccountState.SignedIn)?.account?.id }) {
            scope.launch(Dispatchers.Main) { AmbientCache.clear(this@OtakamApp) {} }
        }
        // Un telechargement de donnees d'itineraire interrompu par l'arret de l'application reprend au
        // lancement suivant (cf. BrouterDownloadService). Sous garde dans le service : un demarrage refuse
        // en arriere-plan ne fait que remettre la reprise a plus tard.
        scope.launch { if (brouterData.hasPendingOnDisk()) BrouterDownloadService.start(this@OtakamApp) }
    }

    @Volatile private var accountRefreshedAtMs = Long.MIN_VALUE / 2

    /**
     * Retour a l'ecran : le compte relu, pour montrer une photo ou un pseudonyme changes entre-temps sur le site.
     * Au plus une fois par minute : le selecteur de photos ou une permission font aussi quitter l'ecran.
     */
    fun refreshAccountIfStale() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - accountRefreshedAtMs < ACCOUNT_REFRESH_INTERVAL_MS) return
        accountRefreshedAtMs = now
        scope.launch { runCatching { accountSession.refresh() } }
    }

    /** Retour a l'ecran : les telechargements qu'Android avait interrompus reprennent (cf. BrouterDownloads.pauseAll). */
    fun resumePausedDownloads() {
        scope.launch { if (brouterData.hasPausedZones()) BrouterDownloadService.start(this@OtakamApp) }
    }

    /**
     * Les zones d'itineraire telechargees ont-elles une mise a jour : au lancement de l'ecran, au plus une
     * fois par jour (cf. ZoneUpdateCheck). Ouverte : un test JVM n'interroge pas le serveur.
     */
    open fun checkZoneUpdates() {
        scope.launch { runCatching { ZoneUpdateCheck.runIfDue(this@OtakamApp, brouterData) } }
    }

    /** Init du SDK carte. Separe et ouverte : voir la note de classe. */
    protected open fun initMapEngine() {
        MapLibre.getInstance(this)
        HttpRequestUtil.setOkHttpClient(mapHttpClient)
        // Hors reseau, MapLibre ne lance plus aucune lecture : les tuiles d'une zone du fond Otakam, servies par
        // OfflineTileInterceptor, ne lui parviendraient jamais. Tant qu'une zone existe, il se croit connecte.
        scope.launch(Dispatchers.Main) {
            offlineZones.zones.collect { MapLibre.setConnected(OfflineZoneStore.mapConnectivityOverride(it)) }
        }
    }

    /**
     * Le client HTTP de la carte : celui de MapLibre (vingt requetes au plus par serveur), plus les zones hors
     * ligne du fond Otakam et son jeton sur ses seules tuiles.
     */
    private val mapHttpClient: OkHttpClient by lazy { buildMapHttpClient() }

    private fun buildMapHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = 20 })
        // Avant le jeton : une tuile d'une zone hors ligne ne part pas sur le reseau.
        .addInterceptor(OfflineTileInterceptor(offlineZones, mapPublicCopies))
        .addInterceptor(
            TileTokenInterceptor(
                OtakamBasemap.tokenPrefixes(BuildConfig.OTAKAM_SERVER_URL),
                token = { basemapAccess.currentToken() },
                onRefused = { basemapAccess.onTileRefused(it) },
            ),
        )
        .build()

    /** Wikimedia refuse (403) le nom par defaut d'OkHttp : on s'y presente comme aux serveurs de tuiles. */
    private fun imageHttpClient() = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val isWikimedia = request.url.host.endsWith("wikimedia.org")
        chain.proceed(
            if (isWikimedia) request.newBuilder().header("User-Agent", TileHttp.USER_AGENT).build() else request,
        )
    }.build()

    /** Loader d'images partagé (avatar + champs image des infobulles) : SVG, GIF, chargement réseau. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
                add(GifDecoder.Factory())
                add(OkHttpNetworkFetcherFactory(callFactory = { imageHttpClient() }))
            }
            .build()

    private companion object {
        const val ACCOUNT_REFRESH_INTERVAL_MS = 60_000L
    }
}
