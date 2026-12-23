import com.android.build.api.artifact.SingleArtifact

plugins {
    alias(libs.plugins.android.application)
    jacoco
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Version dérivée du tag git (cf. WORKFLOW.md §4 : tag vMAJOR.MINOR.PATCH avant release) plutôt
// que codée en dur, sinon toutes les releases se déclarent avec le même versionCode/versionName
// (cassant la mise à jour Android et empêchant toute publication sur un store).
// Sur un commit exactement taggé (déclencheur de la CI release), "git describe" rend le tag brut
// ("v1.2.0") ; sinon un identifiant descriptif ("v1.2.0-3-g413b197") utile pour les builds de dev.
fun gitDescribe(): String = try {
    val process = ProcessBuilder("git", "describe", "--tags", "--always", "--dirty")
        .directory(rootDir)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().readText().trim()
    process.waitFor()
    output.ifBlank { "v0.0.0" }
} catch (e: Exception) {
    "v0.0.0"
}

val gitVersion = gitDescribe()
val semver = Regex("""^v?(\d+)\.(\d+)\.(\d+)""").find(gitVersion)
val appVersionCode = semver?.destructured?.let { (maj, min, patch) ->
    maj.toInt() * 10_000 + min.toInt() * 100 + patch.toInt()
} ?: 1
val appVersionName = gitVersion.removePrefix("v")

android {
    namespace = "com.otakam.app"
    compileSdk = 36
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "com.otakam.app"
        minSdk = 24
        targetSdk = 36
        versionCode = appVersionCode.coerceAtLeast(1)
        versionName = appVersionName
        vectorDrawables { useSupportLibrary = true }
        // Le serveur des comptes (cf. account/AccountApi). Pour essayer un serveur local :
        // ./gradlew installDebug -PotakamServerUrl=http://10.0.2.2:8080 (et autoriser le http dans
        // network_security_config le temps de l'essai).
        val serverUrl = (project.findProperty("otakamServerUrl") as String?) ?: "https://otakam.com"
        buildConfigField("String", "OTAKAM_SERVER_URL", "\"$serverUrl\"")
    }

    // Signature du build release pilotée par variables d'environnement (CI uniquement).
    // En local, sans ces variables, le build release reste simplement non signé.
    val keystorePath = System.getenv("KEYSTORE_PATH")
    if (keystorePath != null) {
        signingConfigs {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    /*
     * Un APK par architecture, au lieu d'un seul qui les porte toutes les quatre.
     *
     * MapLibre pese 8 a 12 Mo de code natif PAR architecture, soit 43,6 Mo des 61,5 Mo de l'APK v0.10.0 -
     * 71 % du poids - alors qu'un telephone n'en execute qu'UNE. Les deux variantes x86 ne servent qu'aux
     * emulateurs et ne s'executeront jamais sur un appareil reel.
     *
     * L'APK universel reste produit, et c'est indispensable : c'est lui que designe le champ apkUrl du
     * manifeste, donc celui que telechargent les versions deja installees, qui ne savent pas choisir. Les
     * versions suivantes prennent celui de leur architecture (cf. ReleaseInfo.urlFor).
     */
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    /*
     * Toutes les langues dans chaque installation, meme depuis un App Bundle.
     *
     * L'application a son propre choix de langue (cf. LocalePrefs). Decoupe par langue, un bundle ne
     * livrerait que celles du telephone, et choisir une autre langue dans les reglages n'aurait aucun effet.
     * Sans objet pour les APK publies sur GitHub, qui les portent deja toutes.
     */
    bundle {
        language { enableSplit = false }
    }

    /*
     * Deux canaux de distribution, une seule application : meme applicationId, meme base, memes ecrans.
     *
     * `github` se met a jour elle-meme depuis les releases du depot, ce que Google interdit a une application
     * de son store. Tout ce qui y sert - paquet update/, permission d'installer, recepteurs, textes - vit
     * donc dans src/github, et `play` ne le contient pas du tout. Le code commun ne connait que
     * update/AppUpdates, que chaque variante fournit.
     */
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            isDefault = true
        }
        create("play") { dimension = "store" }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        /*
         * Build de MESURE, temporaire : ni debogable, ni suffixe de version, mais installable a cote
         * des deux autres.
         *
         * Un build debug n'est pas compile comme celui qu'on livre - pas d'AOT sur notre propre code,
         * et Compose y compose sensiblement plus lentement. Mesurer l'ouverture d'un ecran en debug,
         * c'est donc mesurer en partie l'outil. Celui-ci reprend les reglages du release en gardant la
         * cle de debogage, pour dire ce que l'attente vaut REELLEMENT.
         */
        create("bench") {
            initWith(getByName("release"))
            applicationIdSuffix = ".bench"
            versionNameSuffix = "-bench"
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
        debug {
            // applicationId distinct du release (signé avec une autre clé, cf. keystore CI) :
            // permet d'installer le build de dev à côté de la version officielle sans que
            // l'un ne bloque l'autre avec un conflit de signature (INSTALL_FAILED_UPDATE_INCOMPATIBLE).
            // Les captures de l'aide (cf. tools/help) prennent une application a part, sans toucher a la
            // version de dev et a ses donnees : ./gradlew assembleGithubDebug assembleGithubDebugAndroidTest -PhelpCapture
            applicationIdSuffix = if (project.hasProperty("helpCapture")) ".help" else ".debug"
            versionNameSuffix = "-debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }

    defaultConfig {
        testInstrumentationRunner = if (project.hasProperty("helpCapture")) "com.otakam.app.help.HelpCaptureRunner"
            else "androidx.test.runner.AndroidJUnitRunner"
    }

    // Les scenes de captures de l'aide : hors des tests d'appareil ordinaires, ou elles n'ont rien a verifier.
    if (project.hasProperty("helpCapture")) sourceSets.getByName("androidTest") {
        java.srcDir("src/helpCapture/java")
        assets.srcDir("src/helpCapture/assets")
    }

    testOptions {
        unitTests {
            // Robolectric charge le manifeste, les ressources et les assets reels de l'app :
            // sans ca, aucun test ne peut lire une string, une migration Room ou un asset.
            isIncludeAndroidResources = true
            isReturnDefaultValues = true

        }
    }
}

/**
 * Le manifeste fusionne de la variante du Play Store, bibliotheques comprises : une dependance peut apporter
 * une permission que personne n'a ecrite. Celles-ci valent un refus de Google a une application de cartes.
 */
abstract class CheckPlayManifestTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    init {
        group = "verification"
        description = "Refuse les permissions interdites dans le manifeste du Play Store"
    }

    @TaskAction
    fun check() {
        val manifest = mergedManifest.get().asFile.readText()
        val forbidden = listOf("REQUEST_INSTALL_PACKAGES", "READ_MEDIA_", "EXTERNAL_STORAGE", "com.otakam.app.update.",
            // L'envoi a la montre (cf. StoreFeatures) : un service de plus a justifier, avec sa video.
            "WatchExportService", "BLUETOOTH")
        val found = forbidden.filter { it in manifest }
        check("com.otakam.app" in manifest) { "Manifeste fusionne illisible : ${mergedManifest.get().asFile}" }
        check(found.isEmpty()) { "Interdit dans la variante du Play Store : ${found.joinToString()}" }
    }
}

// Noms de fichier APK explicites (au lieu de app-release.apk / app-debug.apk) : c'est le nom
// que voit l'utilisateur en téléchargeant l'APK depuis la page GitHub Releases (§WORKFLOW.md §5).
androidComponents {
    // Le build de mesure se fait sur la variante installee, pas en double.
    beforeVariants(selector().withBuildType("bench").withFlavor("store" to "play")) { it.enable = false }
    onVariants(selector().withBuildType("release").withFlavor("store" to "play")) { variant ->
        val checkManifest = tasks.register<CheckPlayManifestTask>("checkPlayPermissions") {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        // Rien ne sort pour le Play Store sans ce controle.
        tasks.configureEach {
            if (name == "assemblePlayRelease" || name == "bundlePlayRelease") dependsOn(checkManifest)
        }
    }
    onVariants { variant ->
        // Les noms de la variante github sont ceux que publie la CI et que lisent les versions installees.
        val prefix = if (variant.flavorName == "play") "otakam-play" else "otakam"
        val base = if (variant.buildType == "release") "$prefix-$gitVersion" else "$prefix-debug-$gitVersion"
        variant.outputs.forEach { output ->
            val impl = output as com.android.build.api.variant.impl.VariantOutputImpl
            // Une sortie par architecture depuis les splits : sans le suffixe, les cinq s'ecriraient dans
            // le meme fichier et la CI publierait la derniere arrivee, au hasard. L'APK universel, lui,
            // garde le nom nu - c'est celui que le manifeste designe pour les versions deja installees.
            val abi = impl.filters.find { it.filterType.name == "ABI" }?.identifier
            impl.outputFileName.set(if (abi == null) "$base.apk" else "$base-$abi.apk")
        }
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.runtime.compose)
    // L'application au premier plan ou non (ProcessLifecycleOwner) : le suivi "ecran seul" s'arrete en arriere-plan.
    implementation(libs.lifecycle.process)
    // La synchronisation des parcours en tache de fond (cf. data/sync/SyncWorker).
    implementation(libs.work.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)


    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    // SQLite embarque, avec FTS5 : celui du systeme n'en est pas garanti, et l'index des lieux hors ligne
    // (cf. geocode/offline) en depend.
    implementation(libs.sqlite.bundled)

    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.svg)
    implementation(libs.coil.gif)
    // L'orientation des photos a reduire (cf. data/sync/SyncPhotos), lue de la meme facon sur toutes les versions.
    implementation(libs.exifinterface)

    // Carte. Backend Vulkan par défaut. En cas de souci d'émulateur, remplacer par :
    // implementation("org.maplibre.gl:android-sdk-opengl:11.11.0")
    implementation(libs.maplibre)

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")

    // Le moteur BRouter, embarque pour calculer un itineraire sans reseau : le jar "routage seul" de la
    // version 1.7.10 officielle (licence MIT, https://github.com/abrensch/brouter), sans dependance hors
    // de java.base. Il n'est publie sur aucun depot Maven, d'ou le fichier.
    implementation(files("libs/brouter-1.7.10-ro.jar"))

    // --- Tests unitaires (JVM + Robolectric) ---
    testImplementation(libs.junit)
    testImplementation(libs.sqlite.bundled.jvm)
    testImplementation(libs.robolectric)
    // Tests d'interface : les memes que sur un appareil, joues par Robolectric sur la JVM. Le choix est
    // explique dans TESTS.md - il tient a la CI, qui n'a pas d'emulateur, et a MapLibre, dont les
    // bibliotheques natives ne se chargent nulle part hors d'un appareil.
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.room.testing)

    // --- Tests d'instrumentation et e2e (appareil/emulateur) ---
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.uiautomator)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
}

