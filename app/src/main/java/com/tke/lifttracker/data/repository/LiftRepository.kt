package com.tke.lifttracker.data.repository

import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.Lift
import kotlinx.coroutines.flow.Flow

class LiftRepository(private val db: AppDatabase) {

    fun observeByJob(jobId: Long): Flow<List<Lift>> = db.liftDao().observeByJob(jobId)

    suspend fun getById(id: Long): Lift? = db.liftDao().getById(id)

    suspend fun rename(liftId: Long, name: String) {
        val l = db.liftDao().getById(liftId) ?: return
        db.liftDao().update(l.copy(liftName = name.trim()))
    }

    suspend fun delete(lift: Lift) = db.liftDao().delete(lift)
}
