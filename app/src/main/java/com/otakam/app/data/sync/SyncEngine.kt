package com.otakam.app.data.sync

import android.util.Log
import androidx.room.withTransaction
import com.otakam.app.data.db.AppDatabase
import com.otakam.app.data.db.FolderEntity
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.repo.LibraryWrites
import com.otakam.app.data.repo.OtakamRepository
import com.otakam.app.domain.model.RoutingProfile
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/** L'issue d'un passage de synchronisation. */
sealed interface SyncOutcome {
    /** Tout est passe. [rejected] : le code d'un envoi refuse (limite du jour...), a montrer. */
    data class Done(val rejected: String? = null) : SyncOutcome

    /** Le compte n'a pas (ou plus) le droit : rien n'est envoye ni efface. */
    data object NotEntitled : SyncOutcome

    /** La session n'est plus valable (401) : a deconnecter. */
    data object Unauthorized : SyncOutcome

    /** Le serveur ne repond pas. */
    data object Offline : SyncOutcome

    /** Le serveur a refuse le passage entier ([code]). */
    data class Failed(val code: String) : SyncOutcome
}

/**
 * La synchronisation des parcours entre la bibliotheque du telephone et le compte du site (TL-30).
 *
 * Un passage : le droit (abonnement), puis l'envoi de ce qui attend (`pendingSync`), puis la lecture de ce
 * qui a change sur le compte depuis le dernier curseur. Envoyer d'abord : le serveur tranche les conflits
 * champ par champ (le plus recent gagne), et la lecture qui suit rapporte son verdict.
 *
 * - Les dossiers et couches `localOnly` (la demonstration) et les couches integrees ne partent jamais. Une
 *   couche ordinaire rangee dans un dossier local part a la racine du compte.
 * - Une ligne recue s'ecrit telle quelle, sans dater de modification : elle ne repart pas.
 * - Une ligne modifiee pendant le passage garde sa marque d'envoi ; a la lecture, ses champs se comparent
 *   un a un, aux dates du serveur ramenees a l'horloge du telephone.
 * - Le trace (le fichier) ne part que s'il a change depuis le dernier envoi ; il ne se telecharge que si la
 *   version du serveur differe de celle du telephone.
 * - La suppression l'emporte sur la modification.
 */
