package com.tke.lifttracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tke.lifttracker.data.dao.JobDao
import com.tke.lifttracker.data.dao.LiftDao
import com.tke.lifttracker.data.dao.LiftTaskDao
import com.tke.lifttracker.data.dao.TaskDao
import com.tke.lifttracker.data.dao.WeeklyEntryDao
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.Lift
import com.tke.lifttracker.data.entity.LiftTask
import com.tke.lifttracker.data.entity.TaskEntity
import com.tke.lifttracker.data.entity.WeeklyEntry

/**
 * Room database — single source of truth for all app state.
 *
 * Schema notes:
 *  • Foreign keys are ON; deletes cascade Job → Lifts → LiftTasks → WeeklyEntries.
 *  • WAL is enabled so reads don't block writes during long UI flows.
 *  • Schemas are exported under app/schemas for every version — when you add a
 *    column, write a Migration and bump [CURRENT_VERSION] so existing users'
 *    sideloaded data survives the APK upgrade.
 */
@Database(
    entities = [
        Job::class,
        Lift::class,
        TaskEntity::class,
        LiftTask::class,
        WeeklyEntry::class
    ],
    version = AppDatabase.CURRENT_VERSION,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun jobDao(): JobDao
    abstract fun liftDao(): LiftDao
    abstract fun taskDao(): TaskDao
    abstract fun liftTaskDao(): LiftTaskDao
    abstract fun weeklyEntryDao(): WeeklyEntryDao

    companion object {
        const val CURRENT_VERSION = 1
        const val DB_NAME = "lifttracker.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }

        private fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seeding happens on first open via DatabaseSeeder —
                        // called from the Application class once Room is ready.
                    }
                })
                // Every migration must be added here as the schema evolves.
                // .addMigrations(MIGRATION_1_2)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()

        /** For tests and restore: drop the cached instance so the next call reopens the DB. */
        fun closeForReset() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
