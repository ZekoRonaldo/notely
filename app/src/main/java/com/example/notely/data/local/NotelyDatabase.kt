package com.example.notely.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [NoteEntity::class], version = 2, exportSchema = true)
abstract class NotelyDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        const val NAME = "notely.db"

        /**
         * Schema 2 adds the per-note style. Existing notes keep their look, so the column
         * defaults to 0, which is [com.example.notely.domain.NoteStyle.CLASSIC].
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN style INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
