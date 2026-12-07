package com.example.sugrnote.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [GlucoseEntry::class, HbA1cTest::class], version = 5, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun glucoseEntryDao(): GlucoseEntryDao
    abstract fun hbA1cTestDao(): HbA1cTestDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE glucose_entries ADD COLUMN exerciseIntensity TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE glucose_entries ADD COLUMN exerciseDuration INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add the new exerciseTiming column
                db.execSQL("ALTER TABLE glucose_entries ADD COLUMN exerciseTiming TEXT NOT NULL DEFAULT 'NONE'")
                // Migrate existing BEFORE_EXERCISE / AFTER_EXERCISE period rows
                db.execSQL("UPDATE glucose_entries SET exerciseTiming = 'BEFORE_EXERCISE', period = 'RANDOM' WHERE period = 'BEFORE_EXERCISE'")
                db.execSQL("UPDATE glucose_entries SET exerciseTiming = 'AFTER_EXERCISE', period = 'RANDOM' WHERE period = 'AFTER_EXERCISE'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE glucose_entries ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hba1c_tests` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `percentage` REAL NOT NULL,
                        `dateTakenEpochDay` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "glucose_tracker.db"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
