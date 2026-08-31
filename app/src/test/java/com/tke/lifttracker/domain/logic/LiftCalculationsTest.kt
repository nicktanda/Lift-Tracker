package com.tke.lifttracker.domain.logic

import com.tke.lifttracker.data.entity.WeeklyEntry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Locked-in Option-B rules. These tests fail loudly if anyone refactors the
 * calculator in a way that changes observable behaviour.
 */
class LiftCalculationsTest {

    @Test fun estFinal_usesOverrideWhenSet() {
        assertEquals(42.0, LiftCalculations.estFinal(42.0, 10.0), 1e-9)
    }

    @Test fun estFinal_fallsBackToBaseline() {
        assertEquals(10.0, LiftCalculations.estFinal(null, 10.0), 1e-9)
    }

    @Test fun actual_sumsEntries() {
        val entries = listOf(WeeklyEntry(1, 1, 3.0), WeeklyEntry(1, 2, 2.5))
        assertEquals(5.5, LiftCalculations.actualHours(entries), 1e-9)
    }

    @Test fun remaining_canBeNegative() {
        assertEquals(-3.0, LiftCalculations.remainingHours(10.0, 13.0), 1e-9)
    }

    @Test fun savings_onlyWhenCompleted() {
        assertEquals(0.0, LiftCalculations.savings(false, 10.0, 7.0), 1e-9)
        assertEquals(3.0, LiftCalculations.savings(true, 10.0, 7.0), 1e-9)
        assertEquals(0.0, LiftCalculations.savings(true, 10.0, 11.0), 1e-9)
    }

    @Test fun overrun_onlyWhenCompleted() {
        assertEquals(0.0, LiftCalculations.overrun(false, 10.0, 15.0), 1e-9)
        assertEquals(5.0, LiftCalculations.overrun(true, 10.0, 15.0), 1e-9)
        assertEquals(0.0, LiftCalculations.overrun(true, 10.0, 8.0), 1e-9)
    }

    @Test fun currentWeek_beforeStart_isOne() {
        val start = LocalDate.of(2026, 5, 1)
        val today = LocalDate.of(2026, 4, 20)
        assertEquals(1, LiftCalculations.currentWeek(start, today))
    }

    @Test fun currentWeek_ceilingsPartialWeeks() {
        val start = LocalDate.of(2026, 1, 1)
        // 8 days in → second week (ceiling of 8/7).
        assertEquals(2, LiftCalculations.currentWeek(start, start.plusDays(8)))
        // 14 days → end of week 2.
        assertEquals(2, LiftCalculations.currentWeek(start, start.plusDays(14)))
        // 15 days → week 3.
        assertEquals(3, LiftCalculations.currentWeek(start, start.plusDays(15)))
    }

    @Test fun completionWeek_manualReturnsManualWeek() {
        val week = LiftCalculations.completionWeek(
            entries = listOf(WeeklyEntry(1, 1, 3.0)),
            estFinal = 100.0,
            completed = true,
            manualCompletedWeek = 6
        )
        assertEquals(6, week)
    }

    @Test fun completionWeek_autoReturnsFirstWeekCumulativeMeetsEst() {
        val entries = listOf(
            WeeklyEntry(1, 1, 3.0),
            WeeklyEntry(1, 2, 4.0),
            WeeklyEntry(1, 3, 3.0),
            WeeklyEntry(1, 4, 2.0)
        )
        // Cumulative: 3, 7, 10, 12 — first week to hit ≥ 10 is week 3.
        assertEquals(3, LiftCalculations.completionWeek(entries, estFinal = 10.0, completed = false, manualCompletedWeek = null))
    }

    @Test fun completionWeek_null_ifNeverReached() {
        val entries = listOf(WeeklyEntry(1, 1, 1.0))
        assertNull(LiftCalculations.completionWeek(entries, 100.0, false, null))
    }
}
