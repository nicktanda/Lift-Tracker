package com.tke.lifttracker.data.database

import com.tke.lifttracker.data.dao.TaskDao
import com.tke.lifttracker.data.entity.TaskEntity

/**
 * Seeds the baseline task catalog on first launch.
 *
 * Hours are placeholder defaults drawn from the spreadsheet template; the user
 * can override any of them per lift without touching the catalog. Adjust this
 * list + bump DB version if the catalog needs to change for everyone.
 */
object DatabaseSeeder {

    private val BASELINE_TASKS: List<Pair<String, Double>> = listOf(
        "Pre-start / site induction" to 4.0,
        "Delivery & off-load" to 8.0,
        "Hoarding / site protection" to 6.0,
        "Strip-out of existing equipment" to 40.0,
        "Rail plumb & alignment" to 60.0,
        "Machine room / machine beam install" to 24.0,
        "Machine install" to 16.0,
        "Governor install" to 8.0,
        "Counterweight assembly" to 12.0,
        "Car sling assembly" to 16.0,
        "Car platform & cab" to 40.0,
        "Car doors / operator" to 20.0,
        "Landing entrances (per floor avg.)" to 32.0,
        "Door interlocks & locks" to 12.0,
        "Ropes — main + governor" to 10.0,
        "Traveling cable" to 8.0,
        "Shaft wiring" to 16.0,
        "Controller install & power-up" to 12.0,
        "Load weigh & balance" to 6.0,
        "Speed / acceleration tuning" to 10.0,
        "Safety gear & buffer test" to 8.0,
        "Final adjustment & ride quality" to 16.0,
        "Regulatory inspection" to 4.0,
        "Client handover / snagging" to 12.0,
        "Demobilisation" to 6.0
    )

    suspend fun seedIfEmpty(taskDao: TaskDao) {
        if (taskDao.count() > 0) return
        val rows = BASELINE_TASKS.mapIndexed { idx, (name, hours) ->
            TaskEntity(taskName = name, baselineHours = hours, orderIndex = idx)
        }
        taskDao.upsertAll(rows)
    }
}
