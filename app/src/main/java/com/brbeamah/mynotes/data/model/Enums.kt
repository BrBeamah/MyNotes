package com.brbeamah.mynotes.data.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Serializable
enum class TaskType(val displayName: String) {
    REPETITIVE("Repetitive"),
    AS_NEEDED("As-Needed"),
    INSPECTION("Inspection")
}

@Serializable
enum class IntervalUnit(val displayName: String, val singularName: String) {
    DAYS("Days", "Day"),
    WEEKS("Weeks", "Week"),
    MONTHS("Months", "Month"),
    YEARS("Years", "Year");

    fun format(value: Int): String = if (value == 1) "Every 1 $singularName" else "Every $value $displayName"
}

@Serializable
enum class MediaOwnerType {
    TASK,
    NOTE,
    LOG
}

enum class DueStatus {
    OVERDUE,
    DUE_SOON,
    ON_TRACK,
    NO_DUE_DATE
}

object ScheduleCalculator {

    private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

    fun localDateToEpochMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun epochMillisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    fun todayEpochMillis(): Long = localDateToEpochMillis(LocalDate.now())

    fun calculateNextDueDate(
        performedDateMillis: Long,
        intervalValue: Int?,
        intervalUnit: IntervalUnit?
    ): Long? {
        if (intervalValue == null || intervalValue <= 0 || intervalUnit == null) return null
        val performed = epochMillisToLocalDate(performedDateMillis)
        val next = when (intervalUnit) {
            IntervalUnit.DAYS -> performed.plusDays(intervalValue.toLong())
            IntervalUnit.WEEKS -> performed.plusWeeks(intervalValue.toLong())
            IntervalUnit.MONTHS -> performed.plusMonths(intervalValue.toLong())
            IntervalUnit.YEARS -> performed.plusYears(intervalValue.toLong())
        }
        return localDateToEpochMillis(next)
    }

    fun daysUntilDue(nextDueDateMillis: Long?, todayMillis: Long = todayEpochMillis()): Long? {
        if (nextDueDateMillis == null) return null
        val due = epochMillisToLocalDate(nextDueDateMillis)
        val today = epochMillisToLocalDate(todayMillis)
        return ChronoUnit.DAYS.between(today, due)
    }

    fun dueStatus(
        nextDueDateMillis: Long?,
        todayMillis: Long = todayEpochMillis(),
        dueSoonThresholdDays: Long = 7L
    ): DueStatus {
        val days = daysUntilDue(nextDueDateMillis, todayMillis) ?: return DueStatus.NO_DUE_DATE
        return when {
            days < 0 -> DueStatus.OVERDUE
            days <= dueSoonThresholdDays -> DueStatus.DUE_SOON
            else -> DueStatus.ON_TRACK
        }
    }

    fun formatDate(epochMillis: Long): String =
        epochMillisToLocalDate(epochMillis).format(shortDateFormatter)

    fun formatRelativeDue(nextDueDateMillis: Long?, todayMillis: Long = todayEpochMillis()): String {
        val days = daysUntilDue(nextDueDateMillis, todayMillis) ?: return "No due date"
        return when {
            days < -1 -> "${-days} days overdue"
            days == -1L -> "1 day overdue"
            days == 0L -> "Due today"
            days == 1L -> "Due tomorrow"
            days <= 30 -> "Due in $days days"
            else -> "Due ${formatDate(nextDueDateMillis!!)}"
        }
    }
}
