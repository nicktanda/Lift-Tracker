package com.tke.lifttracker.data.repository

import androidx.room.withTransaction
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.JobStatus
import com.tke.lifttracker.data.entity.Lift
import com.tke.lifttracker.data.entity.LiftTask
import kotlinx.coroutines.flow.Flow

/**
 * Job-scoped writes. Creating a job is one atomic transaction so partial state
 * (e.g. a job with no lifts) can never appear on disk after a crash.
 */
class JobRepository(private val db: AppDatabase) {

    fun observeAll(): Flow<List<Job>> = db.jobDao().observeAll()
    fun observeById(id: Long): Flow<Job?> = db.jobDao().observeById(id)

    suspend fun getById(id: Long): Job? = db.jobDao().getById(id)

    suspend fun createJob(
        jobName: String,
        startDateEpochDay: Long,
        durationWeeks: Int,
        liftNames: List<String>,
        taskInclusion: Map<Long, Boolean>,
        taskOverrides: Map<Long, Double?>
    ): Long = db.withTransaction {
        val jobId = db.jobDao().insert(
            Job(
                jobName = jobName.trim(),
                startDateEpochDay = startDateEpochDay,
                durationWeeks = durationWeeks
            )
        )
        val lifts = liftNames.mapIndexed { idx, n ->
            Lift(jobId = jobId, liftName = n.ifBlank { "Lift ${idx + 1}" }, orderIndex = idx)
        }
        val liftIds = db.liftDao().insertAll(lifts)

        val baselineTasks = db.taskDao().getAll()
        val liftTaskRows = buildList {
            liftIds.forEach { liftId ->
                baselineTasks.forEach { t ->
                    add(
                        LiftTask(
                            liftId = liftId,
                            taskId = t.id,
                            included = taskInclusion[t.id] ?: t.defaultIncluded,
                            overrideHours = taskOverrides[t.id]
                        )
                    )
                }
            }
        }
        db.liftTaskDao().insertAll(liftTaskRows)
        jobId
    }

    suspend fun rename(id: Long, name: String) {
        val existing = db.jobDao().getById(id) ?: return
        db.jobDao().update(existing.copy(jobName = name.trim(), updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun setStatus(id: Long, status: JobStatus) {
        db.jobDao().setStatus(id, status)
    }

    suspend fun delete(id: Long) {
        val j = db.jobDao().getById(id) ?: return
        db.jobDao().delete(j) // cascades to lifts/lift_tasks/weekly_entries
    }
}
