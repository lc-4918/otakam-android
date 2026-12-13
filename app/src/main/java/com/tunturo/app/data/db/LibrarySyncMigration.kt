package com.tunturo.app.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import com.tunturo.app.data.sync.FractionalKey
import java.util.UUID

/**
 * Migration 94 vers 95 : les dossiers et les couches se preparent a la synchronisation avec le compte du site
 * (TL-28). Rien ne change a l'ecran.
 *
 * - `uuid` : tire ici, une fois, pour chaque ligne.
 * - `sortKey` remplace `sortOrder` : les cles fractionnaires sont posees dans l'ordre que l'arbre montrait
 *   (rang, dossiers avant couches a rang egal, puis identifiant), fratrie par fratrie.
 * - `importedAt` devient `createdAt` pour les couches ; un dossier n'avait pas de date, il prend celle de la
 *   migration. Toutes les dates par champ partent de `createdAt`.
 * - Tout est a envoyer (`pendingSync`), sauf les couches integrees (`bundled`). La demonstration est reconnue
 *   au demarrage (cf. TunturoRepository), pas ici : son nom depend de la langue.
 *
 * SQLite ne sait ni renommer ni supprimer une colonne sur les versions d'Android visees : les deux tables sont
 * recopiees. Le SQL des tables est celui que Room genere pour les entites (AppDatabase_Impl), au caractere pres :
 * Room refuse d'ouvrir une base dont le schema differe (verifie par LibrarySyncMigrationTest).
 */
internal object LibrarySyncMigration {

    const val CREATE_FOLDERS = "CREATE TABLE IF NOT EXISTS `folders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `parentId` INTEGER, `sortKey` TEXT NOT NULL, " +
        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `nameUpdatedAt` INTEGER NOT NULL, " +
        "`positionUpdatedAt` INTEGER NOT NULL, `serverRevision` INTEGER, `pendingSync` INTEGER NOT NULL, " +
        "`deletedAt` INTEGER, `localOnly` INTEGER NOT NULL)"

    const val CREATE_LAYERS = "CREATE TABLE IF NOT EXISTS `layers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `folderId` INTEGER, `link` TEXT, `description` TEXT, " +
        "`source` TEXT NOT NULL, `geometryFile` TEXT NOT NULL, `color` TEXT NOT NULL, `schemaJson` TEXT NOT NULL, " +
        "`distance` REAL NOT NULL, `ascent` REAL NOT NULL, `descent` REAL NOT NULL, `minEle` REAL NOT NULL, " +
        "`maxEle` REAL NOT NULL, `movingTime` REAL, `hasZ` INTEGER NOT NULL, `hasTime` INTEGER NOT NULL, " +
        "`hasLine` INTEGER NOT NULL, `hasPoints` INTEGER NOT NULL, `visible` INTEGER NOT NULL, " +
        "`sortKey` TEXT NOT NULL, `west` REAL NOT NULL, `south` REAL NOT NULL, `east` REAL NOT NULL, " +
        "`north` REAL NOT NULL, `slopeColored` INTEGER NOT NULL, `routingProfile` TEXT, " +
        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `nameUpdatedAt` INTEGER NOT NULL, " +
        "`positionUpdatedAt` INTEGER NOT NULL, `colorUpdatedAt` INTEGER NOT NULL, " +
        "`descriptionUpdatedAt` INTEGER NOT NULL, `linkUpdatedAt` INTEGER NOT NULL, " +
        "`disciplineUpdatedAt` INTEGER NOT NULL, `geometryUpdatedAt` INTEGER NOT NULL, `serverRevision` INTEGER, " +
        "`pendingSync` INTEGER NOT NULL, `deletedAt` INTEGER, `localOnly` INTEGER NOT NULL)"

    const val INDEX_FOLDERS = "CREATE UNIQUE INDEX IF NOT EXISTS `index_folders_uuid` ON `folders` (`uuid`)"
    const val INDEX_LAYERS = "CREATE UNIQUE INDEX IF NOT EXISTS `index_layers_uuid` ON `layers` (`uuid`)"

