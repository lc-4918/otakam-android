package com.otakam.app.data.admin

import android.content.res.AssetManager
import android.util.Log
import com.otakam.app.data.db.SettingsDao
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.data.db.withRoutePrefs
import com.otakam.app.domain.model.RouteEngine
import com.otakam.app.domain.model.RoutingPrefs
import com.otakam.app.domain.model.RoutingProfile
import com.otakam.app.ui.components.layermanager.LayerPanelBounds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Les reglages de l'application fixes par l'administration du site, et non plus par l'utilisateur : ce
 * que portait l'onglet "Parcours" des parametres (preferences de trace par discipline, moteur
 * d'itineraire, adresses des services, opacite et largeurs du gestionnaire de couches), plus les trois
 * champs de l'altimetrie manquante (service France, service monde et sa cle).
 *
 * **Ou ils vivent** : dans `assets/mobile-settings.json`, livre avec l'application. L'administration du
 * site (rubrique "Application mobile") modifie ce fichier par un commit pousse sur le depot : la valeur
 * changee part donc avec la version suivante de l'application.
 *
 * **Comment ils s'appliquent** : par-dessus la ligne des reglages en base (cf. [AdministeredSettingsDao]).
 * Les colonnes correspondantes restent dans la table - une colonne ne se retire pas sans recopier la
 * table - mais ce qu'elles contiennent n'est plus lu : tout le code qui lit les reglages recoit les
 * valeurs de l'administration, sans savoir d'ou elles viennent.
 *
 * Une valeur vide pour une adresse veut dire, comme avant, l'instance publique du service.
 */
