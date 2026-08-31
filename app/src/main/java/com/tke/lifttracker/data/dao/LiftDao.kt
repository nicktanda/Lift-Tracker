package com.tke.lifttracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tke.lifttracker.data.entity.Lift
import kotlinx.coroutines.flow.Flow

@Dao
interface LiftDao {
    @Query("SELECT * FROM lifts WHERE jobId = :jobId ORDER BY orderIndex ASC, id ASC")
    fun observeByJob(jobId: Long): Flow<List<Lift>>

    @Query("SELECT * FROM lifts WHERE jobId = :jobId ORDER BY orderIndex ASC, id ASC")
    suspend fun getByJob(jobId: Long): List<Lift>

    @Query("SELECT * FROM lifts WHERE id = :id")
    suspend fun getById(id: Long): Lift?

    @Query("SELECT COUNT(*) FROM lifts WHERE jobId = :jobId")
    fun observeCountForJob(jobId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(lift: Lift): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(lifts: List<Lift>): List<Long>

    @Update
    suspend fun update(lift: Lift)

    @Delete
    suspend fun delete(lift: Lift)

    @Query("SELECT * FROM lifts")
    suspend fun getAll(): List<Lift>

    @Query("SELECT * FROM lifts")
    fun observeAll(): Flow<List<Lift>>

    @Query("DELETE FROM lifts")
    suspend fun deleteAll()
}
