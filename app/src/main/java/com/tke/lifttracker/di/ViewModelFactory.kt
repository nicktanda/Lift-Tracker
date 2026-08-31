package com.tke.lifttracker.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.tke.lifttracker.ui.home.HomeViewModel
import com.tke.lifttracker.ui.lift.LiftViewModel
import com.tke.lifttracker.ui.newjob.NewJobViewModel
import com.tke.lifttracker.ui.settings.BackupViewModel

/**
 * Single Factory for all ViewModels. Keeps the DI story in one place so we don't
 * sprinkle companion-object factories across the UI layer.
 *
 * Extras (CreationExtras) carry per-screen args like `KEY_JOB_ID` so we can
 * instantiate scoped VMs from NavHost without a framework like Hilt.
 */
class ViewModelFactory : ViewModelProvider.Factory {

    companion object {
        val KEY_JOB_ID = object : CreationExtras.Key<Long> {}
        val KEY_LIFT_ID = object : CreationExtras.Key<Long> {}
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        return when (modelClass) {
            HomeViewModel::class.java -> HomeViewModel(
                jobRepository = ServiceLocator.jobRepository,
                database = ServiceLocator.database
            ) as T
            NewJobViewModel::class.java -> NewJobViewModel(
                jobRepository = ServiceLocator.jobRepository,
                database = ServiceLocator.database
            ) as T
            LiftViewModel::class.java -> {
                val jobId = extras[KEY_JOB_ID] ?: error("LiftViewModel requires KEY_JOB_ID")
                val liftId = extras[KEY_LIFT_ID] ?: error("LiftViewModel requires KEY_LIFT_ID")
                LiftViewModel(
                    jobId = jobId,
                    liftId = liftId,
                    jobRepository = ServiceLocator.jobRepository,
                    liftRepository = ServiceLocator.liftRepository,
                    liftTaskRepository = ServiceLocator.liftTaskRepository,
                    database = ServiceLocator.database,
                    pdfExporter = ServiceLocator.pdfExporter,
                    excelExporter = ServiceLocator.excelExporter
                ) as T
            }
            BackupViewModel::class.java -> BackupViewModel(
                backupManager = ServiceLocator.backupManager
            ) as T
            else -> error("Unknown ViewModel: $modelClass")
        }
    }
}
