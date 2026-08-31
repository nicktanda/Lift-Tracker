package com.tke.lifttracker.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * On-disk shape of a .ltbak backup. Version-tagged so future releases can
 * migrate older payloads on restore without refusing to open them.
 *
 * Keep this stable: adding optional fields is fine, changing a field's type is
 * not — bump `payloadVersion` and handle both shapes if you must.
 */
@Serializable
data class BackupPayload(
    @SerialName("schema") val payloadVersion: Int = 1,
    @SerialName("appVersion") val appVersionName: String,
    @SerialName("createdAt") val createdAtEpochMillis: Long,
    @SerialName("jobs") val jobs: List<JobRow>,
    @SerialName("lifts") val lifts: List<LiftRow>,
    @SerialName("tasks") val tasks: List<TaskRow>,
    @SerialName("liftTasks") val liftTasks: List<LiftTaskRow>,
    @SerialName("weeklyEntries") val weeklyEntries: List<WeeklyRow>
) {
    @Serializable
    data class JobRow(
        val id: Long,
        val jobName: String,
        val startDateEpochDay: Long,
        val durationWeeks: Int,
        val status: String,
        val createdAtEpochMillis: Long,
        val updatedAtEpochMillis: Long
    )

    @Serializable
    data class LiftRow(val id: Long, val jobId: Long, val liftName: String, val orderIndex: Int)

    @Serializable
    data class TaskRow(
        val id: Long,
        val taskName: String,
        val baselineHours: Double,
        val orderIndex: Int,
        val defaultIncluded: Boolean
    )

    @Serializable
    data class LiftTaskRow(
        val id: Long,
        val liftId: Long,
        val taskId: Long,
        val included: Boolean,
        val overrideHours: Double?,
        val completed: Boolean,
        val completedAtWeek: Int?
    )

    @Serializable
    data class WeeklyRow(val liftTaskId: Long, val weekNumber: Int, val hours: Double)
}
