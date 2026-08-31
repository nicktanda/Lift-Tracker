package com.tke.lifttracker.domain.logic

import com.tke.lifttracker.data.dao.LiftTaskDao
import com.tke.lifttracker.data.entity.WeeklyEntry
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max

/**
 * "Option B" calculation rules — LOCKED.
 *
 * These helpers are pure functions; all inputs are passed explicitly so the same
 * logic can run in the UI (for live tiles), in the PDF/XLSX exporters, and under
 * unit test without any Android dependencies.
 *
 *   EstFinal        = overrideHours ?: baselineHours
 *   ActualHours     = sum of WeeklyEntry.hours
 *   RemainingHours  = EstFinal - ActualHours          (CAN be negative)
 *   Savings         = completed ? max(EstFinal - ActualHours, 0) : 0
 *   Overrun         = completed ? max(ActualHours - EstFinal, 0) : 0
 *
 *   currentWeek     = ceiling((today - jobStartDate) / 7)   (1-based, min 1)
 *   completionWeek  = if completed manually → currentWeek
 *                     else first week where cumulative hours ≥ EstFinal, or null
 *
 * The spec is explicit that there is no target-week system, no ahead/behind
 * classification, and no auto-completion. Do not add any.
 */
object LiftCalculations {

    /** Estimated final hours for a task instance. */
    fun estFinal(overrideHours: Double?, baselineHours: Double): Double =
        overrideHours ?: baselineHours

    /** Actual hours logged against a task instance. */
    fun actualHours(entries: List<WeeklyEntry>): Double =
        entries.sumOf { it.hours }

    /** Remaining hours — may be negative for overruns; UI is responsible for highlighting. */
    fun remainingHours(estFinal: Double, actual: Double): Double = estFinal - actual

    /** Savings is only meaningful when the task is completed. */
    fun savings(completed: Boolean, estFinal: Double, actual: Double): Double =
        if (completed) max(estFinal - actual, 0.0) else 0.0

    /** Overrun is only meaningful when the task is completed. */
    fun overrun(completed: Boolean, estFinal: Double, actual: Double): Double =
        if (completed) max(actual - estFinal, 0.0) else 0.0

    /**
     * 1-based current project week.
     *
     * `ceiling((today - startDate) / 7)` with a floor of 1 — before the start
     * date we still report week 1 so the UI never shows week 0 or negative.
     */
    fun currentWeek(startDate: LocalDate, today: LocalDate): Int {
        val days = today.toEpochDay() - startDate.toEpochDay()
        if (days <= 0L) return 1
        val weeks = ceil(days.toDouble() / 7.0).toInt()
        return max(weeks, 1)
    }

    /** Clamp currentWeek to the job's declared duration for "weeks elapsed / total" display. */
    fun weeksElapsed(startDate: LocalDate, today: LocalDate, durationWeeks: Int): Int =
        currentWeek(startDate, today).coerceAtMost(durationWeeks)

    /** Percentage of declared duration that has elapsed, 0..100. */
    fun percentElapsed(startDate: LocalDate, today: LocalDate, durationWeeks: Int): Double {
        if (durationWeeks <= 0) return 0.0
        return (weeksElapsed(startDate, today, durationWeeks).toDouble() / durationWeeks) * 100.0
    }

    /**
     * Completion week resolution:
     *  • Manual completion → returns `manualCompletedWeek` (which the UI captures as
     *    the currentWeek at time of tick), regardless of cumulative hours.
     *  • Otherwise → the first week (ordered asc) where cumulative hours ≥ EstFinal.
     *    Returns null if neither condition is met.
     *
     * Rolls up weekly entries by week before summing, so duplicates (impossible
     * under the current DB schema, but cheap to be safe) don't double-count.
     */
    fun completionWeek(
        entries: List<WeeklyEntry>,
        estFinal: Double,
        completed: Boolean,
        manualCompletedWeek: Int?
    ): Int? {
        if (completed && manualCompletedWeek != null) return manualCompletedWeek

        val byWeek = entries.groupBy { it.weekNumber }
            .mapValues { (_, es) -> es.sumOf { it.hours } }
            .toSortedMap()
        var running = 0.0
        for ((week, hours) in byWeek) {
            running += hours
            if (running + EPSILON >= estFinal) return week
        }
        return null
    }

    // -- Aggregate helpers used by Summary/Exports --

    data class LiftTotals(
        val includedBaseline: Double,
        val includedEstFinal: Double,
        val actual: Double,
        val remaining: Double
    )

    /**
     * Roll up across all tasks of a lift. `entriesByLiftTaskId` is typically built
     * from WeeklyEntryDao.observeForLift() and then grouped by liftTaskId.
     */
    fun liftTotals(
        tasks: List<LiftTaskDao.LiftTaskWithBaseline>,
        entriesByLiftTaskId: Map<Long, List<WeeklyEntry>>
    ): LiftTotals {
        var baseline = 0.0
        var estFinal = 0.0
        var actual = 0.0
        for (t in tasks) {
            if (!t.included) continue
            baseline += t.baselineHours
            val est = estFinal(t.overrideHours, t.baselineHours)
            estFinal += est
            actual += actualHours(entriesByLiftTaskId[t.id].orEmpty())
        }
        return LiftTotals(
            includedBaseline = baseline,
            includedEstFinal = estFinal,
            actual = actual,
            remaining = estFinal - actual
        )
    }

    // Small epsilon so we don't miss completion by 0.0000001 hours due to float math.
    private const val EPSILON = 1e-6
}
