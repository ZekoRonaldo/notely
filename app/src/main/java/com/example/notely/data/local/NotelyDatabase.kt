package com.example.notely.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [NoteEntity::class], version = 3, exportSchema = true)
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
         * defaults to 0, which is [com.example.notely.domain.NoteStyle.CLASSIC].
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN style INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Every migration in order, for the builder and for the tests. */
        val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
    }
}
