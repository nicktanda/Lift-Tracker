package com.tke.lifttracker.ui.navigation

/**
 * Navigation routes. String-based (the standard Navigation-Compose pattern) —
 * keep route construction in one place so typos are caught once.
 */
object Routes {
    const val HOME = "home"
    const val NEW_JOB = "new_job"
    const val BACKUP = "backup"

    const val LIFT = "lift/{jobId}/{liftId}"
    fun lift(jobId: Long, liftId: Long) = "lift/$jobId/$liftId"

    const val ARG_JOB_ID = "jobId"
    const val ARG_LIFT_ID = "liftId"
}
