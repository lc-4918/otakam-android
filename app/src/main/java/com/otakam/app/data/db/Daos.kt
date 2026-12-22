package com.otakam.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Les dossiers. Les lectures ignorent les tombstones (`deletedAt`). Les ecritures ne s'appellent que depuis
 * [com.otakam.app.data.repo.LibraryWrites] : chacune pose la date du champ touche, `updatedAt` et
 * `pendingSync` (verifie par DaoWritesTest).
 */
@Dao
interface FolderDao {
    @Query("SELECT * FROM folders WHERE deletedAt IS NULL ORDER BY sortKey, name") fun all(): Flow<List<FolderEntity>>
    @Query("SELECT * FROM folders WHERE id=:id") suspend fun byIdIncludingDeleted(id: Long): FolderEntity?
    @Insert suspend fun insert(f: FolderEntity): Long
    @Query("UPDATE folders SET name=:name, nameUpdatedAt=:now, updatedAt=:now, pendingSync=(localOnly=0) WHERE id=:id")
    suspend fun rename(id: Long, name: String, now: Long)
    @Query("UPDATE folders SET parentId=:parentId, sortKey=:sortKey, positionUpdatedAt=:now, updatedAt=:now, pendingSync=(localOnly=0) WHERE id=:id")
    suspend fun place(id: Long, parentId: Long?, sortKey: String, now: Long)
    @Query("SELECT MAX(sortKey) FROM folders WHERE parentId IS :parentId AND deletedAt IS NULL AND sortKey != ''")
    suspend fun maxSortKey(parentId: Long?): String?
    @Query("SELECT MIN(sortKey) FROM folders WHERE parentId IS :parentId AND deletedAt IS NULL AND sortKey != ''")
    suspend fun minSortKey(parentId: Long?): String?
    @Query("SELECT MIN(sortKey) FROM folders WHERE parentId IS :parentId AND deletedAt IS NULL AND sortKey > :after")
    suspend fun minSortKeyAfter(parentId: Long?, after: String): String?
    @Query("SELECT * FROM folders WHERE parentId IS :parentId AND deletedAt IS NULL")
    suspend fun children(parentId: Long?): List<FolderEntity>
    @Query("UPDATE folders SET deletedAt=:now, updatedAt=:now, pendingSync=(localOnly=0) WHERE id=:id")
    suspend fun markDeleted(id: Long, now: Long)
    @Query("DELETE FROM folders WHERE id=:id") suspend fun erase(id: Long)
    @Query("UPDATE folders SET localOnly=1, pendingSync=0 WHERE id=:id") suspend fun markLocalOnly(id: Long)
    /** Les tombstones deja envoyees, plus vieilles que [before] : le serveur les a purgees aussi. */
    @Query("DELETE FROM folders WHERE deletedAt IS NOT NULL AND deletedAt < :before AND pendingSync=0")
    suspend fun purgeSentTombstones(before: Long)

    // ---------- la synchronisation (cf. data/sync/SyncEngine) ----------

    @Query("SELECT * FROM folders") suspend fun everything(): List<FolderEntity>
    @Query("SELECT * FROM folders WHERE uuid=:uuid") suspend fun byUuid(uuid: String): FolderEntity?
    @Query("SELECT * FROM folders WHERE pendingSync=1 AND localOnly=0") suspend fun pending(): List<FolderEntity>

    /** Ecrit une ligne recue du serveur, telle quelle : aucune date n'avance, rien n'est a renvoyer. */
    @Update suspend fun update(f: FolderEntity)

    /** Le serveur connait le dossier : ses prochains envois seront des modifications. */
    @Query("UPDATE folders SET serverRevision=COALESCE(serverRevision, 0) WHERE id=:id")
    suspend fun markKnown(id: Long)

    /** Le serveur a pris l'envoi en compte : plus rien a envoyer, sauf si la ligne a change entre-temps. */
    @Query("UPDATE folders SET pendingSync=0 WHERE id=:id AND updatedAt=:updatedAt")
    suspend fun markSent(id: Long, updatedAt: Long)

    /** Inconnu du serveur (purge, autre compte) : a renvoyer en entier. */
    @Query("UPDATE folders SET serverRevision=NULL, pendingSync=(localOnly=0) WHERE id=:id")
    suspend fun forgetServer(id: Long)

    @Query("UPDATE folders SET uuid=:uuid WHERE id=:id") suspend fun changeUuid(id: Long, uuid: String)
}

