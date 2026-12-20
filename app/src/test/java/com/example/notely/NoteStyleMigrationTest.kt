package com.example.notely

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NoteEntity
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.domain.NoteStyle
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Opens a real schema-1 database, upgrades it with the shipped migration, and checks that the notes
 * that were already on the phone survive and come back as Classic cards. The version-1 SQL below is
 * the DDL Room exported for schema 1, so if the entity ever drifts from the migration this fails.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteStyleMigrationTest {

    private val databaseName = "notely-migration-test.db"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var context: Context

    private val createNotesV1 = """
        CREATE TABLE IF NOT EXISTS `notes` (
            `id` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL,
            `checklistJson` TEXT NOT NULL, `color` INTEGER NOT NULL, `labels` TEXT NOT NULL,
            `pinned` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `trashed` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER,
            `syncState` TEXT NOT NULL, `remoteFileId` TEXT, `remoteVersion` TEXT,
            PRIMARY KEY(`id`)
        )
    """.trimIndent()

    /** The four indices schema 1 declared; Room compares them after the upgrade. */
    private val createIndicesV1 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)",
        "CREATE INDEX IF NOT EXISTS `index_notes_trashed` ON `notes` (`trashed`)",
        "CREATE INDEX IF NOT EXISTS `index_notes_archived` ON `notes` (`archived`)",
        "CREATE INDEX IF NOT EXISTS `index_notes_pinned` ON `notes` (`pinned`)"
    )

    private val insertV1Row = """
        INSERT INTO `notes` (`id`, `title`, `body`, `checklistJson`, `color`, `labels`, `pinned`,
            `archived`, `trashed`, `createdAt`, `updatedAt`, `deletedAt`, `syncState`,
            `remoteFileId`, `remoteVersion`)
        VALUES ('existing', 'Existing note', 'Written before styles existed', '', 3, 'work', 1, 0, 0,
            1000, 2000, NULL, 'SYNCED', 'drive-file', 'v1')
    """.trimIndent()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        writeVersionOneDatabase()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migrationKeepsExistingNotesAndDefaultsThemToClassic() = runBlocking {
        val database = openMigrated()
        try {
            val loaded = database.noteDao().getById("existing")
            assertNotNull("the note written under schema 1 must survive the upgrade", loaded)
            assertEquals("Existing note", loaded!!.title)
            assertEquals("Written before styles existed", loaded.body)
            assertEquals(3, loaded.color)
            assertEquals("work", loaded.labels)
            assertEquals(NoteStyle.CLASSIC.ordinal, loaded.style)
            assertEquals(NoteStyle.CLASSIC, loaded.toDomain(json).style)
        } finally {
            database.close()
        }
    }

    @Test
    fun everyStyleSurvivesARoundTripAfterTheUpgrade() = runBlocking {
        val database = openMigrated()
        try {
            val dao = database.noteDao()
            val existing = dao.getById("existing")!!.toDomain(json)
            NoteStyle.entries.forEach { style ->
                val updated = existing.copy(style = style)
                dao.upsert(NoteEntity.fromDomain(updated, json))
                assertEquals(style, dao.getById("existing")!!.toDomain(json).style)
            }
        } finally {
            database.close()
        }
    }

    private fun writeVersionOneDatabase() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(createNotesV1)
                        createIndicesV1.forEach { db.execSQL(it) }
                        db.execSQL(insertV1Row)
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
