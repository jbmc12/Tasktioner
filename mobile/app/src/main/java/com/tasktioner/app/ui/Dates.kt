package com.tasktioner.app.ui

import com.tasktioner.app.R
import com.tasktioner.app.data.remote.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// Patterns use Locale.ENGLISH so month names match the rest of the (English) interface
private val shortFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val longFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
private val fieldFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)

/** @return today's date for the task list header, e.g. "Monday, 30 November" */
fun todayLabel(today: LocalDate = LocalDate.now()): String = today.format(longFormat)

/** @return a yyyy-MM-dd date shown as dd/MM/yyyy in the form's date field */
fun formatForField(isoDate: String): String = LocalDate.parse(isoDate).format(fieldFormat)

/**
 * The Material date picker works in UTC milliseconds.
 * Converting through UTC (not the phone's time zone) keeps the picked day from moving by one.
 */
fun isoDateToUtcMillis(isoDate: String): Long =
    LocalDate.parse(isoDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** @return the day picked in the date picker as yyyy-MM-dd, the format the backend expects */
fun utcMillisToIsoDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

/**
 * "Overdue · 2 days late", "Tomorrow · 21 Oct", "No due date"... same wording as the web app.
 *
 * @param task the task; its `overdue` flag comes from the server
 * @param today the current date (a parameter so it can be fixed in tests)
 */
fun dueLabel(task: Task, today: LocalDate = LocalDate.now()): UiText {
    val due = task.dueDate?.let(LocalDate::parse) ?: return UiText.Res(R.string.due_none)
    val days = ChronoUnit.DAYS.between(today, due)
    return when {
        task.overdue && !task.done -> {
            val late = -days
            UiText.Res(if (late == 1L) R.string.due_overdue_one else R.string.due_overdue_many, listOf(late))
        }
        days == 0L -> UiText.Res(R.string.due_today, listOf(due.format(shortFormat)))
        days == 1L -> UiText.Res(R.string.due_tomorrow, listOf(due.format(shortFormat)))
        else -> UiText.Raw(due.format(shortFormat))
    }
}
