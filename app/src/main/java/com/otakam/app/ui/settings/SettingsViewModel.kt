package com.otakam.app.ui.settings

import com.otakam.app.ui.components.layermanager.becomesChecked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.otakam.app.map.AmbientCache
import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.otakam.app.R
import com.otakam.app.OtakamApp
import com.otakam.app.data.LocalePrefs
import com.otakam.app.data.ThemePrefs
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.db.SettingsEntity
import com.otakam.app.data.seed.Providers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.otakam.app.data.backup.BackupKind
import com.otakam.app.data.backup.BackupKindDetector
import com.otakam.app.data.backup.MapsBackup
import com.otakam.app.map.FlagStore
import com.otakam.app.data.backup.ProviderExportEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Ce que contient une sauvegarde : le systeme, la liste des cartes, ou les deux (au moins un). */
data class BackupContent(val system: Boolean, val maps: Boolean) {
    init { require(system || maps) }
    /** Le type du fichier ecrit : une archive des que le systeme y est, la liste seule sinon. */
    val mimeType: String get() = if (system) "application/zip" else "application/json"
}

/** Ce qu'une restauration a donné, pour l'écran qui l'a demandée. */
enum class RestoreOutcome { OK, NOT_A_BACKUP, UNSUPPORTED_FORMAT, FAILED }


