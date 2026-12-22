package com.example.notely

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Opens a real schema-3 database with notes in it, upgrades it through the shipped migration, and
 * checks that nothing was lost, that a style id from the removed twelve is cleared so the automatic
 * mapping takes over, and that a note already carrying one of the thirteen keeps it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StyleMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun schemaThreeDatabase(): SupportSQLiteDatabase {
        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS notes (" +
                        "id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, body TEXT NOT NULL, " +
                        "checklistJson TEXT NOT NULL, color INTEGER NOT NULL, " +
                        "style INTEGER NOT NULL DEFAULT 0, cardStyle TEXT DEFAULT NULL, " +
                        "labels TEXT NOT NULL, pinned INTEGER NOT NULL, archived INTEGER NOT NULL, " +
                        "trashed INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "deletedAt INTEGER, syncState TEXT NOT NULL, remoteFileId TEXT, remoteVersion TEXT)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("style-migration-test.db")
            .callback(callback)
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun anOldStyleIdIsClearedAndEverythingElseSurvives() {
        val db = schemaThreeDatabase()
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, labels, pinned, " +
                "archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('n1', 'Roof repair', 'Call the roofer', '', 5, 3, 'bold_pastel', 'Home', 1, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', 'f1', '9')"
        )
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, labels, pinned, " +
                "archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('n2', 'Trip', 'Pack', '', 0, 0, 'ticket', 'Travel', 0, 0, 0, " +
                "1000, 2000, NULL, 'DIRTY', NULL, NULL)"
        )
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, labels, pinned, " +
                "archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('n3', 'Plain', 'Nothing', '', 0, 0, NULL, '', 0, 0, 0, " +
                "1000, 2000, NULL, 'DIRTY', NULL, NULL)"
        )

        NotelyDatabase.MIGRATION_3_4.migrate(db)

        db.query("SELECT id, title, body, cardStyle, styleMeta, labels, pinned FROM notes ORDER BY id").use { c ->
            assertEquals(3, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("n1", c.getString(0))
            assertEquals("Roof repair", c.getString(1))
            assertEquals("Call the roofer", c.getString(2))
            assertNull("an id from the removed twelve is cleared", c.getString(3))
            assertNull("styleMeta starts empty", c.getString(4))
            assertEquals("Home", c.getString(5))
            assertEquals(1, c.getInt(6))

            assertTrue(c.moveToNext())
            assertEquals("n2", c.getString(0))
            assertEquals("ticket", c.getString(3))

            assertTrue(c.moveToNext())
            assertEquals("n3", c.getString(0))
            assertNull(c.getString(3))
        }
        db.close()
    }

    private fun schemaFourDatabase(): SupportSQLiteDatabase {
        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS notes (" +
                        "id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, body TEXT NOT NULL, " +
                        "checklistJson TEXT NOT NULL, color INTEGER NOT NULL, " +
                        "style INTEGER NOT NULL DEFAULT 0, cardStyle TEXT DEFAULT NULL, " +
                        "styleMeta TEXT DEFAULT NULL, " +
                        "labels TEXT NOT NULL, pinned INTEGER NOT NULL, archived INTEGER NOT NULL, " +
                        "trashed INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "deletedAt INTEGER, syncState TEXT NOT NULL, remoteFileId TEXT, remoteVersion TEXT)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("style-migration-test-4.db")
            .callback(callback)
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun aBoardingPassNoteIsClearedAndTheRestKeepTheirStyle() {
        val db = schemaFourDatabase()
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, styleMeta, labels, " +
                "pinned, archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('b1', 'Flight', 'Gate 12', '', 0, 0, 'boarding_pass', '{}', 'Travel', 0, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', 'f1', '1')"
        )
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, styleMeta, labels, " +
                "pinned, archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('b2', 'Roof', 'Call the roofer', '', 0, 0, 'ticket', NULL, 'Home', 0, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', NULL, NULL)"
        )

        NotelyDatabase.MIGRATION_4_5.migrate(db)

        db.query("SELECT id, cardStyle FROM notes ORDER BY id").use { c ->
            assertEquals(2, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("b1", c.getString(0))
            assertNull("boarding pass is gone, so the note falls back to the automatic mapping", c.getString(1))
            assertTrue(c.moveToNext())
            assertEquals("ticket", c.getString(1))
        }
        db.close()
    }

    private fun schemaFiveDatabase(): SupportSQLiteDatabase {
        val callback = object : SupportSQLiteOpenHelper.Callback(5) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS notes (" +
                        "id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, body TEXT NOT NULL, " +
                        "checklistJson TEXT NOT NULL, color INTEGER NOT NULL, " +
                        "style INTEGER NOT NULL DEFAULT 0, cardStyle TEXT DEFAULT NULL, " +
                        "styleMeta TEXT DEFAULT NULL, " +
                        "labels TEXT NOT NULL, pinned INTEGER NOT NULL, archived INTEGER NOT NULL, " +
                        "trashed INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "deletedAt INTEGER, syncState TEXT NOT NULL, remoteFileId TEXT, remoteVersion TEXT)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("style-migration-test-5.db")
            .callback(callback)
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun aDreamJournalNoteIsClearedAndTheRestKeepTheirStyle() {
        val db = schemaFiveDatabase()
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, styleMeta, labels, " +
                "pinned, archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('d1', 'Night', 'Flying over the sea', '', 0, 0, 'dream_journal', '{}', 'Dreams', 0, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', 'f1', '1')"
        )
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, styleMeta, labels, " +
                "pinned, archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('d2', 'Goals', 'Ship it', '', 0, 0, 'aurora_ring', NULL, 'Goals', 0, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', NULL, NULL)"
        )

        NotelyDatabase.MIGRATION_5_6.migrate(db)

        db.query("SELECT id, cardStyle FROM notes ORDER BY id").use { c ->
            assertEquals(2, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("d1", c.getString(0))
            assertNull("dream journal is gone, so the note falls back to the automatic mapping", c.getString(1))
            assertTrue(c.moveToNext())
            assertEquals("aurora_ring", c.getString(1))
        }
        db.close()
    }

    @Test
    fun formattingArrivesAsANullableColumnAndNothingIsLost() {
        val callback = object : SupportSQLiteOpenHelper.Callback(6) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS notes (" +
                        "id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, body TEXT NOT NULL, " +
                        "checklistJson TEXT NOT NULL, color INTEGER NOT NULL, " +
                        "style INTEGER NOT NULL DEFAULT 0, cardStyle TEXT DEFAULT NULL, " +
                        "styleMeta TEXT DEFAULT NULL, " +
                        "labels TEXT NOT NULL, pinned INTEGER NOT NULL, archived INTEGER NOT NULL, " +
                        "trashed INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "deletedAt INTEGER, syncState TEXT NOT NULL, remoteFileId TEXT, remoteVersion TEXT)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("style-migration-test-6.db")
            .callback(callback)
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
        db.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, style, cardStyle, styleMeta, labels, " +
                "pinned, archived, trashed, createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('p1', 'Plain', 'Exactly as written', '', 0, 0, 'ticket', NULL, 'Home', 1, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', 'f1', '1')"
        )

        NotelyDatabase.MIGRATION_6_7.migrate(db)

        db.query("SELECT id, body, cardStyle, richSpans, labels, pinned FROM notes").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("p1", c.getString(0))
            assertEquals("Exactly as written", c.getString(1))
            assertEquals("ticket", c.getString(2))
            assertNull("an existing note is plain, so it has no formatting", c.getString(3))
            assertEquals("Home", c.getString(4))
            assertEquals(1, c.getInt(5))
        }
        db.close()
    }
}
