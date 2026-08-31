package com.tke.lifttracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Baseline task catalog. These are seeded once on first launch from
 * [com.tke.lifttracker.data.database.DatabaseSeeder] and are NOT job-specific —
 * every new lift gets a LiftTask instance per baseline task.
 *
 * Named `TaskEntity` to avoid clashing with kotlinx coroutines' Task types
 * when imported alongside other libraries.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskName: String,
    val baselineHours: Double,
    val orderIndex: Int = 0,
    /** Whether this baseline task is included by default for a new lift. */
    val defaultIncluded: Boolean = true
)