/** Les couches. Memes regles que [FolderDao]. `visible` et `slopeColored` restent locaux : sans date. */
@Dao
interface LayerDao {
    @Query("SELECT * FROM layers WHERE deletedAt IS NULL ORDER BY name") fun all(): Flow<List<LayerEntity>>
    @Query("SELECT * FROM layers WHERE id=:id AND deletedAt IS NULL") suspend fun byId(id: Long): LayerEntity?
    @Query("SELECT * FROM layers WHERE id=:id") suspend fun byIdIncludingDeleted(id: Long): LayerEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(l: LayerEntity): Long
    /** Une ligne entiere : seulement depuis LibraryWrites, qui date les champs changes. */
    @Update suspend fun update(l: LayerEntity)
    /** La publication sur otakam.com : locale, sans date ni synchronisation. */
    @Query("UPDATE layers SET publicationId=:publicationId WHERE id=:id")
    suspend fun setPublicationId(id: Long, publicationId: String?)
    @Query("UPDATE layers SET name=:name, nameUpdatedAt=:now, updatedAt=:now, pendingSync=(localOnly=0 AND source!='bundled') WHERE id=:id")
    suspend fun rename(id: Long, name: String, now: Long)
    @Query("UPDATE layers SET folderId=:folderId, sortKey=:sortKey, positionUpdatedAt=:now, updatedAt=:now, pendingSync=(localOnly=0 AND source!='bundled') WHERE id=:id")
    suspend fun place(id: Long, folderId: Long?, sortKey: String, now: Long)
    @Query("UPDATE layers SET schemaJson=:schema, geometryUpdatedAt=:now, updatedAt=:now, pendingSync=(localOnly=0 AND source!='bundled') WHERE id=:id")
    suspend fun updateSchema(id: Long, schema: String, now: Long)
    @Query("UPDATE layers SET visible=:v WHERE id=:id") suspend fun setVisible(id: Long, v: Boolean)
    /**
     * La visibilite de toutes les couches de ces dossiers, en UNE requete : la liste ne se reemet qu'une fois,
     * et tous les interrupteurs basculent ensemble. Une ecriture par couche les faisait basculer un a un,
     * dans le desordre, en plus d'une seconde pour 26 couches.
     */
    @Query("UPDATE layers SET visible=:visible WHERE folderId IN (:folderIds)")
    suspend fun setVisibleInFolders(folderIds: Collection<Long>, visible: Boolean)
    @Query("UPDATE layers SET color=:c, colorUpdatedAt=:now, updatedAt=:now, pendingSync=(localOnly=0 AND source!='bundled') WHERE id=:id")
    suspend fun setColor(id: Long, c: String, now: Long)
    @Query("UPDATE layers SET slopeColored=:on WHERE id=:id") suspend fun setSlopeColored(id: Long, on: Boolean)
    @Query("SELECT color FROM layers WHERE folderId IS :folderId AND deletedAt IS NULL")
    suspend fun colorsInFolder(folderId: Long?): List<String>
    @Query("SELECT MAX(sortKey) FROM layers WHERE folderId IS :folderId AND deletedAt IS NULL AND sortKey != ''")
    suspend fun maxSortKey(folderId: Long?): String?
    @Query("SELECT MIN(sortKey) FROM layers WHERE folderId IS :folderId AND deletedAt IS NULL AND sortKey != ''")
    suspend fun minSortKey(folderId: Long?): String?
    @Query("SELECT MIN(sortKey) FROM layers WHERE folderId IS :folderId AND deletedAt IS NULL AND sortKey > :after")
    suspend fun minSortKeyAfter(folderId: Long?, after: String): String?
    @Query("SELECT * FROM layers WHERE folderId IS :folderId AND deletedAt IS NULL")
    suspend fun children(folderId: Long?): List<LayerEntity>
    @Query("UPDATE layers SET deletedAt=:now, updatedAt=:now, pendingSync=(localOnly=0 AND source!='bundled') WHERE id=:id")
    suspend fun markDeleted(id: Long, now: Long)
    @Query("DELETE FROM layers WHERE id=:id") suspend fun erase(id: Long)
    @Query("UPDATE layers SET localOnly=1, pendingSync=0 WHERE id=:id") suspend fun markLocalOnly(id: Long)
    @Query("DELETE FROM layers WHERE deletedAt IS NOT NULL AND deletedAt < :before AND pendingSync=0")
    suspend fun purgeSentTombstones(before: Long)

    // ---------- la synchronisation (cf. data/sync/SyncEngine) ----------

    @Query("SELECT * FROM layers") suspend fun everything(): List<LayerEntity>
    @Query("SELECT * FROM layers WHERE uuid=:uuid") suspend fun byUuid(uuid: String): LayerEntity?
    @Query("SELECT * FROM layers WHERE pendingSync=1 AND localOnly=0 AND source!='bundled'")
    suspend fun pending(): List<LayerEntity>

    /**
     * La derniere modification a envoyer, dossiers et couches confondus ; null quand rien n'attend. Change a
     * chaque retouche : de quoi lancer une synchronisation peu apres (cf. SyncCoordinator).
     */
    @Query("SELECT MAX(updatedAt) FROM (SELECT updatedAt FROM folders WHERE pendingSync=1 AND localOnly=0 " +
        "UNION ALL SELECT updatedAt FROM layers WHERE pendingSync=1 AND localOnly=0 AND source!='bundled')")
    fun lastPendingChange(): Flow<Long?>

