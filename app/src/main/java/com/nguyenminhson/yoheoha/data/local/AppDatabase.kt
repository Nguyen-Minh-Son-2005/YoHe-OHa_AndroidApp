package com.nguyenminhson.yoheoha.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nguyenminhson.yoheoha.data.local.dao.DailyProgressDao
import com.nguyenminhson.yoheoha.data.local.dao.QuantitativeDao
import com.nguyenminhson.yoheoha.data.local.dao.TaskDao
import com.nguyenminhson.yoheoha.data.local.entity.DailyProgressEntity
import com.nguyenminhson.yoheoha.data.local.entity.QuantitativeEntity
import com.nguyenminhson.yoheoha.data.local.entity.TaskEntity

@Database(
    entities = [
        TaskEntity::class,
        QuantitativeEntity::class,
        DailyProgressEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun quantitativeDao(): QuantitativeDao
    abstract fun dailyProgressDao(): DailyProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS quantitative_tasks_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        taskType TEXT NOT NULL,
                        taskName TEXT,
                        currentValue INTEGER NOT NULL,
                        targetValue INTEGER NOT NULL,
                        unit TEXT NOT NULL,
                        stepIncrement INTEGER NOT NULL,
                        maxPoints INTEGER NOT NULL,
                        pointsEarned INTEGER NOT NULL,
                        percentage INTEGER NOT NULL,
                        taskDate TEXT NOT NULL,
                        isPendingSync INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO quantitative_tasks_new
                    (id, taskType, taskName, currentValue, targetValue, unit, stepIncrement, maxPoints, pointsEarned, percentage, taskDate, isPendingSync)
                    SELECT id, taskType, taskName, currentValue, targetValue, unit, stepIncrement, maxPoints, pointsEarned, percentage, taskDate, isPendingSync
                    FROM quantitative_tasks
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE quantitative_tasks")
                db.execSQL("ALTER TABLE quantitative_tasks_new RENAME TO quantitative_tasks")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "yohe_oha_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
