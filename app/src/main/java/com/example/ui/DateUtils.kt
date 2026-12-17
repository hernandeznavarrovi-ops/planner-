package com.example.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val esLocale = Locale("es", "ES")

    fun todayKey(): String = formatDateKey(Calendar.getInstance().time)

    fun currentMonthKey(): String = todayKey().substring(0, 7)

    fun currentYearKey(): String = todayKey().substring(0, 4)

    fun formatDateKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun parseDateKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) { }
        return cal
    }

    fun shiftDate(dateKey: String, days: Int): String {
        val cal = parseDateKey(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return formatDateKey(cal.time)
    }

    fun shiftMonth(monthKey: String, deltaMonths: Int): String {
        val cal = parseDateKey("$monthKey-01")
        cal.add(Calendar.MONTH, deltaMonths)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    fun formatDisplayDate(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        val raw = SimpleDateFormat("EEEE, d 'de' MMMM yyyy", esLocale).format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
    }

    fun formatShortDate(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        return SimpleDateFormat("d MMM", esLocale).format(cal.time)
    }

    fun formatMonthTitle(monthKey: String): String {
        val cal = parseDateKey("$monthKey-01")
        val raw = SimpleDateFormat("MMMM yyyy", esLocale).format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
    }

    fun weekDatesMonToSun(anchorDateKey: String): List<String> {
        val cal = parseDateKey(anchorDateKey)
        cal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val offset = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> -1
            Calendar.WEDNESDAY -> -2
            Calendar.THURSDAY -> -3
            Calendar.FRIDAY -> -4
            Calendar.SATURDAY -> -5
            Calendar.SUNDAY -> -6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_MONTH, offset)
        return (0 until 7).map { i ->
            val key = formatDateKey(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            key
        }
    }

    fun weekKey(anchorDateKey: String): String {
        val mon = weekDatesMonToSun(anchorDateKey).first()
        val cal = parseDateKey(mon)
        cal.firstDayOfWeek = Calendar.MONDAY
        val weekNum = cal.get(Calendar.WEEK_OF_YEAR)
        val year = cal.get(Calendar.YEAR)
        return "$year-W${weekNum.toString().padStart(2, '0')}"
    }

    fun dayShortName(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        return SimpleDateFormat("EEE", esLocale).format(cal.time).uppercase(esLocale)
    }

    fun dayNumber(dateKey: String): String = dateKey.takeLast(2).trimStart('0').ifEmpty { "0" }

    fun monthCalendarGrid(monthKey: String): List<String?> {
        val cal = parseDateKey("$monthKey-01")
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = when (firstDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        val cells = mutableListOf<String?>()
        repeat(leadingEmpty) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cells.add("$monthKey-${day.toString().padStart(2, '0')}")
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun lastNDays(days: Int, endDateKey: String = todayKey()): List<String> {
        return (-(days - 1)..0).map { shiftDate(endDateKey, it) }
    }

    fun calculateHabitStreak(completedDates: List<String>, today: String = todayKey()): Int {
        val dateSet = completedDates.toSet()
        var streak = 0
        var cursor = if (today in dateSet) today else shiftDate(today, -1)
        while (cursor in dateSet && streak < 400) {
            streak++
            cursor = shiftDate(cursor, -1)
        }
        return streak
    }
}