@Serializable
data class MobileAdminSettings(
    val routeEngine: String = RouteEngine.BROUTER.key,
    val routePreferences: RoutePreferences = RoutePreferences(),
    val services: Services = Services(),
    val layerManager: LayerManager = LayerManager(),
) {
    /** Les trois preferences d'une discipline, chacune par sa cle (cf. WayPref, HillPref, SurfacePref). */
    @Serializable
    data class Preferences(val ways: String = "", val hills: String = "", val surface: String = "")

    /** Une entree par discipline, sous la cle de [RoutingProfile]. */
    @Serializable
    data class RoutePreferences(
        val road: Preferences = preferencesOf(RoutingProfile.ROAD_BIKE),
        val gravel: Preferences = preferencesOf(RoutingProfile.GRAVEL),
        val hybrid: Preferences = preferencesOf(RoutingProfile.HYBRID_BIKE),
        val mtb: Preferences = preferencesOf(RoutingProfile.MOUNTAIN_BIKE),
        val foot: Preferences = preferencesOf(RoutingProfile.FOOT),
    ) {
        fun of(profile: RoutingProfile): Preferences = when (profile) {
            RoutingProfile.ROAD_BIKE -> road
            RoutingProfile.GRAVEL -> gravel
            RoutingProfile.HYBRID_BIKE -> hybrid
            RoutingProfile.MOUNTAIN_BIKE -> mtb
            RoutingProfile.FOOT -> foot
        }
    }

    /** Les adresses des services tiers. Vide = l'instance publique du service. */
    @Serializable
    data class Services(
        val geocodingUrl: String = "",
        val poiOsmUrl: String = "",
        val valhallaUrl: String = "",
        val brouterUrl: String = "",
        val elevationFranceUrl: String = "",
        val elevationWorldUrl: String = "",
        val elevationWorldKey: String = "",
    )

    /** L'opacite et les deux largeurs du gestionnaire de couches, en pourcentage. */
    @Serializable
    data class LayerManager(
        val opacityPct: Int = LayerPanelBounds.DefaultOpacityPct,
        val mainWidthPct: Int = LayerPanelBounds.DefaultMainWidthPct,
        val catalogWidthPct: Int = LayerPanelBounds.DefaultCatalogWidthPct,
    )

    /**
     * Les reglages [stored] tels que l'application doit les lire : ceux de l'administration remplacent les
     * leurs. Une valeur hors des bornes ou une cle inconnue retombe sur le defaut, champ par champ, comme
     * a la relecture des reglages en base : une faute de saisie ne doit pas emporter le reste.
     */
    fun applyTo(stored: SettingsEntity): SettingsEntity {
        var settings = stored.copy(
            routeEngine = RouteEngine.of(routeEngine).key,
            geocodingUrl = services.geocodingUrl.trim(),
            poiOsmUrl = services.poiOsmUrl.trim(),
            routingUrl = services.valhallaUrl.trim(),
            routingUrlBrouter = services.brouterUrl.trim(),
            elevationIgnUrl = services.elevationFranceUrl.trim(),
            elevationWorldUrl = services.elevationWorldUrl.trim(),
            elevationWorldKey = services.elevationWorldKey.trim(),
            basemapControlOpacityPct = layerManager.opacityPct.coerceIn(LayerPanelBounds.OpacityPct),
            basemapControlWidthPct = layerManager.mainWidthPct.coerceIn(LayerPanelBounds.WidthPct),
            layerCatalogWidthPct = layerManager.catalogWidthPct.coerceIn(LayerPanelBounds.WidthPct),
        )
        RoutingProfile.entries.forEach { profile ->
            val preferences = routePreferences.of(profile)
            val csv = "${preferences.ways},${preferences.hills},${preferences.surface}"
            settings = settings.withRoutePrefs(profile, RoutingPrefs.of(csv, profile))
        }
        return settings
    }

    companion object {
        /** Le fichier, a la racine des assets. Son chemin dans le depot est connu du site : ne pas le deplacer. */
        const val ASSET_NAME = "mobile-settings.json"

        private const val LOG_TAG = "MobileAdminSettings"

        private val json = Json { ignoreUnknownKeys = true }

        private fun preferencesOf(profile: RoutingProfile): Preferences =
            RoutingPrefs.defaultFor(profile).let { Preferences(it.ways.key, it.hills.key, it.surface.key) }

        /** Lit le texte du fichier. Une exception sort telle quelle : c'est a [load] de decider du repli. */
        fun parse(text: String): MobileAdminSettings = json.decodeFromString(serializer(), text)

        /**
         * Le fichier livre avec l'application. Illisible - ce que les tests empechent de livrer -, ce sont
         * les defauts du code qui s'appliquent : l'application doit demarrer quoi qu'il arrive.
         */
        fun load(assets: AssetManager): MobileAdminSettings = runCatching {
            assets.open(ASSET_NAME).bufferedReader().use { parse(it.readText()) }
        }.getOrElse { error ->
            Log.w(LOG_TAG, "lecture de $ASSET_NAME impossible, defauts du code appliques", error)
            MobileAdminSettings()
        }
    }
}

/**
 * La table des reglages vue a travers ceux de l'administration : la lecture rend la ligne en base
 * corrigee par [MobileAdminSettings.applyTo], l'ecriture passe telle quelle. [adminSettings] rend null
 * pour lire la ligne sans correction.
 *
 * C'est le seul point d'entree des reglages pour tout le code (cf. OtakamRepository.settings) : ecran,
 * service de localisation, calcul d'itineraire, import. Aucun n'a donc a savoir que ces valeurs ne sont
 * plus celles de l'utilisateur.
 */
class AdministeredSettingsDao(
    private val stored: SettingsDao,
    private val adminSettings: () -> MobileAdminSettings?,
) : SettingsDao {
    override fun flow(): Flow<SettingsEntity?> = stored.flow().map { row -> row?.let(::administered) }

    override suspend fun get(): SettingsEntity? = stored.get()?.let(::administered)

    override suspend fun upsert(s: SettingsEntity) = stored.upsert(s)

    /** Sans reglages d'administration (tests seulement, cf. OtakamRepository), la ligne telle quelle. */
    private fun administered(row: SettingsEntity): SettingsEntity = adminSettings()?.applyTo(row) ?: row
}