class SyncEngine(
    private val database: AppDatabase,
    private val api: SyncApi,
    private val store: SyncStore,
    private val files: SyncLayerFiles,
    private val photos: SyncPhotos,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val folders get() = database.folders()
    private val layers get() = database.layers()
    private val library = LibraryWrites(database, clock)
    private val json = Json { ignoreUnknownKeys = true }

    /** Heure du serveur moins heure du telephone, mesuree a chaque reponse. */
    private var serverOffset = 0L

    /**
     * Un passage complet pour le compte [accountId], dont la session est [token]. Un autre compte que celui
     * suivi jusque-la : la bibliotheque se detache d'abord de l'ancien (cf. [detachKeeping]).
     */
    suspend fun run(token: String, accountId: Long): SyncOutcome {
        if (store.accountId != accountId) {
            if (store.accountId != null) detachKeeping()
            store.follow(accountId)
        }
        val outcome = try {
            val status = api.status(token)
            store.saveEntitlement(status.entitled, status.until?.let(::epochMillis))
            if (!status.entitled) return SyncOutcome.NotEntitled
            val geometriesToRefresh = mutableSetOf<String>()
            var rejected: String? = null
            // Deux tours au plus : un refus "a renvoyer autrement" (identifiant pris, noeud inconnu) repart tout
            // de suite au tour suivant.
            for (attempt in 1..MAX_PUSH_ROUNDS) {
                val round = push(token, geometriesToRefresh)
                rejected = round.rejected ?: rejected
                if (!round.retry) break
            }
            pull(token, geometriesToRefresh)
            store.markInitialDone()
            SyncOutcome.Done(rejected)
        } catch (_: IOException) {
            SyncOutcome.Offline
        } catch (unreadable: SerializationException) {
            // Pas la reponse du serveur : la page d'un portail Wi-Fi, par exemple.
            Log.w(TAG, "reponse illisible", unreadable)
            SyncOutcome.Failed(ERROR_UNREADABLE)
        } catch (refused: SyncRefusedException) {
            when (refused.status) {
                401 -> SyncOutcome.Unauthorized
                402 -> {
                    store.saveEntitlement(false, null)
                    SyncOutcome.NotEntitled
                }
                else -> SyncOutcome.Failed(refused.code ?: "http_${refused.status}")
            }
        }
        when (outcome) {
            is SyncOutcome.Done -> {
                store.saveSuccess(clock())
                outcome.rejected?.let(store::saveError)
            }
            SyncOutcome.Offline -> store.saveError(ERROR_OFFLINE)
            is SyncOutcome.Failed -> store.saveError(outcome.code)
            SyncOutcome.NotEntitled, SyncOutcome.Unauthorized -> Unit
        }
        return outcome
    }

    // ---------- l'envoi ----------

    private class PushRound(val retry: Boolean, val rejected: String?)

    /** Ce qui part, et ce qu'on en saura a la reponse. */
    private class Outgoing(
        val change: WireChange,
        val folder: FolderEntity?,
        val layer: LayerEntity?,
        val geometrySent: Boolean,
        val photos: Set<String>,
        val weight: Long,
    )

    private suspend fun push(token: String, geometriesToRefresh: MutableSet<String>): PushRound {
        val allFolders = folders.everything().associateBy { it.id }
        val pendingFolders = folders.pending()
        val pendingLayers = layers.pending()
        if (pendingFolders.isEmpty() && pendingLayers.isEmpty()) return PushRound(retry = false, rejected = null)

        // Les parents avant les enfants, les suppressions apres, les plus profondes d'abord.
        val depth = { folder: FolderEntity -> depthOf(folder, allFolders) }
        val ordered: List<Any> = pendingFolders.filter { it.deletedAt == null }.sortedBy(depth) +
            pendingLayers.filter { it.deletedAt == null } +
            pendingLayers.filter { it.deletedAt != null } +
            pendingFolders.filter { it.deletedAt != null }.sortedByDescending(depth)

        var retry = false
        var rejected: String? = null
        val batch = mutableListOf<Outgoing>()
        var weight = 0L
        suspend fun flush() {
            if (batch.isEmpty()) return
            val round = send(token, batch.toList(), geometriesToRefresh)
            retry = retry || round.retry
            rejected = round.rejected ?: rejected
            batch.clear()
            weight = 0
        }
        for (element in ordered) {
            val outgoing = when (element) {
                is FolderEntity -> folderChange(element, allFolders)
                is LayerEntity -> layerChange(element, allFolders)
                else -> null
            } ?: continue
            if (batch.isNotEmpty() && (batch.size >= MAX_BATCH_CHANGES || weight + outgoing.weight > MAX_BATCH_BYTES)) flush()
            batch += outgoing
            weight += outgoing.weight
        }
        flush()
        return PushRound(retry, rejected)
    }

    private suspend fun send(token: String, batch: List<Outgoing>, geometriesToRefresh: MutableSet<String>): PushRound {
        uploadPhotos(token, batch.flatMap { it.photos }.toSet())
        val response = api.push(token, PushRequest(
            deviceTime = iso(clock()), installationId = store.installationId, initial = store.initialPending,
            changes = batch.map { it.change },
        ))
        measureOffset(response.serverTime)
        val byId = batch.associateBy { it.change.id }
        var retry = false
        var rejected: String? = null
        for (result in response.results) {
            val sent = byId[result.id] ?: continue
            when (result.status) {
                "OK" -> acknowledge(sent, result, geometriesToRefresh)
                "DELETED" -> removeLocally(sent.folder, sent.layer)
                else -> when (result.code) {
                    // L'identifiant est pris par un autre compte : la ligne en change et repart.
                    "node_exists" -> {
                        sent.folder?.let { folders.changeUuid(it.id, UUID.randomUUID().toString()) }
                        sent.layer?.let { layers.changeUuid(it.id, UUID.randomUUID().toString()) }
                        retry = true
                    }
                    // Le compte ne la connait plus (purgee) : elle repart en entier.
                    "node_not_found" -> {
                        sent.folder?.let { folders.forgetServer(it.id) }
                        sent.layer?.let { layers.forgetServer(it.id) }
                        retry = true
                    }
                    else -> {
                        Log.w(TAG, "envoi refuse ${result.id} : ${result.code}")
                        rejected = result.code ?: "rejected"
                    }
                }
            }
        }
        return PushRound(retry, rejected)
    }

    private suspend fun acknowledge(sent: Outgoing, result: WireResult, geometriesToRefresh: MutableSet<String>) {
        sent.folder?.let { folder ->
            if (folder.deletedAt != null) {
                folders.erase(folder.id)
            } else {
                folders.markKnown(folder.id)
                folders.markSent(folder.id, folder.updatedAt)
            }
        }
        sent.layer?.let { layer ->
            if (layer.deletedAt != null) {
                layers.erase(layer.id)
                return
            }
            val version = result.geometryVersion ?: layer.geometryVersion
            if (sent.geometrySent && result.geometryKept == false) {
                // Le trace envoye est devenu une copie en conflit sur le compte : celui du noeud est a relire.
                layers.markKnown(layer.id, null, layer.geometryUpdatedAt)
                geometriesToRefresh += layer.uuid
            } else {
                layers.markKnown(layer.id, version, if (sent.geometrySent) layer.geometryUpdatedAt else layer.geometrySyncedAt)
            }
            layers.markSent(layer.id, layer.updatedAt)
        }
    }

    private suspend fun uploadPhotos(token: String, cited: Set<String>) {
        if (cited.isEmpty()) return
        for (sha256 in api.missingPhotos(token, cited.toList())) {
            val file = photos.file(sha256)
            if (!file.isFile) continue
            try {
                api.putPhoto(token, sha256, file.readBytes())
            } catch (refused: SyncRefusedException) {
                // Quota plein ou photo refusee : le parcours part quand meme, sans elle.
                if (refused.status == 401 || refused.status == 402) throw refused
                Log.w(TAG, "photo refusee : ${refused.code}")
                store.saveError(refused.code ?: "photo_refused")
            }
        }
    }

    /** Le parent tel que le compte le voit : un dossier local (la demonstration) n'existe pas pour lui. */
    private fun remoteParent(parentId: Long?, allFolders: Map<Long, FolderEntity>): String? =
        parentId?.let(allFolders::get)?.takeIf { !it.localOnly }?.uuid

    private fun folderChange(folder: FolderEntity, allFolders: Map<Long, FolderEntity>): Outgoing? {
        if (folder.localOnly) return null
        val change = if (folder.deletedAt != null) {
            if (folder.serverRevision == null) return null
            WireChange(id = folder.uuid, kind = KIND_FOLDER, deletedAt = iso(folder.deletedAt))
        } else {
            WireChange(
                id = folder.uuid, kind = KIND_FOLDER, createdAt = iso(folder.createdAt),
                name = WireField(folder.name, iso(folder.nameUpdatedAt)),
                position = WirePosition(remoteParent(folder.parentId, allFolders), folder.sortKey, iso(folder.positionUpdatedAt)),
            )
        }
        return Outgoing(change, folder, null, geometrySent = false, photos = emptySet(), weight = SMALL_CHANGE_BYTES)
    }

    private suspend fun layerChange(layer: LayerEntity, allFolders: Map<Long, FolderEntity>): Outgoing? {
        if (layer.localOnly || layer.source == LibraryWrites.BUNDLED_SOURCE) return null
        if (layer.deletedAt != null) {
            if (layer.serverRevision == null) return null
            return Outgoing(WireChange(id = layer.uuid, kind = KIND_ROUTE, deletedAt = iso(layer.deletedAt)),
                null, layer, geometrySent = false, photos = emptySet(), weight = SMALL_CHANGE_BYTES)
        }
        val geometryDue = layer.serverRevision == null || layer.geometrySyncedAt != layer.geometryUpdatedAt
        var geometry: WireGeometry? = null
        var cited = emptySet<String>()
        var weight = SMALL_CHANGE_BYTES
        if (geometryDue) {
            val text = files.readLayerGeoJson(layer)
            val document = text?.let { runCatching { json.parseToJsonElement(it) }.getOrNull() }
            if (document == null) {
                // Sans fichier, une couche neuve ne peut pas naitre sur le compte ; une connue garde son trace.
                if (layer.serverRevision == null) return null
            } else {
                val (outgoing, references) = photos.outgoing(document)
                geometry = WireGeometry(layer.geometryVersion, outgoing, iso(layer.geometryUpdatedAt))
                cited = references
                weight += text.length
            }
        }
        val change = WireChange(
            id = layer.uuid, kind = KIND_ROUTE, createdAt = iso(layer.createdAt),
            source = if (layer.source == OtakamRepository.RECORDING_SOURCE) "RECORD" else "IMPORT",
            name = WireField(layer.name, iso(layer.nameUpdatedAt)),
            position = WirePosition(remoteParent(layer.folderId, allFolders), layer.sortKey, iso(layer.positionUpdatedAt)),
            color = WireField(layer.color, iso(layer.colorUpdatedAt)),
            description = WireField(layer.description, iso(layer.descriptionUpdatedAt)),
            link = WireField(layer.link, iso(layer.linkUpdatedAt)),
            profile = WireField(layer.routingProfile, iso(layer.disciplineUpdatedAt)),
            geometry = geometry,
        )
        return Outgoing(change, null, layer, geometrySent = geometry != null, photos = cited, weight = weight)
    }

    // ---------- la lecture ----------

    private suspend fun pull(token: String, geometriesToRefresh: MutableSet<String>) {
        var since = store.cursor
        // Vrai apres une remise a zero demandee par le serveur : la liste recue est alors tout le compte. Pas a
        // la premiere lecture : ce qui est connu du serveur vient d'y partir, la liste le contient deja.
        var fullListing = false
        val received = LinkedHashMap<String, WireNode>()
        while (true) {
            val page = api.pull(token, since)
            measureOffset(page.serverTime)
            if (page.resetRequired && since != 0L) {
                // Des suppressions ont ete purgees depuis notre curseur : tout relire, et oublier ce qui manque.
                since = 0
                fullListing = true
                received.clear()
                continue
            }
            page.nodes.forEach { received[it.id] = it }
            since = page.revision
            if (!page.more) break
        }
        val nodes = received.values.toList()
        nodes.filter { it.kind == KIND_FOLDER && it.deletedAt == null }.forEach { applyFolder(it) }
        nodes.filter { it.kind == KIND_FOLDER && it.deletedAt == null }.forEach { placeFolder(it) }
        for (node in nodes.filter { it.kind == KIND_ROUTE && it.deletedAt == null }) {
            applyLayer(token, node)
            geometriesToRefresh -= node.id
        }
        nodes.filter { it.deletedAt != null }.forEach { node ->
            removeLocally(folders.byUuid(node.id).takeIf { node.kind == KIND_FOLDER },
                layers.byUuid(node.id).takeIf { node.kind == KIND_ROUTE })
        }
        if (fullListing) forgetMissing(received.keys)
        for (uuid in geometriesToRefresh) {
            val layer = layers.byUuid(uuid) ?: continue
            receiveGeometry(token, layer, null)
        }
        rehomeOrphans()
        store.saveCursor(since)
    }

    /** Un dossier recu : cree ou mis a jour, sauf son parent (cf. [placeFolder]). */
    private suspend fun applyFolder(node: WireNode) = database.withTransaction {
        val local = folders.byUuid(node.id)
        if (local == null) {
            val created = localDate(node.createdAt) ?: clock()
            folders.insert(FolderEntity(
                uuid = node.id, name = node.name, parentId = null, sortKey = node.sortKey.orEmpty(),
                createdAt = created, updatedAt = created,
                nameUpdatedAt = fieldDate(node, FIELD_NAME) ?: created,
                positionUpdatedAt = fieldDate(node, FIELD_POSITION) ?: created,
                serverRevision = node.revision, pendingSync = false,
            ))
            return@withTransaction
        }
        if (local.localOnly || local.deletedAt != null) return@withTransaction
        var merged = local.copy(serverRevision = node.revision)
        takes(local.pendingSync, local.nameUpdatedAt, node, FIELD_NAME)?.let { at ->
            merged = merged.copy(name = node.name, nameUpdatedAt = at)
        }
        if (merged != local) folders.update(merged)
    }

    /** Le parent et le rang d'un dossier recu, une fois tous les dossiers connus. */
    private suspend fun placeFolder(node: WireNode) = database.withTransaction {
        val local = folders.byUuid(node.id) ?: return@withTransaction
        if (local.localOnly || local.deletedAt != null) return@withTransaction
        val at = takes(local.pendingSync, local.positionUpdatedAt, node, FIELD_POSITION) ?: return@withTransaction
        val parentId = node.parentId?.let { folders.byUuid(it) }?.takeIf { !it.localOnly && it.deletedAt == null }?.id
        // Un dossier ne se range jamais sous lui-meme (deplacements croises sur deux appareils).
        if (parentId != null && isWithin(parentId, local.id)) return@withTransaction
        val placed = local.copy(parentId = parentId, sortKey = node.sortKey ?: local.sortKey, positionUpdatedAt = at)
        if (placed != local) folders.update(placed)
    }

    private suspend fun isWithin(folderId: Long, ancestorId: Long): Boolean {
        var current: Long? = folderId
        val seen = mutableSetOf<Long>()
        while (current != null && seen.add(current)) {
            if (current == ancestorId) return true
            current = folders.byIdIncludingDeleted(current)?.parentId
        }
        return false
    }

    /** Une couche recue : ses champs, et son trace s'il a change sur le compte. */
    private suspend fun applyLayer(token: String, node: WireNode) {
        val local = layers.byUuid(node.id)
        if (local != null && (local.localOnly || local.deletedAt != null)) return
        val geometryPending = local != null && local.pendingSync &&
            (local.serverRevision == null || local.geometrySyncedAt != local.geometryUpdatedAt)
        val geometryWanted = node.geometryVersion != null && local?.geometryVersion != node.geometryVersion && !geometryPending
        if (local == null) {
            // Un parcours sans trace ne s'affiche nulle part : on attend qu'il en ait un.
            if (!geometryWanted) return
            val folderId = folderIdFor(node.parentId)
            val created = localDate(node.createdAt) ?: clock()
            val draft = LayerEntity(
                uuid = node.id, name = node.name, folderId = folderId, link = node.link,
                description = node.description?.takeIf { it.isNotEmpty() },
                source = if (node.source == "RECORD") OtakamRepository.RECORDING_SOURCE else "import",
                geometryFile = "", color = colorOf(node) ?: OtakamRepository.Palette.pick(layers.colorsInFolder(folderId)),
                sortKey = node.sortKey ?: library.keyAtEnd(folderId), routingProfile = profileOf(node),
                createdAt = created, updatedAt = created,
                nameUpdatedAt = fieldDate(node, FIELD_NAME) ?: created,
                positionUpdatedAt = fieldDate(node, FIELD_POSITION) ?: created,
                colorUpdatedAt = fieldDate(node, FIELD_COLOR) ?: created,
                descriptionUpdatedAt = fieldDate(node, FIELD_DESCRIPTION) ?: created,
                linkUpdatedAt = fieldDate(node, FIELD_LINK) ?: created,
                disciplineUpdatedAt = fieldDate(node, FIELD_DISCIPLINE) ?: created,
                geometryUpdatedAt = fieldDate(node, FIELD_GEOMETRY) ?: created,
                serverRevision = node.revision, pendingSync = false,
            )
            receiveGeometry(token, null, draft, node)
            return
        }
        database.withTransaction {
            val current = layers.byUuid(node.id) ?: return@withTransaction
            val merged = mergeFields(current, node)
            if (merged != current) layers.update(merged)
        }
        if (geometryWanted) receiveGeometry(token, layers.byUuid(node.id) ?: return, node)
    }

    /** [layer] avec les champs du noeud qui l'emportent ; le trace a part. */
    private suspend fun mergeFields(layer: LayerEntity, node: WireNode): LayerEntity {
        val pending = layer.pendingSync
        var merged = layer.copy(serverRevision = node.revision)
        takes(pending, layer.nameUpdatedAt, node, FIELD_NAME)?.let { merged = merged.copy(name = node.name, nameUpdatedAt = it) }
        takes(pending, layer.positionUpdatedAt, node, FIELD_POSITION)?.let {
            merged = merged.copy(folderId = folderIdFor(node.parentId), sortKey = node.sortKey ?: layer.sortKey, positionUpdatedAt = it)
        }
        takes(pending, layer.colorUpdatedAt, node, FIELD_COLOR)?.let { at ->
            colorOf(node)?.let { merged = merged.copy(color = it, colorUpdatedAt = at) }
        }
        takes(pending, layer.descriptionUpdatedAt, node, FIELD_DESCRIPTION)?.let {
            merged = merged.copy(description = node.description?.takeIf { text -> text.isNotEmpty() }, descriptionUpdatedAt = it)
        }
        takes(pending, layer.linkUpdatedAt, node, FIELD_LINK)?.let { merged = merged.copy(link = node.link, linkUpdatedAt = it) }
        takes(pending, layer.disciplineUpdatedAt, node, FIELD_DISCIPLINE)?.let {
            merged = merged.copy(routingProfile = profileOf(node), disciplineUpdatedAt = it)
        }
        return merged
    }

    private suspend fun receiveGeometry(token: String, layer: LayerEntity, node: WireNode?) =
        receiveGeometry(token, layer, layer, node)

    /**
     * Telecharge le trace du noeud et l'ecrit : sur [existing] (le trace d'avant s'efface), ou sur la couche
     * neuve [draft]. Un trace illisible est laisse de cote ; une coupure reseau interrompt le passage.
     */
    private suspend fun receiveGeometry(token: String, existing: LayerEntity?, draft: LayerEntity, node: WireNode?) {
        val received = try {
            api.geometry(token, draft.uuid)
        } catch (refused: SyncRefusedException) {
            if (refused.status == 404) return else throw refused
        }
        val document = try {
            photos.incoming(json.parseToJsonElement(received.geoJson)) { sha256 -> api.photo(token, sha256) }
        } catch (unreadable: IllegalArgumentException) {
            Log.w(TAG, "trace illisible ${draft.uuid}", unreadable)
            return
        }
        val described = try {
            files.writeReceivedGeometry(draft, document.toString())
        } catch (unreadable: IllegalArgumentException) {
            Log.w(TAG, "trace illisible ${draft.uuid}", unreadable)
            return
        }
        val geometryAt = node?.let { fieldDate(it, FIELD_GEOMETRY) } ?: draft.geometryUpdatedAt
        val written = database.withTransaction {
            if (existing == null) {
                if (layers.byUuid(draft.uuid) != null) return@withTransaction false
                layers.insert(described.copy(geometryVersion = received.version, geometryUpdatedAt = geometryAt,
                    geometrySyncedAt = geometryAt))
                return@withTransaction true
            }
            val current = layers.byUuid(draft.uuid) ?: return@withTransaction false
            // Retouche pendant le telechargement : le trace du telephone, plus recent, repartira.
            if (current.geometryUpdatedAt != existing.geometryUpdatedAt || current.geometryFile != existing.geometryFile) {
                return@withTransaction false
            }
            layers.update(current.copy(
                geometryFile = described.geometryFile, schemaJson = described.schemaJson,
                distance = described.distance, ascent = described.ascent, descent = described.descent,
                minEle = described.minEle, maxEle = described.maxEle, movingTime = described.movingTime,
                hasZ = described.hasZ, hasTime = described.hasTime, hasLine = described.hasLine,
                hasPoints = described.hasPoints, west = described.west, south = described.south,
                east = described.east, north = described.north,
                geometryVersion = received.version, geometryUpdatedAt = geometryAt, geometrySyncedAt = geometryAt,
            ))
            true
        }
        if (!written) files.deleteLayerFiles(described.geometryFile)
        else if (existing != null && existing.geometryFile != described.geometryFile) files.deleteLayerFiles(existing.geometryFile)
    }

    /** Supprime sur le telephone ce que le compte a supprime : sans tombstone, le serveur le sait deja. */
    private suspend fun removeLocally(folder: FolderEntity?, layer: LayerEntity?) {
        folder?.let { folders.erase(it.id) }
        layer?.let {
            layers.erase(it.id)
            files.deleteLayerFiles(it.geometryFile)
        }
    }

    /** Apres une lecture complete : ce que le compte connaissait et ne liste plus a ete purge chez lui. */
    private suspend fun forgetMissing(listed: Set<String>) {
        folders.everything().filter { it.serverRevision != null && it.uuid !in listed }.forEach { removeLocally(it, null) }
        layers.everything().filter { it.serverRevision != null && it.uuid !in listed }.forEach { removeLocally(null, it) }
    }

    /** Ce dont le dossier a disparu revient a la racine, a la fin. */
    private suspend fun rehomeOrphans() {
        val alive = folders.everything().filter { it.deletedAt == null }
        val aliveIds = alive.map { it.id }.toSet()
        alive.filter { it.parentId != null && it.parentId !in aliveIds }.forEach {
            library.placeFolder(it.id, null, library.keyAtEnd(null))
        }
        layers.everything().filter { it.deletedAt == null && it.folderId != null && it.folderId !in aliveIds }.forEach {
            library.placeLayer(it.id, null, library.keyAtEnd(null))
        }
    }

    private suspend fun folderIdFor(parentUuid: String?): Long? =
        parentUuid?.let { folders.byUuid(it) }?.takeIf { !it.localOnly && it.deletedAt == null }?.id

    // ---------- la deconnexion ----------

    /**
     * La deconnexion en gardant les parcours : la bibliotheque redevient locale. Tout est a envoyer au
     * prochain compte ; les suppressions en attente sont oubliees, elles ne concernent plus personne.
     */
    suspend fun detachKeeping() = database.withTransaction {
        folders.everything().forEach { folder ->
            if (folder.deletedAt != null) folders.erase(folder.id)
            else folders.update(folder.copy(serverRevision = null, pendingSync = !folder.localOnly))
        }
        layers.everything().forEach { layer ->
            if (layer.deletedAt != null) layers.erase(layer.id)
            else layers.update(layer.copy(
                serverRevision = null, geometryVersion = null, geometrySyncedAt = null,
                pendingSync = !layer.localOnly && layer.source != LibraryWrites.BUNDLED_SOURCE,
            ))
        }
    }

    /**
     * La deconnexion en effacant les parcours du compte : tout ce qui n'est pas local (la demonstration) ou
     * integre disparait du telephone. Rien ne change sur le compte.
     */
    suspend fun detachErasing() {
        layers.everything().filter { !it.localOnly && it.source != LibraryWrites.BUNDLED_SOURCE }.forEach {
            layers.erase(it.id)
            files.deleteLayerFiles(it.geometryFile)
        }
        folders.everything().filter { !it.localOnly }.forEach { folders.erase(it.id) }
        rehomeOrphans()
    }

    // ---------- valeurs ----------

    /**
     * La date du champ [field] du noeud si elle l'emporte sur la version du telephone, sinon null. Une ligne
     * sans modification en attente prend tout ce que dit le serveur.
     */
    private fun takes(pending: Boolean, localAt: Long, node: WireNode, field: String): Long? {
        val serverAt = fieldDate(node, field) ?: return if (pending) null else localAt
        return if (!pending || serverAt >= localAt) serverAt else null
    }

    private fun fieldDate(node: WireNode, field: String): Long? = node.fieldDates[field]?.let(::localDate)

    /** Une date du serveur, ramenee a l'horloge du telephone. */
    private fun localDate(text: String?): Long? = text?.let(::epochMillis)?.minus(serverOffset)

    private fun measureOffset(serverTime: String) {
        epochMillis(serverTime)?.let { serverOffset = it - clock() }
    }

    /** "none" : aucun profil ; absent (choisi sur le site) : celui qui correspond a la discipline. */
    private fun profileOf(node: WireNode): String? = when (val profile = node.profile) {
        "none" -> null
        null -> when (node.discipline) {
            "MOUNTAIN_BIKE" -> RoutingProfile.MOUNTAIN_BIKE.key
            "TREKKING_BIKE" -> RoutingProfile.HYBRID_BIKE.key
            "HIKING" -> RoutingProfile.FOOT.key
            else -> null
        }
        else -> profile.takeIf { key -> RoutingProfile.entries.any { it.key == key } }
    }

    /** Le serveur ecrit les couleurs en minuscules, l'application en majuscules. */
    private fun colorOf(node: WireNode): String? = node.color?.uppercase()

    private fun depthOf(folder: FolderEntity, allFolders: Map<Long, FolderEntity>): Int {
        var depth = 0
        var parent = folder.parentId
        while (parent != null && depth < allFolders.size) {
            depth++
            parent = allFolders[parent]?.parentId
        }
        return depth
    }

    companion object {
        private const val TAG = "SyncEngine"
        const val KIND_FOLDER = "FOLDER"
        const val KIND_ROUTE = "ROUTE"
        const val FIELD_NAME = "name"
        const val FIELD_POSITION = "position"
        const val FIELD_COLOR = "color"
        const val FIELD_DESCRIPTION = "description"
        const val FIELD_LINK = "link"
        const val FIELD_DISCIPLINE = "discipline"
        const val FIELD_GEOMETRY = "geometry"
        const val ERROR_OFFLINE = "offline"
        const val ERROR_UNREADABLE = "unreadable_response"
        private const val MAX_PUSH_ROUNDS = 2
        private const val MAX_BATCH_CHANGES = 200
        private const val MAX_BATCH_BYTES = 16L * 1024 * 1024
        private const val SMALL_CHANGE_BYTES = 512L

        fun iso(millis: Long): String = Instant.ofEpochMilli(millis).toString()

        fun epochMillis(text: String): Long? = try {
            Instant.parse(text).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
