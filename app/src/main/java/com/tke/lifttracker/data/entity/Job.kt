package com.tke.lifttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A job (site) tracks one installation / modernization engagement.
 *
 * startDateEpochDay — stored as LocalDate#toEpochDay so week math is integer-only
 * and timezone-free. Duration is in full weeks (matches the spreadsheet model).
 */
@Entity(tableName = "jobs")
data class Job(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobName: String,
    val startDateEpochDay: Long,
    val durationWeeks: Int,
    val status: JobStatus = JobStatus.Active,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

enum class JobStatus { Active, Complete, Archived }
