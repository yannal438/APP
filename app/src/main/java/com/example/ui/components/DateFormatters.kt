package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatters {
    private val frenchLocale = Locale.FRENCH
    private val shortDateFormat = SimpleDateFormat("EEE d MMM", frenchLocale)
    private val shortTimeFormat = SimpleDateFormat("HH:mm", frenchLocale)

    fun formatDueBadge(dueMillis: Long): Pair<String, Boolean> {
        val nowCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dueCal = Calendar.getInstance().apply {
            timeInMillis = dueMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = ((dueCal.timeInMillis - nowCal.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
        return when {
            diffDays < 0 -> "En retard (${shortDateFormat.format(Date(dueMillis))})" to true
            diffDays == 0 -> "Aujourd'hui" to false
            diffDays == 1 -> "Demain" to false
            else -> shortDateFormat.format(Date(dueMillis)) to false
        }
    }

    fun formatShortDate(millis: Long): String = shortDateFormat.format(Date(millis))

    fun formatShortTime(millis: Long): String = shortTimeFormat.format(Date(millis))

    fun formatGrade(score: Double, maxScore: Double): String {
        val sStr = if (score % 1.0 == 0.0) score.toInt().toString() else String.format(frenchLocale, "%.1f", score)
        val mStr = if (maxScore % 1.0 == 0.0) maxScore.toInt().toString() else String.format(frenchLocale, "%.1f", maxScore)
        return "$sStr / $mStr"
    }

    fun formatAverage(avg: Double?): String =
        if (avg == null) "—" else String.format(frenchLocale, "%.1f / 20", avg)

    fun formatCountdown(secondsLeft: Int): String {
        val m = secondsLeft / 60
        val s = secondsLeft % 60
        return "%02d:%02d".format(m, s)
    }

    fun dayOffsetMillis(daysFromToday: Int, hourOfDay: Int = 18): Long =
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromToday)
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    fun formatMinutesOfDay(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        val h = clamped / 60
        val m = clamped % 60
        return "%02dh%02d".format(h, m)
    }

    fun formatSlotDuration(durationMinutes: Int): String {
        val h = durationMinutes / 60
        val m = durationMinutes % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "${h}h"
            else -> "${h}h%02d".format(m)
        }
    }

    fun currentSchoolDayAndMinutes(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        val calDay = cal.get(Calendar.DAY_OF_WEEK)
        val schoolDay = when (calDay) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return schoolDay to minutes
    }
}
