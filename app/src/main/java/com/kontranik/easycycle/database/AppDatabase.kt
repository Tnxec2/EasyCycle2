package com.kontranik.easycycle.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Cycle::class, CalendarEvent::class], version = 2, exportSchema = false)
@TypeConverters(DateConverter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cycleDao(): CycleDao
    abstract fun calendarEventDao(): CalendarEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "easycycle.db"
                )
                .addMigrations(MIGRATION_1_2)
                .allowMainThreadQueries() // For now, to match original behavior
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `calendar_events` (
                `_id` INTEGER PRIMARY KEY AUTOINCREMENT,
                `event_date` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `notes` TEXT,
                `color` TEXT
            )
            """.trimIndent()
        )
    }
}
