package com.tke.lifttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Instance of a [TaskEntity] for a specific [Lift]. Holds the per-lift override,
 * inclusion flag, and completion state. One row per (lift, task) pair — this is
 * the canonical record the UI edits.
 */
@Entity(
    tableName = "lift_tasks",
    foreignKeys = [
        ForeignKey(entity = Lift::class, parentColumns = ["id"], childColumns = ["liftId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("liftId"), Index("taskId"), Index(value = ["liftId", "taskId"], unique = true)]
)
data class LiftTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val liftId: Long,
    val taskId: Long,
    val included: Boolean = true,
    /** If null, EstFinal falls back to the baseline hours from [TaskEntity]. */
    val overrideHours: Double? = null,
    val completed: Boolean = false,
    /** Week number at which the user marked the task complete (1-based). Null until completed. */
    val completedAtWeek: Int? = null
)
