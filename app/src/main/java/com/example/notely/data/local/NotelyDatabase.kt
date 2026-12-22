package com.example.notely.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [NoteEntity::class], version = 7, exportSchema = true)
abstract class NotelyDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        const val NAME = "notely.db"

        /**
         * Schema 3 adds the card style as a nullable column. Every existing row keeps everything it
         * had and gets null, which means "the app decides", so a note written before this build
         * looks the way the app chooses and loses nothing.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN cardStyle TEXT DEFAULT NULL")
            }
        }

        /**
         * Schema 2 adds the per-note style. Existing notes keep their look, so the column
         * defaults to 0, which was the old Classic style and is now read as "no style of its own".
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN style INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Schema 4 adds `styleMeta` for the extra fields a few of the thirteen styles print, and
         * clears any card style id that is not one of the thirteen. A note written by the previous
         * build therefore keeps its title, body, checklist, labels and dates, loses only the id of
         * a style that no longer exists, and resolves through the automatic mapping instead.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN styleMeta TEXT DEFAULT NULL")
                db.execSQL(
                    "UPDATE notes SET cardStyle = NULL WHERE cardStyle IS NOT NULL AND cardStyle NOT IN (" +
                        "?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    arrayOf<Any>(
                        "frosted_glass", "glass_dawn", "glass_voice", "editorial_magazine",
                        "book_review", "aurora_dark", "aurora_ring", "dream_journal", "habit_streak",
                        "terminal", "logcat", "ticket", "boarding_pass"
                    )
                )
            }
        }

        /**
         * Boarding pass is gone, so any note still carrying it loses its style and resolves through
         * the automatic mapping instead. Nothing else is touched.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE notes SET cardStyle = NULL WHERE cardStyle = 'boarding_pass'")
            }
        }

        /**
         * Dream journal is gone too, so a note still carrying it loses its style and resolves
         * through the automatic mapping. Nothing else is touched.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE notes SET cardStyle = NULL WHERE cardStyle = 'dream_journal'")
            }
        }

        /**
         * Formatting arrives as one additive nullable column. Every existing note keeps its text and
         * reads back as plain, which is exactly what it was.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN richSpans TEXT DEFAULT NULL")
            }
        }

        /** Every migration in order, for the builder and for the tests. */
        val ALL_MIGRATIONS = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7
        )
    }
}
