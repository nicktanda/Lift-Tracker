package com.tke.lifttracker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tke.lifttracker.data.entity.WeeklyEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface WeeklyEntryDao {

    @Query("SELECT * FROM weekly_entries WHERE liftTaskId = :liftTaskId ORDER BY weekNumber ASC")
    fun observeForLiftTask(liftTaskId: Long): Flow<List<WeeklyEntry>>

    @Query("""
        SELECT w.* FROM weekly_entries w
        INNER JOIN lift_tasks lt ON lt.id = w.liftTaskId
        WHERE lt.liftId = :liftId
        ORDER BY w.liftTaskId, w.weekNumber
    """)
    fun observeForLift(liftId: Long): Flow<List<WeeklyEntry>>

    @Query("""
        SELECT w.* FROM weekly_entries w
        INNER JOIN lift_tasks lt ON lt.id = w.liftTaskId
        INNER JOIN lifts l ON l.id = lt.liftId
        WHERE l.jobId = :jobId
    """)
    fun observeForJob(jobId: Long): Flow<List<WeeklyEntry>>

    @Query("SELECT COALESCE(SUM(hours), 0) FROM weekly_entries WHERE liftTaskId = :liftTaskId")
    suspend fun sumForLiftTask(liftTaskId: Long): Double

    /**
     * INSERT OR REPLACE on the composite PK collapses repeated edits for the same week —
     * users can tap a cell, retype, and the UI never produces duplicate rows.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WeeklyEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<WeeklyEntry>)

    @Query("DELETE FROM weekly_entries WHERE liftTaskId = :liftTaskId AND weekNumber = :weekNumber")
    suspend fun delete(liftTaskId: Long, weekNumber: Int)

    @Query("SELECT * FROM weekly_entries")
    suspend fun getAll(): List<WeeklyEntry>

    @Query("SELECT * FROM weekly_entries")
    fun observeAll(): Flow<List<WeeklyEntry>>

    @Query("DELETE FROM weekly_entries")
    suspend fun deleteAll()
}
