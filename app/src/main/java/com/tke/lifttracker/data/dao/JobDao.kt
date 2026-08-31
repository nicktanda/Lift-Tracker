package com.tke.lifttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.JobStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface JobDao {
    @Query("SELECT * FROM jobs ORDER BY status ASC, updatedAtEpochMillis DESC")
    fun observeAll(): Flow<List<Job>>

    @Query("SELECT * FROM jobs WHERE status = :status ORDER BY updatedAtEpochMillis DESC")
    fun observeByStatus(status: JobStatus): Flow<List<Job>>

    @Query("SELECT * FROM jobs WHERE id = :id")
    fun observeById(id: Long): Flow<Job?>

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun getById(id: Long): Job?

    @Query("SELECT * FROM jobs")
    suspend fun getAll(): List<Job>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(job: Job): Long

    @Update
    suspend fun update(job: Job)

    @Query("UPDATE jobs SET status = :status, updatedAtEpochMillis = :now WHERE id = :id")
    suspend fun setStatus(id: Long, status: JobStatus, now: Long = System.currentTimeMillis())

    @Delete
    suspend fun delete(job: Job)

    @Query("DELETE FROM jobs")
    suspend fun deleteAll()
}
