package com.example.notely

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NoteEntity
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.domain.CardStyleId
import com.example.notely.domain.NoteStyle
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Opens a real schema-2 database with notes already in it, upgrades it with the shipped migration,
 * and checks that every note survives with every field it had, that the new card style column comes
 * back empty, and that a note carrying one of the old five styles still opens and edits.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CardStyleMigrationTest {

    private val databaseName = "notely-cardstyle-migration.db"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var context: Context

    private val createNotesV2 = """
        CREATE TABLE IF NOT EXISTS `notes` (
            `id` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL,
            `checklistJson` TEXT NOT NULL, `color` INTEGER NOT NULL, `style` INTEGER NOT NULL DEFAULT 0,
            `labels` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `archived` INTEGER NOT NULL,
            `trashed` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
            `deletedAt` INTEGER, `syncState` TEXT NOT NULL, `remoteFileId` TEXT, `remoteVersion` TEXT,
            PRIMARY KEY(`id`)
        )
    """.trimIndent()

    private val createIndicesV2 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)",
        "CREATE INDEX IF NOT EXISTS `index_notes_trashed` ON `notes` (`trashed`)",
        "CREATE INDEX IF NOT EXISTS `index_notes_archived` ON `notes` (`archived`)",
        "CREATE INDEX IF NOT EXISTS `index_notes_pinned` ON `notes` (`pinned`)"
    )

    private val insertPlain = """
        INSERT INTO `notes` (`id`, `title`, `body`, `checklistJson`, `color`, `style`, `labels`,
            `pinned`, `archived`, `trashed`, `createdAt`, `updatedAt`, `deletedAt`, `syncState`,
            `remoteFileId`, `remoteVersion`)
        VALUES ('plain', 'Shopping', 'Milk and bread', '', 2, 2, 'work,food', 1, 0, 0,
            1000, 2000, NULL, 'SYNCED', 'drive-1', 'v1')
    """.trimIndent()

    private val insertArchived = """
        INSERT INTO `notes` (`id`, `title`, `body`, `checklistJson`, `color`, `style`, `labels`,
            `pinned`, `archived`, `trashed`, `createdAt`, `updatedAt`, `deletedAt`, `syncState`,
            `remoteFileId`, `remoteVersion`)
        VALUES ('archived', 'Old archive', 'Put away last month', '', 5, 1, '', 0, 1, 0,
            1100, 2100, NULL, 'SYNCED', NULL, NULL)
    """.trimIndent()

    private val insertTrashed = """
        INSERT INTO `notes` (`id`, `title`, `body`, `checklistJson`, `color`, `style`, `labels`,
            `pinned`, `archived`, `trashed`, `createdAt`, `updatedAt`, `deletedAt`, `syncState`,
            `remoteFileId`, `remoteVersion`)
        VALUES ('trashed', 'Old trash', '', '[{"text":"one","checked":true}]', 0, 4, 'list', 0, 0, 1,
            1200, 2200, 2200, 'DIRTY', NULL, NULL)
    """.trimIndent()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        writeVersionTwoDatabase()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun everyNoteSurvivesAndKeepsEveryFieldItHad() = runBlocking {
        val database = openMigrated()
        try {
            val dao = database.noteDao()

            val plain = dao.getById("plain")
            assertNotNull("a note written under schema 2 must survive", plain)
            assertEquals("Shopping", plain!!.title)
            assertEquals("Milk and bread", plain.body)
            assertEquals(2, plain.color)
            assertEquals("work,food", plain.labels)
            assertEquals(true, plain.pinned)
            assertEquals("drive-1", plain.remoteFileId)
            assertEquals(NoteStyle.OUTLINE.ordinal, plain.style)
            assertNull("an existing note must not be given a card style behind his back", plain.cardStyle)

            val archived = dao.getById("archived")
            assertEquals(true, archived!!.archived)
            assertEquals(NoteStyle.PAPER.ordinal, archived.style)
            assertNull(archived.cardStyle)

            val trashed = dao.getById("trashed")
            assertEquals(true, trashed!!.trashed)
            assertEquals(2200L, trashed.deletedAt)
            assertEquals("[{\"text\":\"one\",\"checked\":true}]", trashed.checklistJson)
        } finally {
            database.close()
        }
    }

    @Test
    fun aNoteWithAnOldStyleStillOpensAndEdits() = runBlocking {
        val database = openMigrated()
        try {
            val dao = database.noteDao()
            val existing = dao.getById("plain")!!.toDomain(json)
            assertEquals(NoteStyle.OUTLINE, existing.style)
            assertNull(existing.cardStyle)

            val edited = existing.copy(
                title = "Shopping edited",
                body = "Milk, bread and coffee",
                cardStyle = CardStyleId.TERMINAL.id
            )
            dao.upsert(NoteEntity.fromDomain(edited, json))

            val reloaded = dao.getById("plain")!!.toDomain(json)
            assertEquals("Shopping edited", reloaded.title)
            assertEquals("Milk, bread and coffee", reloaded.body)
            assertEquals(NoteStyle.OUTLINE, reloaded.style)
            assertEquals(CardStyleId.TERMINAL.id, reloaded.cardStyle)
        } finally {
            database.close()
        }
    }

    @Test
    fun clearingTheCardStylePutsTheNoteBackOnAutomatic() = runBlocking {
        val database = openMigrated()
        try {
            val dao = database.noteDao()
            val existing = dao.getById("plain")!!.toDomain(json)
            dao.upsert(NoteEntity.fromDomain(existing.copy(cardStyle = CardStyleId.EDITORIAL.id), json))
            assertEquals(CardStyleId.EDITORIAL.id, dao.getById("plain")!!.cardStyle)
            val cleared = dao.getById("plain")!!.toDomain(json).copy(cardStyle = null)
            dao.upsert(NoteEntity.fromDomain(cleared, json))
            assertNull(dao.getById("plain")!!.cardStyle)
        } finally {
            database.close()
        }
    }

    private fun writeVersionTwoDatabase() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(createNotesV2)
                        createIndicesV2.forEach { db.execSQL(it) }
                        db.execSQL(insertPlain)
                        db.execSQL(insertArchived)
                        db.execSQL(insertTrashed)
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun openMigrated(): NotelyDatabase = Room.databaseBuilder(
        context,
        NotelyDatabase::class.java,
        databaseName
    )
        .addMigrations(*NotelyDatabase.ALL_MIGRATIONS)
        .allowMainThreadQueries()
        .build()
}
