package com.tke.lifttracker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A lift (car) belonging to a job. `orderIndex` preserves creation order for display. */
@Entity(
    tableName = "lifts",
    foreignKeys = [ForeignKey(
        entity = Job::class,
        parentColumns = ["id"],
        childColumns = ["jobId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("jobId")]
)
data class Lift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: Long,
    val liftName: String,
    val orderIndex: Int = 0
)