    /** Les colonnes que les couches gardent telles quelles. */
    private const val KEPT_LAYER_COLUMNS = "id, name, folderId, link, description, source, geometryFile, color, " +
        "schemaJson, distance, ascent, descent, minEle, maxEle, movingTime, hasZ, hasTime, hasLine, hasPoints, " +
        "visible, west, south, east, north, slopeColored, routingProfile"

    /** Un element de l'arbre, tel que la base 94 le rangeait. */
    private data class Node(val isFolder: Boolean, val id: Long, val parentId: Long?, val sortOrder: Int)

    fun migrate(db: SupportSQLiteDatabase, now: Long) {
        val nodes = mutableListOf<Node>()
        db.query("SELECT id, parentId, sortOrder FROM folders").use { cursor ->
            while (cursor.moveToNext()) {
                nodes += Node(true, cursor.getLong(0), if (cursor.isNull(1)) null else cursor.getLong(1), cursor.getInt(2))
            }
        }
        db.query("SELECT id, folderId, sortOrder FROM layers").use { cursor ->
            while (cursor.moveToNext()) {
                nodes += Node(false, cursor.getLong(0), if (cursor.isNull(1)) null else cursor.getLong(1), cursor.getInt(2))
            }
        }
        val keys = sortKeys(nodes)

        db.execSQL(CREATE_FOLDERS.replace("`folders`", "`folders_new`"))
        db.execSQL(
            "INSERT INTO folders_new (id, uuid, name, parentId, sortKey, createdAt, updatedAt, nameUpdatedAt, " +
                "positionUpdatedAt, serverRevision, pendingSync, deletedAt, localOnly) " +
                "SELECT id, 'uuid-' || id, name, parentId, '', ?, ?, ?, ?, NULL, 1, NULL, 0 FROM folders",
            arrayOf<Any>(now, now, now, now),
        )
        db.execSQL(CREATE_LAYERS.replace("`layers`", "`layers_new`"))
        db.execSQL(
            "INSERT INTO layers_new ($KEPT_LAYER_COLUMNS, uuid, sortKey, createdAt, updatedAt, nameUpdatedAt, " +
                "positionUpdatedAt, colorUpdatedAt, descriptionUpdatedAt, linkUpdatedAt, disciplineUpdatedAt, " +
                "geometryUpdatedAt, serverRevision, pendingSync, deletedAt, localOnly) " +
                "SELECT $KEPT_LAYER_COLUMNS, 'uuid-' || id, '', importedAt, importedAt, importedAt, importedAt, " +
                "importedAt, importedAt, importedAt, importedAt, importedAt, NULL, " +
                "CASE WHEN source = 'bundled' THEN 0 ELSE 1 END, NULL, 0 FROM layers"
        )
        nodes.forEach { node ->
            val table = if (node.isFolder) "folders_new" else "layers_new"
            db.execSQL(
                "UPDATE $table SET uuid = ?, sortKey = ? WHERE id = ?",
                arrayOf<Any>(UUID.randomUUID().toString(), keys.getValue(node), node.id),
            )
        }
        db.execSQL("DROP TABLE folders")
        db.execSQL("ALTER TABLE folders_new RENAME TO folders")
        db.execSQL("DROP TABLE layers")
        db.execSQL("ALTER TABLE layers_new RENAME TO layers")
        db.execSQL(INDEX_FOLDERS)
        db.execSQL(INDEX_LAYERS)
    }

    /** Une cle par element, fratrie par fratrie, dans l'ordre de l'arbre de la base 94. */
    private fun sortKeys(nodes: List<Node>): Map<Node, String> {
        val keys = HashMap<Node, String>()
        nodes.groupBy { it.parentId }.values.forEach { siblings ->
            val ordered = siblings.sortedWith(compareBy({ it.sortOrder }, { if (it.isFolder) 0 else 1 }, { it.id }))
            FractionalKey.sequence(ordered.size).zip(ordered).forEach { (key, node) -> keys[node] = key }
        }
        return keys
    }
}
