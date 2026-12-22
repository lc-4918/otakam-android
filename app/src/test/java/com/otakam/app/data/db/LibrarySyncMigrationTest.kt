package com.otakam.app.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.otakam.app.data.sync.FractionalKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Migration 94 vers 95 (cf. [LibrarySyncMigration]) rejouee sur un SQLite reel. */
@RunWith(RobolectricTestRunner::class)
class LibrarySyncMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun database(name: String, create: (SupportSQLiteDatabase) -> Unit): SupportSQLiteDatabase =
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("$name-${System.nanoTime()}.db")
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) = create(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build(),
        ).writableDatabase

    /** Les deux tables telles que Room les creait en base 94. */
    private fun createVersion94(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `folders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `parentId` INTEGER, `sortOrder` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `layers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `folderId` INTEGER, `link` TEXT, `description` TEXT, `source` TEXT NOT NULL, `importedAt` INTEGER NOT NULL, `geometryFile` TEXT NOT NULL, `color` TEXT NOT NULL, `schemaJson` TEXT NOT NULL, `distance` REAL NOT NULL, `ascent` REAL NOT NULL, `descent` REAL NOT NULL, `minEle` REAL NOT NULL, `maxEle` REAL NOT NULL, `movingTime` REAL, `hasZ` INTEGER NOT NULL, `hasTime` INTEGER NOT NULL, `hasLine` INTEGER NOT NULL, `hasPoints` INTEGER NOT NULL, `visible` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `west` REAL NOT NULL, `south` REAL NOT NULL, `east` REAL NOT NULL, `north` REAL NOT NULL, `slopeColored` INTEGER NOT NULL, `routingProfile` TEXT)")
    }

    private fun insertLayer(db: SupportSQLiteDatabase, id: Long, folderId: Long?, sortOrder: Int, source: String = "import", importedAt: Long = 1000L * id) {
        db.execSQL(
            "INSERT INTO layers VALUES (?, ?, ?, 'https://exemple.fr', 'desc', ?, ?, 'f$id.geojson', '#123456', '[]', 1.5, 2.0, 3.0, 4.0, 5.0, NULL, 1, 0, 1, 0, 1, ?, 1.0, 2.0, 3.0, 4.0, 1, 'hiking')",
            arrayOf<Any?>(id, "Couche $id", folderId, source, importedAt, sortOrder),
        )
    }

    private fun <T> rows(db: SupportSQLiteDatabase, sql: String, read: (android.database.Cursor) -> T): List<T> =
        db.query(sql).use { cursor -> generateSequence { if (cursor.moveToNext()) read(cursor) else null }.toList() }

    /** Les enfants de [parentId] dans l'ordre de l'arbre de la base 95 : "f<id>" ou "l<id>". */
    private fun treeOrder(db: SupportSQLiteDatabase, parentId: Long?): List<String> {
        val condition = if (parentId == null) "IS NULL" else "= $parentId"
        return rows(
            db,
            "SELECT 'f' || id, sortKey, 0 AS kind, id FROM folders WHERE parentId $condition " +
                "UNION ALL SELECT 'l' || id, sortKey, 1, id FROM layers WHERE folderId $condition ORDER BY 2, 3, 4",
        ) { it.getString(0) }
    }

    @Test fun `migration keeps the tree order with fractional keys`() {
        val db = database("order") { createVersion94(it) }
        db.execSQL("INSERT INTO folders VALUES (1, 'Rando', NULL, 2), (2, 'Velo', NULL, 0), (3, 'Sous', 1, 5)")
        insertLayer(db, 10, null, 1)
        insertLayer(db, 11, null, 2)   // meme rang que le dossier 1 : le dossier passe devant
        insertLayer(db, 12, 1, 9)
        insertLayer(db, 13, 1, 0)
        LibrarySyncMigration.migrate(db, now = 5_000L)

        assertEquals(listOf("f2", "l10", "f1", "l11"), treeOrder(db, null))
        assertEquals(listOf("l13", "f3", "l12"), treeOrder(db, 1))
        rows(db, "SELECT sortKey FROM folders UNION ALL SELECT sortKey FROM layers") { it.getString(0) }
            .forEach { assertTrue(it, FractionalKey.isValid(it)) }
        db.close()
    }

    @Test fun `migration dates every field from the creation date and marks rows to send`() {
        val db = database("dates") { createVersion94(it) }
        db.execSQL("INSERT INTO folders VALUES (1, 'Rando', NULL, 0)")
        insertLayer(db, 10, 1, 0, importedAt = 1234L)
        insertLayer(db, 11, null, 0, source = "bundled", importedAt = 99L)
        LibrarySyncMigration.migrate(db, now = 5_000L)

        val folder = rows(db, "SELECT createdAt, updatedAt, nameUpdatedAt, positionUpdatedAt, pendingSync, localOnly, serverRevision, deletedAt FROM folders") { cursor ->
            (0..5).map { cursor.getLong(it) } + listOf(cursor.isNull(6), cursor.isNull(7))
        }.single()
        assertEquals(listOf<Any>(5_000L, 5_000L, 5_000L, 5_000L, 1L, 0L, true, true), folder)

        val layerDates = rows(db, "SELECT createdAt, updatedAt, nameUpdatedAt, positionUpdatedAt, colorUpdatedAt, descriptionUpdatedAt, linkUpdatedAt, disciplineUpdatedAt, geometryUpdatedAt FROM layers WHERE id = 10") { cursor ->
            (0..8).map { cursor.getLong(it) }
        }.single()
        assertEquals(List(9) { 1234L }, layerDates)
        assertEquals(listOf(1L, 0L), rows(db, "SELECT pendingSync FROM layers ORDER BY id") { it.getLong(0) })

        // Les colonnes gardees ne bougent pas.
        val kept = rows(db, "SELECT name, folderId, link, description, source, geometryFile, color, schemaJson, distance, maxEle, movingTime, hasZ, visible, north, slopeColored, routingProfile FROM layers WHERE id = 10") { cursor ->
            listOf(cursor.getString(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3), cursor.getString(4),
                cursor.getString(5), cursor.getString(6), cursor.getString(7), cursor.getDouble(8), cursor.getDouble(9),
                cursor.isNull(10), cursor.getInt(11), cursor.getInt(12), cursor.getDouble(13), cursor.getInt(14), cursor.getString(15))
        }.single()
        assertEquals(listOf<Any?>("Couche 10", 1L, "https://exemple.fr", "desc", "import", "f10.geojson", "#123456", "[]",
            1.5, 5.0, true, 1, 1, 4.0, 1, "hiking"), kept)
        db.close()
    }

    @Test fun `migration gives each row its own uuid`() {
        val db = database("uuid") { createVersion94(it) }
        db.execSQL("INSERT INTO folders VALUES (1, 'A', NULL, 0), (2, 'B', NULL, 1)")
        (10L..14L).forEach { insertLayer(db, it, null, it.toInt()) }
        LibrarySyncMigration.migrate(db, now = 1L)
        val uuids = rows(db, "SELECT uuid FROM folders UNION ALL SELECT uuid FROM layers") { it.getString(0) }
        assertEquals(7, uuids.toSet().size)
        uuids.forEach { java.util.UUID.fromString(it) }
        db.close()
    }

    @Test fun `migration on an empty library works`() {
        val db = database("empty") { createVersion94(it) }
        LibrarySyncMigration.migrate(db, now = 1L)
        assertEquals(0, rows(db, "SELECT id FROM layers") { it.getLong(0) }.size)
        db.close()
    }

    /** Room refuse d'ouvrir une base dont une table differe de ses entites : les tables migrees doivent etre
     *  identiques a celles d'une base neuve (colonnes, types, NOT NULL, cle, index). */
    @Test fun `migrated tables match the tables Room creates`() {
        val migrated = database("schema") { createVersion94(it) }
        LibrarySyncMigration.migrate(migrated, now = 1L)
        MigrationSql.ADD_LAYER_GEOMETRY_SYNC.forEach(migrated::execSQL)
        migrated.execSQL(MigrationSql.ADD_LAYER_PUBLICATION)
        val fresh = AppDatabase.get(context).openHelper.writableDatabase
        for (table in listOf("folders", "layers")) {
            val describe = { db: SupportSQLiteDatabase ->
                rows(db, "PRAGMA table_info($table)") { c -> listOf(c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getInt(5)) }
            }
            assertEquals(table, describe(fresh), describe(migrated))
            val indexes = { db: SupportSQLiteDatabase ->
                rows(db, "PRAGMA index_list($table)") { c -> c.getString(1) to c.getInt(2) }.filterNot { it.first.startsWith("sqlite_") }.toSet()
            }
            assertEquals(table, indexes(fresh), indexes(migrated))
        }
        migrated.close()
    }

    @Test fun `migration 94 to 95 is declared`() {
        val migration = AppDatabase.ALL_MIGRATIONS.single { it.startVersion == 94 }
        assertEquals(95, migration.endVersion)
        assertEquals(96, AppDatabase.ALL_MIGRATIONS.single { it.startVersion == 95 }.endVersion)
        assertEquals(97, AppDatabase.ALL_MIGRATIONS.single { it.startVersion == 96 }.endVersion)
    }
}
