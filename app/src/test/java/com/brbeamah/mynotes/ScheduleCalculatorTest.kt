package com.brbeamah.mynotes

import com.brbeamah.mynotes.data.model.DueStatus
import com.brbeamah.mynotes.data.model.IntervalUnit
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ScheduleCalculatorTest {

    @Test
    fun calculateNextDueDate_monthsAndYears() {
        val performed = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 6, 15))
        val sixMonthsLater = ScheduleCalculator.calculateNextDueDate(performed, 6, IntervalUnit.MONTHS)
        assertEquals(
            LocalDate.of(2026, 12, 15),
            ScheduleCalculator.epochMillisToLocalDate(sixMonthsLater!!)
        )

        val oneYearLater = ScheduleCalculator.calculateNextDueDate(performed, 1, IntervalUnit.YEARS)
        assertEquals(
            LocalDate.of(2027, 6, 15),
            ScheduleCalculator.epochMillisToLocalDate(oneYearLater!!)
        )
    }

    @Test
    fun calculateNextDueDate_daysAndWeeks() {
        val performed = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 1, 1))
        val twoWeeksLater = ScheduleCalculator.calculateNextDueDate(performed, 2, IntervalUnit.WEEKS)
        assertEquals(
            LocalDate.of(2026, 1, 15),
            ScheduleCalculator.epochMillisToLocalDate(twoWeeksLater!!)
        )

        val tenDaysLater = ScheduleCalculator.calculateNextDueDate(performed, 10, IntervalUnit.DAYS)
        assertEquals(
            LocalDate.of(2026, 1, 11),
            ScheduleCalculator.epochMillisToLocalDate(tenDaysLater!!)
        )
    }

    @Test
    fun calculateNextDueDate_nullOrZeroReturnsNull() {
        val performed = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 1, 1))
        assertNull(ScheduleCalculator.calculateNextDueDate(performed, null, IntervalUnit.MONTHS))
        assertNull(ScheduleCalculator.calculateNextDueDate(performed, 0, IntervalUnit.DAYS))
        assertNull(ScheduleCalculator.calculateNextDueDate(performed, 3, null))
    }

    @Test
    fun dueStatus_classifiesOverdueDueSoonAndOnTrack() {
        val today = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 5, 10))
        val yesterday = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 5, 9))
        val inFiveDays = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 5, 15))
        val inThirtyDays = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 6, 9))

        assertEquals(DueStatus.OVERDUE, ScheduleCalculator.dueStatus(yesterday, today))
        assertEquals(DueStatus.DUE_SOON, ScheduleCalculator.dueStatus(inFiveDays, today))
        assertEquals(DueStatus.ON_TRACK, ScheduleCalculator.dueStatus(inThirtyDays, today))
        assertEquals(DueStatus.NO_DUE_DATE, ScheduleCalculator.dueStatus(null, today))
    }

    @Test
    fun formatRelativeDue_readableLabels() {
        val today = ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 5, 10))
        assertEquals("Due today", ScheduleCalculator.formatRelativeDue(today, today))
        assertEquals(
            "1 day overdue",
            ScheduleCalculator.formatRelativeDue(
                ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 5, 9)),
                today
            )
        )
        assertEquals(
            "Due tomorrow",
            ScheduleCalculator.formatRelativeDue(
                ScheduleCalculator.localDateToEpochMillis(LocalDate.of(2026, 5, 11)),
                today
            )
        )
    }
}
