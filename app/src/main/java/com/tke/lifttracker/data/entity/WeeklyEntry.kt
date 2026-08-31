package com.tke.lifttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Hours logged against a single (LiftTask, week). Unique per pair — the DAO uses
 * INSERT OR REPLACE so writing "5.0 at week 7" twice leaves a single authoritative row.
 *
 * Week numbers are 1-based and bounded to the job's duration by the UI, but the
 * schema intentionally permits 1..52 so unexpected overruns aren't blocked at the DB.
 */
@Entity(
    tableName = "weekly_entries",
    primaryKeys = ["liftTaskId", "weekNumber"],
    foreignKeys = [ForeignKey(
        entity = LiftTask::class,
        parentColumns = ["id"],
        childColumns = ["liftTaskId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("liftTaskId")]
)
data class WeeklyEntry(
    val liftTaskId: Long,
    val weekNumber: Int,
    val hours: Double
)