// Couverture reelle des tests unitaires (JVM + Robolectric), plutot qu'une estimation.
//   ./gradlew :app:jacocoTestReport  ->  app/build/reports/jacoco/html/index.html
jacoco { toolVersion = libs.versions.jacoco.get() }

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testGithubDebugUnitTest")
    group = "verification"
    description = "Rapport de couverture des tests unitaires"
    reports { html.required.set(true); xml.required.set(true) }
    // Code genere et plomberie sans logique : les compter fausserait le chiffre vers le bas
    // sans rien dire de la qualite des tests.
    val filtered = fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/githubDebug")) {
        exclude(
            "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
            "**/*_Impl*.*", "**/*Database_Impl*.*",          // Room genere
            "**/ComposableSingletons*.*", "**/*ComposableKt*.*", "**/*_Factory*.*",
            "**/databinding/**", "**/generated/**",
        )
    }
    classDirectories.setFrom(filtered)
    sourceDirectories.setFrom(files("src/main/java", "src/github/java"))
    executionData.setFrom(fileTree(layout.buildDirectory) { include("**/testGithubDebugUnitTest.exec") })
}

// Robolectric charge les classes par son propre chargeur, sans emplacement source : sans cette option,
// Jacoco les ignore et le rapport annonce 0 % sur du code pourtant couvert (LayerImporter, migrations...).
// Le chiffre serait un mensonge, plus nuisible qu'une absence de mesure.
tasks.withType<Test>().configureEach {
    extensions.configure(JacocoTaskExtension::class) {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
        // L'agent de couverture instrumente chaque classe chargee - celles du framework que Robolectric
        // charge compris - et ralentissait CHAQUE passage des tests, rapport demande ou non. Il ne se
        // branche plus que quand on demande le rapport (cf. le taskGraph ci-dessous).
        isEnabled = false
    }
    // Plusieurs processus de test en parallele : un seul laissait sept coeurs sur huit a ne rien faire,
    // pendant que chaque classe Robolectric montait son Android simule l'une apres l'autre. Trois au plus,
    // et un giga chacun : une machine de developpement a d'autres choses ouvertes, et Robolectric a
    // l'etroit dans les 512 Mo par defaut passe son temps a ramasser ses miettes.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 3)
    maxHeapSize = "1g"
}

// La couverture ne se mesure que si on demande son rapport : l'agent Jacoco s'allume alors, et seulement
// alors, sur les tests dont il depend.
gradle.taskGraph.whenReady {
    if (hasTask(":app:jacocoTestReport")) {
        tasks.withType<Test>().forEach { t ->
            t.extensions.configure(JacocoTaskExtension::class) { isEnabled = true }
        }
    }
}
