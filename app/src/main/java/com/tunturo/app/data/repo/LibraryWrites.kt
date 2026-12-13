package com.tunturo.app.data.repo

import androidx.room.withTransaction
import com.tunturo.app.data.db.AppDatabase
import com.tunturo.app.data.db.FolderEntity
import com.tunturo.app.data.db.LayerEntity
import com.tunturo.app.data.sync.FractionalKey

/**
 * Le seul endroit qui ecrit dans les dossiers et les couches de la bibliotheque.
 *
 * Chaque ecriture y pose ce que la synchronisation avec le compte du site lira plus tard : la date du champ
 * touche, `updatedAt`, et la marque `pendingSync` (jamais pour un element `localOnly` ou integre). L'ordre se
 * tient par des cles fractionnaires ([FractionalKey]) : ranger un element ne change que sa cle, jamais celles
 * de ses voisins. Aucune de ces informations ne se voit a l'ecran.
 *
 * Les champs purement locaux (`visible`, `slopeColored`) s'ecrivent toujours directement par les DAO.
 */
class LibraryWrites(
    private val database: AppDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val folders get() = database.folders()
    private val layers get() = database.layers()

    /** La cle qui range un element apres tous les enfants de [parentId], dossiers et couches confondus. */
    suspend fun keyAtEnd(parentId: Long?): String = FractionalKey.between(lastKey(parentId), null)

    /** La cle qui range un element avant tous les enfants de [parentId]. */
    suspend fun keyAtStart(parentId: Long?): String = FractionalKey.between(null, firstKey(parentId))

    private suspend fun lastKey(parentId: Long?): String? =
        listOfNotNull(folders.maxSortKey(parentId), layers.maxSortKey(parentId)).maxOrNull()

    private suspend fun firstKey(parentId: Long?): String? =
        listOfNotNull(folders.minSortKey(parentId), layers.minSortKey(parentId)).minOrNull()

    // ---------- dossiers ----------

    /** Un dossier neuf, a la fin de son parent. [localOnly] : jamais envoye au serveur (la demonstration). */
    suspend fun createFolder(name: String, parentId: Long?, localOnly: Boolean = false): Long = database.withTransaction {
        val now = clock()
        folders.insert(
            FolderEntity(
                name = name, parentId = parentId, sortKey = keyAtEnd(parentId), createdAt = now,
                pendingSync = !localOnly, localOnly = localOnly,
            )
        )
    }

    suspend fun renameFolder(id: Long, name: String) = folders.rename(id, name, clock())

    /** Range un dossier a la fin de [parentId] (le choix "Deplacer" du menu). */
    suspend fun moveFolderToEnd(id: Long, parentId: Long?) = database.withTransaction { folders.place(id, parentId, keyAtEnd(parentId), clock()) }

    suspend fun placeFolder(id: Long, parentId: Long?, sortKey: String) = folders.place(id, parentId, sortKey, clock())

    /**
     * Remonte le contenu direct de [folder] dans son parent, A SA PLACE et dans son ordre, puis retire le
     * dossier vide. Sert a "supprimer en gardant le contenu", et a la disparition de "Mes parcours".
     */
    suspend fun dissolveFolder(folder: FolderEntity) = database.withTransaction {
        val parentId = folder.parentId
        val children = orderedChildren(folder.id)
        if (!FractionalKey.isValid(folder.sortKey)) renumber(parentId)
        val placedFolder = folders.byIdIncludingDeleted(folder.id) ?: folder
        val next = listOfNotNull(
            folders.minSortKeyAfter(parentId, placedFolder.sortKey), layers.minSortKeyAfter(parentId, placedFolder.sortKey),
        ).minOrNull()
        var previous = placedFolder.sortKey
        children.forEach { child ->
            val key = FractionalKey.between(previous, next)
            when (child) {
                is FolderEntity -> placeFolder(child.id, parentId, key)
                is LayerEntity -> placeLayer(child.id, parentId, key)
            }
            previous = key
        }
        deleteFolderRow(placedFolder)
    }

    /** Les enfants directs, dossiers et couches meles, dans l'ordre de l'arbre (cf. DrawerTree.children). */
    suspend fun orderedChildren(parentId: Long?): List<Any> =
        (folders.children(parentId) + layers.children(parentId)).sortedWith(TREE_ORDER)

    /**
     * Range l'element ([kind] : "folder" ou "layer") dans [parentId], au rang [index] parmi ses nouveaux freres
     * (l'element lui-meme exclu). Seule sa cle change.
     */
    suspend fun placeAt(kind: String, id: Long, parentId: Long?, index: Int) = database.withTransaction {
        var keys = orderedChildren(parentId).filterNot { sameElement(it, kind, id) }.map { sortKeyOf(it) }
        if (keys.any { !FractionalKey.isValid(it) } || keys.zipWithNext().any { (first, second) -> first >= second }) {
            // Deux freres de meme cle (fusion), ou une cle absente : une renumerotation, une seule fois.
            renumber(parentId)
            keys = orderedChildren(parentId).filterNot { sameElement(it, kind, id) }.map { sortKeyOf(it) }
        }
        val position = index.coerceIn(0, keys.size)
        val key = FractionalKey.between(keys.getOrNull(position - 1), keys.getOrNull(position))
        when (kind) {
            "folder" -> placeFolder(id, parentId, key)
            else -> placeLayer(id, parentId, key)
        }
    }

    private suspend fun renumber(parentId: Long?) {
        val children = orderedChildren(parentId)
        FractionalKey.sequence(children.size).zip(children).forEach { (key, child) ->
            when (child) {
                is FolderEntity -> placeFolder(child.id, parentId, key)
                is LayerEntity -> placeLayer(child.id, parentId, key)
            }
        }
    }

    /**
     * Retire la ligne d'un dossier. Connu du serveur, il reste en tombstone jusqu'a l'envoi de la suppression ;
     * sinon il disparait, comme avant la synchronisation. Son contenu se traite a part (cf. MainViewModel).
     */
    suspend fun deleteFolderRow(folder: FolderEntity) {
        if (folder.serverRevision != null) folders.markDeleted(folder.id, clock()) else folders.erase(folder.id)
    }

    // ---------- couches ----------

    /** Une couche neuve, rangee a la fin de son dossier : sa cle et ses dates sont posees ici. */
    suspend fun insertNewLayer(draft: LayerEntity): Long = database.withTransaction {
        val now = clock()
        layers.insert(stampAll(draft.copy(sortKey = keyAtEnd(draft.folderId), createdAt = now), now))
    }

    /**
     * Ecrit une couche entiere, [after], a la place de [before] : seules les dates des champs qui changent
     * avancent. Sert aux retouches de geometrie, qui refont aussi les mesures.
     */
    suspend fun updateLayer(before: LayerEntity, after: LayerEntity) = layers.update(stampChanges(before, after, clock()))

    suspend fun renameLayer(id: Long, name: String) = layers.rename(id, name, clock())

    suspend fun setLayerColor(id: Long, color: String) = layers.setColor(id, color, clock())

    suspend fun updateLayerSchema(id: Long, schema: String) = layers.updateSchema(id, schema, clock())

    /** Range une couche a la fin de [folderId] (le choix "Deplacer" du menu). */
    suspend fun moveLayerToEnd(id: Long, folderId: Long?) = database.withTransaction { layers.place(id, folderId, keyAtEnd(folderId), clock()) }

    suspend fun placeLayer(id: Long, folderId: Long?, sortKey: String) = layers.place(id, folderId, sortKey, clock())

    /** Retire la ligne d'une couche : tombstone si le serveur la connait, effacement sinon. Les fichiers a part. */
    suspend fun deleteLayerRow(layer: LayerEntity) {
        if (layer.serverRevision != null) layers.markDeleted(layer.id, clock()) else layers.erase(layer.id)
    }

    /**
     * Remet une couche dans l'etat d'une photographie prise avant une retouche (cf. TunturoRepository.restoreLayers),
     * sous son id et son uuid d'origine, tombstone levee. Les champs que l'annulation change sont dates
     * maintenant : pour le serveur, revenir en arriere est une modification comme une autre.
     */
    suspend fun restoreLayer(snapshot: LayerEntity) = database.withTransaction {
        val current = layers.byIdIncludingDeleted(snapshot.id)
        val restored = snapshot.copy(
            deletedAt = null, serverRevision = current?.serverRevision ?: snapshot.serverRevision,
        )
        // Effacee entre-temps (inconnue du serveur) : elle revient comme une couche neuve pour lui.
        layers.insert(if (current == null) stampAll(restored, clock()) else stampChanges(current, restored, clock()))
    }

    /** Les tombstones deja envoyees de plus de 90 jours : le serveur a purge sa corbeille, on purge aussi. */
    suspend fun purgeSentTombstones() = database.withTransaction {
        val before = clock() - TOMBSTONE_RETENTION_MILLIS
        folders.purgeSentTombstones(before)
        layers.purgeSentTombstones(before)
    }

    companion object {
        /** L'ordre de l'arbre : la cle, puis les dossiers avant les couches, puis l'identifiant. */
        val TREE_ORDER: Comparator<Any> = compareBy({ sortKeyOf(it) }, { if (it is FolderEntity) 0 else 1 }, { idOf(it) })

        fun sortKeyOf(element: Any): String = when (element) {
            is FolderEntity -> element.sortKey
            is LayerEntity -> element.sortKey
            else -> ""
        }

        private fun idOf(element: Any): Long = when (element) {
            is FolderEntity -> element.id
            is LayerEntity -> element.id
            else -> 0
        }

        private fun sameElement(element: Any, kind: String, id: Long): Boolean =
            (kind == "folder" && element is FolderEntity && element.id == id) ||
                (kind != "folder" && element is LayerEntity && element.id == id)

        const val BUNDLED_SOURCE = "bundled"
        const val TOMBSTONE_RETENTION_MILLIS = 90L * 24 * 60 * 60 * 1000

        /** La cle d'une couche pas encore rangee : [insertNewLayer] la remplace. */
        const val UNPLACED = ""

        /**
         * [after], avec la date [now] sur chaque champ synchronise qui differe de [before], puis `updatedAt` et
         * `pendingSync` si l'un d'eux a change. Rien ne bouge si seuls des champs locaux changent.
         */
        fun stampChanges(before: LayerEntity, after: LayerEntity, now: Long): LayerEntity {
            val nameChanged = before.name != after.name
            val positionChanged = before.folderId != after.folderId || before.sortKey != after.sortKey
            val colorChanged = before.color != after.color
            val descriptionChanged = before.description != after.description
            val linkChanged = before.link != after.link
            val disciplineChanged = before.routingProfile != after.routingProfile
            val geometryChanged = geometryOf(before) != geometryOf(after)
            val deletionChanged = before.deletedAt != after.deletedAt
            val anyChanged = nameChanged || positionChanged || colorChanged || descriptionChanged ||
                linkChanged || disciplineChanged || geometryChanged || deletionChanged
            if (!anyChanged) return after
            return after.copy(
                nameUpdatedAt = if (nameChanged) now else after.nameUpdatedAt,
                positionUpdatedAt = if (positionChanged) now else after.positionUpdatedAt,
                colorUpdatedAt = if (colorChanged) now else after.colorUpdatedAt,
                descriptionUpdatedAt = if (descriptionChanged) now else after.descriptionUpdatedAt,
                linkUpdatedAt = if (linkChanged) now else after.linkUpdatedAt,
                disciplineUpdatedAt = if (disciplineChanged) now else after.disciplineUpdatedAt,
                geometryUpdatedAt = if (geometryChanged) now else after.geometryUpdatedAt,
                updatedAt = now,
                pendingSync = !after.localOnly && after.source != BUNDLED_SOURCE,
            )
        }

        /** Toutes les dates a [now] : une couche que le serveur ne connait pas encore. */
        fun stampAll(layer: LayerEntity, now: Long): LayerEntity = layer.copy(
            updatedAt = now, nameUpdatedAt = now, positionUpdatedAt = now, colorUpdatedAt = now,
            descriptionUpdatedAt = now, linkUpdatedAt = now, disciplineUpdatedAt = now, geometryUpdatedAt = now,
            serverRevision = null, deletedAt = null,
            pendingSync = !layer.localOnly && layer.source != BUNDLED_SOURCE,
        )

        /** Ce qui decrit la matiere d'une couche : le fichier et tout ce qu'on en a mesure. */
        private fun geometryOf(layer: LayerEntity): List<Any?> = listOf(
            layer.geometryFile, layer.schemaJson, layer.distance, layer.ascent, layer.descent, layer.minEle,
            layer.maxEle, layer.movingTime, layer.hasZ, layer.hasTime, layer.hasLine, layer.hasPoints,
            layer.west, layer.south, layer.east, layer.north,
        )
    }
}
