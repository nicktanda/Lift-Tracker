package com.tke.lifttracker.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.JobStatus
import com.tke.lifttracker.data.entity.Lift
import com.tke.lifttracker.data.entity.LiftTask
import com.tke.lifttracker.data.entity.TaskEntity
import com.tke.lifttracker.data.entity.WeeklyEntry
import com.tke.lifttracker.export.ExportPaths
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Orchestrates backup and restore:
 *
 *   export(passphrase, uri?) → writes a .ltbak file under backups/ and/or to a
 *                              SAF target Uri the user picked with ACTION_CREATE_DOCUMENT.
 *   restore(uri, passphrase) → reads a .ltbak file, decrypts it, and REPLACES
 *                              all current data in a single DB transaction.
 *                              If anything fails the transaction rolls back so
 *                              the user's existing data is never half-wiped.
 *
 * Restore resets the AppDatabase singleton afterwards so flows re-emit fresh
 * data to the UI.
 */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {

    private val json = Json {
        prettyPrint = false
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    data class ExportResult(val file: File)

    /**
     * Build + encrypt the current database. Always writes to the app's backups
     * directory. If [userPickedUri] is non-null we ALSO copy the bytes to that
     * Uri so the user can park the file in Drive/USB/etc. right from the export
     * flow.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun exportBackup(passphrase: CharArray, userPickedUri: Uri?): ExportResult = withContext(Dispatchers.IO) {
        val payload = snapshotDatabase()
        val jsonBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)

        val out = ByteArrayOutputStream()
        BackupCodec.encrypt(jsonBytes, passphrase, out)
        val bytes = out.toByteArray()

        val file = File(
            ExportPaths.backupsDir(context),
            "LiftTracker-${ExportPaths.timestamp()}.ltbak"
        )
        FileOutputStream(file).use { it.write(bytes) }

        if (userPickedUri != null) {
            context.contentResolver.openOutputStream(userPickedUri, "w")?.use { it.write(bytes) }
        }
        ExportResult(file)
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun restoreFromUri(uri: Uri, passphrase: CharArray) = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Could not open backup file.")
        val jsonBytes = input.use { BackupCodec.decrypt(it, passphrase) }
        val payload = json.decodeFromString<BackupPayload>(String(jsonBytes, Charsets.UTF_8))

        // REPLACE semantics — one transaction so a failure can't leave the DB
        // half-wiped. Delete children first (weekly entries → lift tasks →
        // lifts → jobs → tasks) even though FKs cascade, because we want the
        // cost of each step to be explicit here.
        database.withTransaction {
            database.weeklyEntryDao().deleteAll()
            database.liftTaskDao().deleteAll()
            database.liftDao().deleteAll()
            database.jobDao().deleteAll()
            database.taskDao().deleteAll()
            payload.tasks.forEach { t ->
                database.taskDao().upsertAll(
                    listOf(TaskEntity(id = t.id, taskName = t.taskName, baselineHours = t.baselineHours, orderIndex = t.orderIndex, defaultIncluded = t.defaultIncluded))
                )
            }
            payload.jobs.forEach { j ->
                database.jobDao().insert(
                    Job(
                        id = j.id,
                        jobName = j.jobName,
                        startDateEpochDay = j.startDateEpochDay,
                        durationWeeks = j.durationWeeks,
                        status = runCatching { JobStatus.valueOf(j.status) }.getOrDefault(JobStatus.Active),
                        createdAtEpochMillis = j.createdAtEpochMillis,
                        updatedAtEpochMillis = j.updatedAtEpochMillis
                    )
                )
            }
            database.liftDao().insertAll(
                payload.lifts.map { Lift(id = it.id, jobId = it.jobId, liftName = it.liftName, orderIndex = it.orderIndex) }
            )
            database.liftTaskDao().insertAll(
                payload.liftTasks.map {
                    LiftTask(
                        id = it.id, liftId = it.liftId, taskId = it.taskId,
                        included = it.included, overrideHours = it.overrideHours,
                        completed = it.completed, completedAtWeek = it.completedAtWeek
                    )
                }
            )
            database.weeklyEntryDao().upsertAll(
                payload.weeklyEntries.map { WeeklyEntry(it.liftTaskId, it.weekNumber, it.hours) }
            )
        }
    }

    private suspend fun snapshotDatabase(): BackupPayload {
        val jobs = database.jobDao().getAll().map { j ->
            BackupPayload.JobRow(
                id = j.id, jobName = j.jobName,
                startDateEpochDay = j.startDateEpochDay, durationWeeks = j.durationWeeks,
                status = j.status.name,
                createdAtEpochMillis = j.createdAtEpochMillis,
                updatedAtEpochMillis = j.updatedAtEpochMillis
            )
        }
        val lifts = database.liftDao().getAll().map {
            BackupPayload.LiftRow(it.id, it.jobId, it.liftName, it.orderIndex)
        }
        val tasks = database.taskDao().getAll().map {
            BackupPayload.TaskRow(it.id, it.taskName, it.baselineHours, it.orderIndex, it.defaultIncluded)
        }
        val liftTasks = database.liftTaskDao().getAll().map {
            BackupPayload.LiftTaskRow(
                it.id, it.liftId, it.taskId, it.included,
                it.overrideHours, it.completed, it.completedAtWeek
            )
        }
        val weekly = database.weeklyEntryDao().getAll().map {
            BackupPayload.WeeklyRow(it.liftTaskId, it.weekNumber, it.hours)
        }
        val appVersion = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (_: Throwable) { "?" }

        return BackupPayload(
            appVersionName = appVersion,
            createdAtEpochMillis = System.currentTimeMillis(),
            jobs = jobs,
            lifts = lifts,
            tasks = tasks,
            liftTasks = liftTasks,
            weeklyEntries = weekly
        )
    }
}

