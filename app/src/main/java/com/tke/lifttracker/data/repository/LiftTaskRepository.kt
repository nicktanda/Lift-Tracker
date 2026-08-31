package com.tke.lifttracker.data.repository

import com.tke.lifttracker.data.dao.LiftTaskDao
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.WeeklyEntry
import kotlinx.coroutines.flow.Flow

class LiftTaskRepository(private val db: AppDatabase) {

    fun observeWithBaseline(liftId: Long): Flow<List<LiftTaskDao.LiftTaskWithBaseline>> =
        db.liftTaskDao().observeWithBaseline(liftId)

    fun observeEntriesForLift(liftId: Long): Flow<List<WeeklyEntry>> =
        db.weeklyEntryDao().observeForLift(liftId)

    suspend fun setIncluded(liftTaskId: Long, included: Boolean) =
        db.liftTaskDao().setIncluded(liftTaskId, included)

    suspend fun setOverride(liftTaskId: Long, hours: Double?) =
        db.liftTaskDao().setOverride(liftTaskId, hours)

    /** Toggling completion captures the week at which the user marked it complete. */
    suspend fun setCompleted(liftTaskId: Long, completed: Boolean, atWeek: Int?) {
        db.liftTaskDao().setCompleted(liftTaskId, completed, if (completed) atWeek else null)
    }

    suspend fun upsertWeeklyEntry(liftTaskId: Long, week: Int, hours: Double) {
        if (hours <= 0.0) {
            db.weeklyEntryDao().delete(liftTaskId, week)
        } else {
            db.weeklyEntryDao().upsert(WeeklyEntry(liftTaskId, week, hours))
        }
    }
}
