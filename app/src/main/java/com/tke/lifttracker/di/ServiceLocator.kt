package com.tke.lifttracker.di

import android.content.Context
import com.tke.lifttracker.backup.BackupManager
import com.tke.lifttracker.data.database.AppDatabase
import com.tke.lifttracker.data.repository.JobRepository
import com.tke.lifttracker.data.repository.LiftRepository
import com.tke.lifttracker.data.repository.LiftTaskRepository
import com.tke.lifttracker.export.ExcelExporter
import com.tke.lifttracker.export.PdfExporter

/**
 * Hand-rolled dependency injection. We don't need Hilt/Koin for a single-user
 * offline app; this keeps the build graph small and the startup path explicit.
 *
 * All graph members are lazy + idempotent — the first access wires them up,
 * subsequent accesses return the same instance.
 */
object ServiceLocator {

    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            synchronized(this) {
                if (appContext == null) appContext = context.applicationContext
            }
        }
    }

    private val ctx: Context
        get() = appContext ?: error("ServiceLocator.init() must be called from Application.onCreate")

    val database: AppDatabase by lazy { AppDatabase.get(ctx) }

    val jobRepository: JobRepository by lazy { JobRepository(database) }
    val liftRepository: LiftRepository by lazy { LiftRepository(database) }
    val liftTaskRepository: LiftTaskRepository by lazy { LiftTaskRepository(database) }

    val pdfExporter: PdfExporter by lazy { PdfExporter(ctx) }
    val excelExporter: ExcelExporter by lazy { ExcelExporter(ctx) }
    val backupManager: BackupManager by lazy { BackupManager(ctx, database) }
}
