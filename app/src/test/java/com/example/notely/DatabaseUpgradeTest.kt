package com.example.notely

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import java.io.File
import com.example.notely.data.local.NotelyDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The upgrade path that broke on his phone. A database written by the first release is opened by
 * this build through the shipped migrations and has to come up at the current version with every
 * note still readable. Room validates the schema it finds against the entities, so a migration that
 * does not produce the current schema fails here instead of on his phone. There is no destructive
 * fallback in the builder, so there is nothing that can quietly drop the table.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseUpgradeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "upgrade-test.db"

    /**
     * The schema this build exports, read from the exported schema files, so this test follows the
     * database version instead of having to be edited every time it moves.
     */
    private val currentVersion: Int = File("schemas/com.example.notely.data.local.NotelyDatabase")
        .listFiles()
        .orEmpty()
        .mapNotNull { it.name.removeSuffix(".json").toIntOrNull() }
        .maxOrNull() ?: 0

    /** Schema 1: the table as the first release wrote it, before style, cardStyle and styleMeta. */
    private fun schemaOneDatabase(): SupportSQLiteDatabase {
        context.deleteDatabase(name)
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                // Exactly what schema 1 created on a phone, indices included: a hand-written table
                // without them is not the database this test is meant to upgrade.
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`body` TEXT NOT NULL, `checklistJson` TEXT NOT NULL, `color` INTEGER NOT NULL, " +
                        "`labels` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `archived` INTEGER NOT NULL, " +
                        "`trashed` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`deletedAt` INTEGER, `syncState` TEXT NOT NULL, `remoteFileId` TEXT, " +
                        "`remoteVersion` TEXT, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_trashed` ON `notes` (`trashed`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_archived` ON `notes` (`archived`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_pinned` ON `notes` (`pinned`)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(callback)
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    @Test
    fun aNoteFromTheFirstReleaseSurvivesTheUpgradeWithItsText() {
        val old = schemaOneDatabase()
        old.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, labels, pinned, archived, trashed, " +
                "createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('n1', 'Roof repair', 'Call the roofer about the leak', '[]', 5, 'Home', 1, 0, 0, " +
                "1000, 2000, NULL, 'SYNCED', 'f1', '9')"
        )
        old.execSQL(
            "INSERT INTO notes (id, title, body, checklistJson, color, labels, pinned, archived, trashed, " +
                "createdAt, updatedAt, deletedAt, syncState, remoteFileId, remoteVersion) " +
                "VALUES ('n2', 'Trip', 'Pack the charger', '[]', 0, 'Travel', 0, 0, 0, " +
                "1000, 2000, NULL, 'DIRTY', NULL, NULL)"
        )
        old.close()

        // The real database, opened the way the app opens it: migrations only, no destructive fallback.
        val db = Room.databaseBuilder(context, NotelyDatabase::class.java, name)
            .addMigrations(*NotelyDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        val support = db.openHelper.writableDatabase
        assertTrue("the exported schemas have to be readable from the test", currentVersion >= 6)
        assertEquals("the upgrade must land on the current schema", currentVersion, support.version)
        support.query(
            "SELECT id, title, body, labels, pinned, color, syncState, remoteFileId FROM notes ORDER BY id"
        ).use { c ->
            assertEquals(2, c.count)
            assertEquals(true, c.moveToFirst())
            assertEquals("n1", c.getString(0))
            assertEquals("Roof repair", c.getString(1))
            assertEquals("Call the roofer about the leak", c.getString(2))
            assertEquals("Home", c.getString(3))
            assertEquals(1, c.getInt(4))
            assertEquals(5, c.getInt(5))
            assertEquals("SYNCED", c.getString(6))
            assertEquals("f1", c.getString(7))

            assertEquals(true, c.moveToNext())
            assertEquals("n2", c.getString(0))
            assertEquals("Pack the charger", c.getString(2))
        }
        db.close()
    }

    @Test
    fun theSameDatabaseOpensAgainWithoutAnotherMigration() {
        aNoteFromTheFirstReleaseSurvivesTheUpgradeWithItsText()

        val db = Room.databaseBuilder(context, NotelyDatabase::class.java, name)
            .addMigrations(*NotelyDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val support = db.openHelper.writableDatabase
        assertEquals(currentVersion, support.version)
        support.query("SELECT count(*) FROM notes").use { c ->
            assertEquals(true, c.moveToFirst())
            assertEquals("the second open must not lose the notes", 2, c.getInt(0))
        }
        db.close()
    }
}