class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as OtakamApp).repository

    val settings: StateFlow<SettingsEntity?> =
        repo.settingsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val providers: StateFlow<List<ProviderEntity>> =
        repo.providers.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val composites: StateFlow<List<CompositeEntity>> =
        repo.composites.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _status = MutableStateFlow<String?>(null)
    val status = _status.asStateFlow()

    /** La sauvegarde ou la restauration en cours, null sinon : l'ecran la montre tant qu'elle dure
     *  (cf. BackupProgressDialog). Dans le ViewModel pour survivre a une rotation de l'ecran. */
    private val _backupWork = MutableStateFlow<BackupWork?>(null)
    val backupWork = _backupWork.asStateFlow()
    fun clearStatus() { _status.value = null }
    fun showStatus(res: Int) { _status.value = getApplication<Application>().getString(res) }

    /** Import de fournisseurs en attente de confirmation utilisateur (SPEC section 4.2 : demander
     *  confirmation avant d'écraser des fournisseurs existants). Null = aucun import en attente. */
    private val _pendingProvidersImport = MutableStateFlow<List<ProviderExportEntry>?>(null)
    val pendingProvidersImport = _pendingProvidersImport.asStateFlow()

    fun save(s: SettingsEntity) = viewModelScope.launch {
        // Tenu a jour a chaque sauvegarde, meme quand ce n'est pas le theme qui a change : c'est ce cache,
        // et non la base, que MainActivity relit au demarrage suivant avant que Room n'ait repondu (cf.
        // ThemePrefs).
        ThemePrefs.set(getApplication<Application>(), s.theme)
        repo.settings.upsert(s)
    }

    // ---------- donnees d'itineraire hors ligne ----------

    /** Le dossier choisi pour les donnees d'itineraire, vide pour celui de l'application (cf. BrouterStorage). */
    private val _brouterDir = MutableStateFlow(
        com.otakam.app.routing.offline.BrouterStorage.customPath(getApplication()))
    val brouterDir = _brouterDir.asStateFlow()

    /**
     * Choisit le dossier des donnees d'itineraire, et y deplace celles qu'on a deja : pres d'un gigaoctet
     * pour la France, qu'on ne veut pas avoir a telecharger une seconde fois.
     *
     * Refuse pendant un telechargement, et si le dossier n'accepte pas l'ecriture : l'ecran le dit, et rien
     * n'a bouge.
     */
    fun chooseBrouterDir(path: String) = viewModelScope.launch {
        val app = getApplication<Application>()
        val data = (app as OtakamApp).brouterData
        val st = data.state.value
        if (st.pending.isNotEmpty() || st.current != null) {
            _status.value = app.getString(R.string.brouter_folder_busy)
            return@launch
        }
        val ok = data.moveTo(java.io.File(path)) {
            com.otakam.app.routing.offline.BrouterStorage.setCustomPath(app, path)
        }
        if (ok) _brouterDir.value = path
        _status.value = app.getString(if (ok) R.string.brouter_folder_moved else R.string.brouter_folder_not_writable)
    }

    /**
     * Le style des petites cartes qui montrent l'emprise d'une zone d'itineraire hors ligne.
     *
     * Le fond par defaut s'il est un service en ligne ; sinon OpenStreetMap. Un MBTiles ne couvre que la
     * zone qu'on a telechargee, et une carte de l'Espagne y serait blanche.
     */
    suspend fun zoneMapStyle(): com.otakam.app.map.StyleBuilder.Result? {
        val s = settings.value ?: return null
        val provs = providers.value
        val p = provs.firstOrNull { it.id == s.defaultBasemapId && it.type in setOf("XYZ", "VECTOR", "WMTS") }
            ?: provs.firstOrNull { it.id == "osm" } ?: return null
        return runCatching {
            com.otakam.app.map.StyleBuilder.build(p, emptyList(), null, repo.mbtilesDir(s))
        }.getOrNull()
    }

    // ---------- cache des points d'interet ----------

    /** Lieux retenus au fil des deplacements, et lieux emportes avec une zone hors ligne. Les deux se
     *  disent a l'utilisateur, parce que le bouton n'efface que les premiers. */
    val poiCached: StateFlow<Int> =
        repo.pois.countCachedFlow().stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val poiPinned: StateFlow<Int> =
        repo.pois.countPinnedFlow().stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /**
     * Vide le cache des points d'interet, les lieux emportes exceptes.
     *
     * Sans confirmation : ce qui part se refait a la premiere zone survolee avec du reseau, et demander
     * "etes-vous sur" pour une donnee qui repousse seule serait du ceremonial. Ce qui ne repousse pas -
     * les lieux emportes - n'est justement pas touche.
     */
    fun clearPoiCache() = viewModelScope.launch { repo.pois.clearUnpinned(); repo.pois.clearUnpinnedCells() }

    // ---------- cache de carte (tuiles) ----------

    private val _mapCacheBytes = MutableStateFlow(0L)

    /** Poids des tuiles gardees par la carte (cf. AmbientCache). Relu a l'ouverture et apres effacement. */
    val mapCacheBytes: StateFlow<Long> = _mapCacheBytes.asStateFlow()

    fun refreshMapCache() = viewModelScope.launch {
        _mapCacheBytes.value = withContext(Dispatchers.IO) { AmbientCache.sizeBytes(getApplication()) }
    }

    /** Efface les tuiles gardees, puis relit le poids : le compteur doit dire ce qui reste. */
    fun clearMapCache() {
        AmbientCache.clear(getApplication()) { refreshMapCache() }
    }

    // ---------- sauvegarde et restauration ----------

    /**
     * Écrit la sauvegarde dans le fichier choisi. [onDone] reçoit faux si l'écriture a échoué - support
     * plein, fichier retiré : l'utilisateur doit le savoir, une sauvegarde qu'on croit avoir est pire que
     * pas de sauvegarde du tout.
     */
    fun writeBackup(uri: Uri, content: BackupContent, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        _backupWork.value = BackupWork.WRITING
        val ok = runCatching {
            val app = getApplication<Application>()
            val mapsJson = if (content.maps) MapsBackup.encode(providers.value) else null
            app.contentResolver.openOutputStream(uri)?.use { out ->
                if (content.system) repo.writeBackup(out, mapsJson)
                else out.write(mapsJson!!.toByteArray(Charsets.UTF_8))
            } ?: error("flux nul")
        }.isSuccess
        _backupWork.value = null
        onDone(ok)
    }

    /**
     * Ce qu'est le fichier choisi pour une restauration, reconnu a son contenu : une sauvegarde systeme
     * (restauree apres confirmation, cf. [restoreBackup]), une liste de cartes (mise en attente de
     * confirmation, comme l'ancien Importer), ou un fichier qu'on ne reconnait pas.
     */
    fun inspectRestoreFile(uri: Uri, onKind: (BackupKind) -> Unit) = viewModelScope.launch {
        val app = getApplication<Application>()
        val kind = runCatching {
            val head = app.contentResolver.openInputStream(uri)?.use { BackupKindDetector.readHead(it, 64) } ?: ByteArray(0)
            when (BackupKindDetector.detect(head)) {
                BackupKind.MAPS -> {
                    val text = app.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }.orEmpty()
                    val entries = MapsBackup.decodeOrNull(text)
                    if (entries == null) BackupKind.UNKNOWN else { _pendingProvidersImport.value = entries; BackupKind.MAPS }
                }
                BackupKind.SYSTEM_ARCHIVE -> BackupKind.SYSTEM_ARCHIVE
                BackupKind.UNKNOWN -> BackupKind.UNKNOWN
            }
        }.getOrDefault(BackupKind.UNKNOWN)
        onKind(kind)
    }

    /** Relit une sauvegarde. L'application doit redémarrer derrière (cf. OtakamRepository.restoreBackup). */
    fun restoreBackup(uri: Uri, onDone: (RestoreOutcome) -> Unit) = viewModelScope.launch {
        _backupWork.value = BackupWork.RESTORING
        val outcome = runCatching {
            val app = getApplication<Application>()
            val result = app.contentResolver.openInputStream(uri)?.use { repo.restoreBackup(it) }
            when (result) {
                com.otakam.app.data.backup.BackupArchive.Result.OK -> RestoreOutcome.OK
                com.otakam.app.data.backup.BackupArchive.Result.NOT_A_BACKUP -> RestoreOutcome.NOT_A_BACKUP
                com.otakam.app.data.backup.BackupArchive.Result.UNSUPPORTED_FORMAT -> RestoreOutcome.UNSUPPORTED_FORMAT
                null -> RestoreOutcome.FAILED
            }
        }.getOrDefault(RestoreOutcome.FAILED)
        _backupWork.value = null
        onDone(outcome)
    }
    fun saveProvider(p: ProviderEntity) = viewModelScope.launch {
        // Le drapeau d'une carte d'un pays que l'application ne livre pas, avant qu'elle n'apparaisse.
        repo.downloadMissingFlags(listOf(p))
        val checked = becomesChecked(repo.providers.byId(p.id)?.enabled, p.enabled)
        repo.providers.upsert(if (checked) p.copy(checkedOrder = repo.nextCheckedOrder()) else p)
    }
    fun deleteProvider(p: ProviderEntity) = viewModelScope.launch { repo.deleteProvider(p) }
    fun saveComposite(c: CompositeEntity) = viewModelScope.launch {
        val stored = if (c.id == 0L) null else repo.composites.byId(c.id)
        val checked = becomesChecked(stored?.enabled, c.enabled)
        repo.composites.upsert(if (checked) c.copy(checkedOrder = repo.nextCheckedOrder()) else c)
    }
    fun deleteComposite(c: CompositeEntity) = viewModelScope.launch { repo.deleteComposite(c) }

    /** Import d'un fichier .mbtiles choisi par l'utilisateur. */
    fun importMbtiles(uri: Uri) = viewModelScope.launch {
        val s = settings.value ?: SettingsEntity()
        val ctx = getApplication<Application>()
        val name = queryDisplayName(uri) ?: "carte.mbtiles"
        try {
            val input = ctx.contentResolver.openInputStream(uri)
                ?: error(ctx.getString(R.string.error_cannot_open_file))
            val prov = repo.importMbtiles(input, name, s)
            _status.value = ctx.getString(R.string.status_imported_format, prov.name, prov.minZoom, prov.maxZoom)
        } catch (e: Exception) {
            _status.value = e.message ?: ctx.getString(R.string.error_mbtiles_import_failed)
        }
    }

    /** Restaure les paramètres initiaux (SPEC section 3.1) : réglages, thème, titre, langue et
     *  toggle-slides des fonds de plan intégrés. Préserve en revanche URLs/clés API, fonds composites
     *  créés par l'utilisateur et fichiers MBTiles importés - ces derniers n'ont pas d'équivalent dans
     *  Providers.defaults() donc ne sont jamais touchés par la boucle ci-dessous. */
    fun resetAllSettings() = viewModelScope.launch {
        val ctx = getApplication<Application>()
        // Les auteurs masques restent : un bloque ne revient que si on le demande (cf. HiddenAuthors).
        repo.settings.upsert(SettingsEntity(hiddenAuthors = repo.settings.get()?.hiddenAuthors.orEmpty()))
        LocalePrefs.set(ctx, "fr")
        ThemePrefs.set(ctx, SettingsEntity().theme)
        val seedEnabled = Providers.defaults().associate { it.id to it.enabled }
        var nextChecked = repo.nextCheckedOrder()
        val toReset = providers.value.mapNotNull { p ->
            val defaultEnabled = seedEnabled[p.id] ?: return@mapNotNull null
            when {
                p.enabled == defaultEnabled -> null
                becomesChecked(p.enabled, defaultEnabled) -> p.copy(enabled = true, checkedOrder = nextChecked++)
                else -> p.copy(enabled = defaultEnabled)
            }
        }
        if (toReset.isNotEmpty()) repo.providers.upsertAll(toReset)
    }

    fun cancelImportProviders() { _pendingProvidersImport.value = null }

    /** Écrase les fournisseurs de même id (préserve leur folderId/sortOrder actuels) et ajoute
     *  les nouveaux à la fin de la liste. */
    fun confirmImportProviders() = viewModelScope.launch {
        val entries = _pendingProvidersImport.value ?: return@launch
        val current = providers.value.associateBy { it.id }
        var nextSort = (current.values.maxOfOrNull { it.sortOrder } ?: -1) + 1
        var nextChecked = repo.nextCheckedOrder()
        val toUpsert = entries.map { e ->
            val existing = current[e.id]
            ProviderEntity(
                id = e.id, name = e.name, groupName = e.groupName, type = e.type, urlTemplate = e.urlTemplate,
                apiKey = e.apiKey, subdomains = e.subdomains, minZoom = e.minZoom, maxZoom = e.maxZoom,
                tileSize = e.tileSize, attribution = importedAttribution(e, existing),
                transparent = e.transparent,
                enabled = e.enabled, builtin = e.builtin,
                sortOrder = existing?.sortOrder ?: nextSort++, folderId = existing?.folderId,
                countryCode = FlagStore.normalize(e.countryCode) ?: existing?.countryCode,
                legendAsset = importedLegendAsset(e, existing),
                checkedOrder = if (becomesChecked(existing?.enabled, e.enabled)) nextChecked++ else existing?.checkedOrder ?: 0,
            )
        }
        // Les drapeaux d'abord : la carte apparait ainsi avec le sien, plutot qu'avec une pastille vide
        // qu'aucune recomposition ne viendrait remplir.
        repo.downloadMissingFlags(toUpsert)
        repo.providers.upsertAll(toUpsert)
        _pendingProvidersImport.value = null
    }

    private fun queryDisplayName(uri: Uri): String? =
        getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        }
}

/** La mention d'une carte importee : la sienne, sinon celle deja en place, sinon celle de la carte livree (un export d'avant les mentions). */
internal fun importedAttribution(entry: ProviderExportEntry, existing: ProviderEntity?): String? =
    entry.attribution?.ifBlank { null } ?: existing?.attribution?.ifBlank { null }
        ?: if (entry.builtin) Providers.attributionOf(entry.id) else null

/**
 * La legende d'une carte importee, que le fichier ne porte pas : celle deja en place, sinon celle de la carte livree.
 * Sans quoi restaurer une liste de cartes effacait la legende des voies cyclables de l'AF3V.
 */
internal fun importedLegendAsset(entry: ProviderExportEntry, existing: ProviderEntity?): String? =
    existing?.legendAsset ?: if (entry.builtin) Providers.legendAssetOf(entry.id) else null