    @Query("SELECT (SELECT COUNT(*) FROM folders WHERE pendingSync=1 AND localOnly=0) + " +
        "(SELECT COUNT(*) FROM layers WHERE pendingSync=1 AND localOnly=0 AND source!='bundled')")
    suspend fun pendingCount(): Int

    /**
     * Le serveur connait la couche, et [geometryVersion] / [geometrySyncedAt] decrivent le trace qu'il a. Vrai
     * meme si la ligne a change pendant l'envoi : le prochain envoi partira de cette version.
     */
    @Query("UPDATE layers SET serverRevision=COALESCE(serverRevision, 0), geometryVersion=:geometryVersion, geometrySyncedAt=:geometrySyncedAt WHERE id=:id")
    suspend fun markKnown(id: Long, geometryVersion: Int?, geometrySyncedAt: Long?)

    /** Le serveur a pris l'envoi en compte : plus rien a envoyer, sauf si la ligne a change entre-temps. */
    @Query("UPDATE layers SET pendingSync=0 WHERE id=:id AND updatedAt=:updatedAt")
    suspend fun markSent(id: Long, updatedAt: Long)

    @Query("UPDATE layers SET serverRevision=NULL, geometryVersion=NULL, geometrySyncedAt=NULL, pendingSync=(localOnly=0 AND source!='bundled') WHERE id=:id")
    suspend fun forgetServer(id: Long)

    @Query("UPDATE layers SET uuid=:uuid WHERE id=:id") suspend fun changeUuid(id: Long, uuid: String)
}

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY sortOrder, name") fun all(): Flow<List<ProviderEntity>>
    @Query("SELECT * FROM providers WHERE id=:id") suspend fun byId(id: String): ProviderEntity?
    @Query("SELECT COUNT(*) FROM providers") suspend fun count(): Int
    @Upsert suspend fun upsert(p: ProviderEntity)
    @Upsert suspend fun upsertAll(list: List<ProviderEntity>)
    @Delete suspend fun delete(p: ProviderEntity)
    @Query("UPDATE providers SET folderId=:folderId WHERE id=:id") suspend fun move(id: String, folderId: Long?)
    @Query("UPDATE providers SET sortOrder=:o WHERE id=:id") suspend fun setSort(id: String, o: Int)
    @Query("UPDATE providers SET checkedOrder=:o WHERE id=:id") suspend fun setCheckedOrder(id: String, o: Int)
    /** Le plus grand rang de cochage, fonds et composites confondus (cf. ProviderEntity.checkedOrder). */
    @Query("SELECT MAX(m) FROM (SELECT MAX(checkedOrder) AS m FROM providers UNION ALL SELECT MAX(checkedOrder) FROM composites)")
    suspend fun maxCheckedOrder(): Int?
}

@Dao
interface CompositeDao {
    @Query("SELECT * FROM composites ORDER BY sortOrder, name") fun all(): Flow<List<CompositeEntity>>
    @Upsert suspend fun upsert(c: CompositeEntity)
    @Upsert suspend fun upsertAll(list: List<CompositeEntity>)
    @Delete suspend fun delete(c: CompositeEntity)
    @Query("UPDATE composites SET folderId=:folderId WHERE id=:id") suspend fun move(id: Long, folderId: Long?)
    @Query("UPDATE composites SET sortOrder=:o WHERE id=:id") suspend fun setSort(id: Long, o: Int)
    @Query("UPDATE composites SET checkedOrder=:o WHERE id=:id") suspend fun setCheckedOrder(id: Long, o: Int)
    @Query("SELECT * FROM composites WHERE id=:id") suspend fun byId(id: Long): CompositeEntity?
    @Query("SELECT id FROM composites WHERE backgroundProviderId=:background AND foregroundProviderId=:foreground ORDER BY id LIMIT 1")
    suspend fun idOf(background: String, foreground: String): Long?
}

@Dao
interface BasemapFolderDao {
    @Query("SELECT * FROM basemap_folders ORDER BY sortOrder, name") fun all(): Flow<List<BasemapFolderEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(f: BasemapFolderEntity): Long
    @Delete suspend fun delete(f: BasemapFolderEntity)
    @Query("UPDATE basemap_folders SET name=:name WHERE id=:id") suspend fun rename(id: Long, name: String)
    @Query("UPDATE basemap_folders SET parentId=:parentId WHERE id=:id") suspend fun move(id: Long, parentId: Long?)
    @Query("UPDATE basemap_folders SET sortOrder=:o WHERE id=:id") suspend fun setSort(id: Long, o: Int)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id=0") fun flow(): Flow<SettingsEntity?>
    @Query("SELECT * FROM settings WHERE id=0") suspend fun get(): SettingsEntity?
    @Upsert suspend fun upsert(s: SettingsEntity)
}
