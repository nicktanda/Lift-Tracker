package com.tke.lifttracker.domain.model

import com.tke.lifttracker.data.dao.LiftTaskDao
import com.tke.lifttracker.data.entity.Job
import com.tke.lifttracker.data.entity.Lift
import com.tke.lifttracker.data.entity.WeeklyEntry
import com.tke.lifttracker.domain.logic.LiftCalculations

/** Screen-ready snapshot of a job used by the Home card. */
data class JobCardModel(
    val job: Job,
    val liftCount: Int,
    val weeksElapsed: Int,
    val durationWeeks: Int,
    val remainingTotalHours: Double,
    val hasOverrun: Boolean
)

/** A lift task row ready for the Tasks tab. */
data class LiftTaskRow(
    val row: LiftTaskDao.LiftTaskWithBaseline,
    val actualHours: Double,
    val estFinal: Double,
    val remainingHours: Double
) {
    val isOverrun: Boolean get() = remainingHours < 0.0
}

/** Full Lift tab data — Tasks + Summary consume the same object. */
data class LiftScreenModel(
    val job: Job,
    val lift: Lift,
    val rows: List<LiftTaskRow>,
    val entriesByLiftTaskId: Map<Long, List<WeeklyEntry>>,
    val totals: LiftCalculations.LiftTotals,
    val currentWeek: Int,
    val percentElapsed: Double
)
