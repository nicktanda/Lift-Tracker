package com.tke.lifttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tke.lifttracker.data.entity.LiftTask
import kotlinx.coroutines.flow.Flow

/**
 * DAO for per-lift task instances. The row-with-baseline Flow drives the Tasks tab,
 * joining in the baseline name/hours so the UI renders without N+1 lookups.
 */
@Dao
interface LiftTaskDao {

    data class LiftTaskWithBaseline(
        val id: Long,
        val liftId: Long,
        val taskId: Long,
        val included: Boolean,
        val overrideHours: Double?,
        val completed: Boolean,
        val completedAtWeek: Int?,
        val taskName: String,
        val baselineHours: Double,
        val orderIndex: Int
    )

    @Query("""
        SELECT lt.id, lt.liftId, lt.taskId, lt.included, lt.overrideHours,
               lt.completed, lt.completedAtWeek,
               t.taskName AS taskName, t.baselineHours AS baselineHours, t.orderIndex AS orderIndex
        FROM lift_tasks lt
        INNER JOIN tasks t ON t.id = lt.taskId
        WHERE lt.liftId = :liftId
        ORDER BY t.orderIndex ASC, t.id ASC
    """)
    fun observeWithBaseline(liftId: Long): Flow<List<LiftTaskWithBaseline>>

    @Query("""
        SELECT lt.id, lt.liftId, lt.taskId, lt.included, lt.overrideHours,
               lt.completed, lt.completedAtWeek,
               t.taskName AS taskName, t.baselineHours AS baselineHours, t.orderIndex AS orderIndex
        FROM lift_tasks lt
        INNER JOIN tasks t ON t.id = lt.taskId
        WHERE lt.liftId = :liftId
        ORDER BY t.orderIndex ASC, t.id ASC
    """)
    suspend fun getWithBaseline(liftId: Long): List<LiftTaskWithBaseline>

    @Query("SELECT * FROM lift_tasks WHERE id = :id")
    suspend fun getById(id: Long): LiftTask?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<LiftTask>): List<Long>

    @Update
    suspend fun update(liftTask: LiftTask)

    @Query("UPDATE lift_tasks SET included = :included WHERE id = :id")
    suspend fun setIncluded(id: Long, included: Boolean)

    @Query("UPDATE lift_tasks SET overrideHours = :hours WHERE id = :id")
    suspend fun setOverride(id: Long, hours: Double?)

    @Query("UPDATE lift_tasks SET completed = :completed, completedAtWeek = :week WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, week: Int?)

    @Delete
    suspend fun delete(liftTask: LiftTask)

    @Query("SELECT * FROM lift_tasks")
    suspend fun getAll(): List<LiftTask>

    @Query("SELECT * FROM lift_tasks")
    fun observeAll(): Flow<List<LiftTask>>

    @Query("DELETE FROM lift_tasks")
    suspend fun deleteAll()
}
