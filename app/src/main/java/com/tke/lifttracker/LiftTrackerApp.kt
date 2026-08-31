package com.tke.lifttracker

import android.app.Application
import com.tke.lifttracker.data.database.DatabaseSeeder
import com.tke.lifttracker.di.ServiceLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LiftTrackerApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)

        // Seed the baseline task catalog once per install. Runs off the main
        // thread; the UI observes a Flow and will pick up rows as they appear.
        appScope.launch {
            DatabaseSeeder.seedIfEmpty(ServiceLocator.database.taskDao())
        }
    }
}
