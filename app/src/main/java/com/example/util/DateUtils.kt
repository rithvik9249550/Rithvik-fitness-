package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val headerFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val weekdayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEEE", Locale.US)

    private val monthYearFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.US)

    fun todayIso(): String = isoFormat.format(Calendar.getInstance().time)

    fun parseCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        try {
            val d = isoFormat.parse(iso)
            if (d != null) cal.time = d
        } catch (_: Exception) {
        }
        return cal
    }

    fun formatIso(cal: Calendar): String = isoFormat.format(cal.time)

    fun addDays(iso: String, days: Int): String {
        val cal = parseCalendar(iso)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return formatIso(cal)
    }

    fun addMonths(year: Int, monthZeroBased: Int, delta: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, delta)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun displayDate(iso: String): String = headerFormat.format(parseCalendar(iso).time)

    fun displayWeekday(iso: String): String = weekdayFormat.format(parseCalendar(iso).time)

    fun displayMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun monthBounds(year: Int, monthZeroBased: Int): Pair<String, String> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val start = formatIso(cal)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = formatIso(cal)
        return start to end
    }

    fun daysInMonthGrid(year: Int, monthZeroBased: Int): List<String?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        // Monday-first grid (0 = Mon .. 6 = Sun)
        val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<String?>()
        repeat(firstDayOfWeek) { cells.add(null) }
        for (d in 1..maxDay) {
            cal.set(Calendar.DAY_OF_MONTH, d)
            cells.add(formatIso(cal))
        }
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    /**
     * Maps ISO date to split day number 1..7 (Monday = Day 1 .. Sunday = Day 7).
     */
    fun dayOfCycle(iso: String): Int {
        val dow = parseCalendar(iso).get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
        return if (dow == Calendar.SUNDAY) 7 else dow - 1
    }

    fun formatDuration(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
        else String.format(Locale.US, "%02d:%02d", m, sec)
    }

    fun formatWeight(kg: Double, unit: String): String {
        val v = if (unit == "LB") kg * 2.20462 else kg
        return if (v % 1.0 == 0.0) "${v.toInt()}" else String.format(Locale.US, "%.1f", v)
    }

    fun kgToDisplay(kg: Double, unit: String): Double {
        return if (unit == "LB") (kg * 2.20462 * 10).roundToInt() / 10.0 else kg
    }

    fun displayToKg(value: Double, unit: String): Double {
        return if (unit == "LB") (value / 2.20462 * 10).roundToInt() / 10.0 else value
    }

    fun motivationalMessageForDay(dayNumber: Int): String = when (dayNumber) {
        1 -> "Pull heavy, control the eccentric, build width."
        2 -> "Lock your shoulders back and press with intent."
        3 -> "Leg day separates commitment from wishes."
        4 -> "Carve width in the delts and brace every rep."
        5 -> "Chase one extra clean rep on every pull."
        6 -> "Finish the week strong with crisp tension."
        else -> "Growth happens in recovery. Hydrate, stretch, sleep."
    }
}
