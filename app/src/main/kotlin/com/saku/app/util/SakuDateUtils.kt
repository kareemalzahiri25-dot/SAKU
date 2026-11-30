package com.saku.app.util

import java.util.Calendar
import java.util.Locale

object SakuDateUtils {

    private val monthShortId = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val monthShortEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    private val monthLookup: Map<String, Int> = buildMap {
        monthShortId.forEachIndexed { idx, name -> put(name.lowercase(Locale.ROOT), idx) }
        monthShortEn.forEachIndexed { idx, name -> put(name.lowercase(Locale.ROOT), idx) }
        val fullId = listOf(
            "januari", "februari", "maret", "april", "mei", "juni",
            "juli", "agustus", "september", "oktober", "november", "desember"
        )
        val fullEn = listOf(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december"
        )
        fullId.forEachIndexed { idx, name -> put(name, idx) }
        fullEn.forEachIndexed { idx, name -> put(name, idx) }
    }

    fun formatTimestamp(millis: Long, isEn: Boolean = false): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val month = if (isEn) monthShortEn[monthIdx] else monthShortId[monthIdx]
        val year = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return "$day $month $year, $hour:$minute"
    }

    fun formatShortDayMonth(millis: Long, isEn: Boolean = false): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val month = if (isEn) monthShortEn[monthIdx] else monthShortId[monthIdx]
        return "$day $month"
    }

    fun currentFormattedDateTime(isEn: Boolean = false, nowMillis: Long = System.currentTimeMillis()): String {
        return formatTimestamp(nowMillis, isEn)
    }

    /**
     * Parses common receipt/UI date strings (e.g. "22 Nov 2026, 11:20", "2026-11-29", "29/11/2026")
     * into epoch milliseconds. Returns [fallbackMillis] for blank or relative labels like "Hari ini"/"Today".
     */
    fun parseDateTextToMillis(dateText: String, fallbackMillis: Long = System.currentTimeMillis()): Long {
        val trimmed = dateText.trim()
        if (trimmed.isBlank() ||
            trimmed.equals("Hari ini", ignoreCase = true) ||
            trimmed.equals("Today", ignoreCase = true)
        ) {
            return fallbackMillis
        }

        val fallbackCal = Calendar.getInstance().apply { timeInMillis = fallbackMillis }

        // 1. Try ISO format: yyyy-MM-dd (optional HH:mm)
        val isoRegex = Regex("""(\d{4})[-/](\d{1,2})[-/](\d{1,2})(?:[T,\s]+(\d{1,2}):(\d{2}))?""")
        isoRegex.find(trimmed)?.let { match ->
            val year = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val day = match.groupValues[3].toIntOrNull()
            val hour = match.groupValues[4].toIntOrNull() ?: fallbackCal.get(Calendar.HOUR_OF_DAY)
            val minute = match.groupValues[5].toIntOrNull() ?: fallbackCal.get(Calendar.MINUTE)
            if (year != null && month in 1..12 && day in 1..31) {
                return buildMillis(year, month!! - 1, day!!, hour, minute)
            }
        }

        // 2. Try named month format: dd MMM yyyy (, HH:mm)? or similar
        val namedRegex = Regex("""(\d{1,2})\s+([A-Za-z]+)\s+(\d{2,4})(?:[,\s]+(\d{1,2})[:.](\d{2}))?""")
        namedRegex.find(trimmed)?.let { match ->
            val day = match.groupValues[1].toIntOrNull()
            val monthIdx = monthLookup[match.groupValues[2].lowercase(Locale.ROOT)]
            val rawYear = match.groupValues[3].toIntOrNull()
            val year = if (rawYear != null && rawYear < 100) 2000 + rawYear else rawYear
            val hour = match.groupValues[4].toIntOrNull() ?: 12
            val minute = match.groupValues[5].toIntOrNull() ?: 0
            if (day in 1..31 && monthIdx != null && year != null) {
                return buildMillis(year, monthIdx, day!!, hour, minute)
            }
        }

        // 3. Try numeric dd/MM/yyyy or dd-MM-yyyy (optional HH:mm)
        val dmyRegex = Regex("""(\d{1,2})[-/](\d{1,2})[-/](\d{2,4})(?:[,\s]+(\d{1,2})[:.](\d{2}))?""")
        dmyRegex.find(trimmed)?.let { match ->
            val day = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val rawYear = match.groupValues[3].toIntOrNull()
            val year = if (rawYear != null && rawYear < 100) 2000 + rawYear else rawYear
            val hour = match.groupValues[4].toIntOrNull() ?: 12
            val minute = match.groupValues[5].toIntOrNull() ?: 0
            if (day in 1..31 && month in 1..12 && year != null) {
                return buildMillis(year, month!! - 1, day!!, hour, minute)
            }
        }

        return fallbackMillis
    }

    fun normalizeToDisplayDate(rawDate: String, isEn: Boolean = false, fallbackMillis: Long = System.currentTimeMillis()): String {
        val millis = parseDateTextToMillis(rawDate, fallbackMillis)
        return formatTimestamp(millis, isEn)
    }

    fun yearMonthOf(millis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun isInYearMonth(millis: Long, year: Int, month1To12: Int): Boolean {
        val (y, m) = yearMonthOf(millis)
        return y == year && m == month1To12
    }

    fun isInYear(millis: Long, year: Int): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) == year
    }

    fun quarterOf(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return (cal.get(Calendar.MONTH) / 3) + 1 // 1..4
    }

    /** Returns 0 for Monday .. 6 for Sunday. */
    fun dayOfWeekMonToSunIndex(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }

    data class WeekWindow(
        val startMillis: Long,
        val endMillis: Long,
        val label: String
    )

    /**
     * Generates real Monday–Sunday calendar weeks overlapping the given [year] and [month1To12].
     */
    fun weeksInMonth(year: Int, month1To12: Int, isEn: Boolean = false): List<WeekWindow> {
        val monthNames = if (isEn) monthShortEn else monthShortId
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val lastDay = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val endOfMonthMillis = Calendar.getInstance().apply {
            timeInMillis = firstOfMonth.timeInMillis
            set(Calendar.DAY_OF_MONTH, lastDay)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        // Rewind to Monday of the week containing day 1
        val cursor = (firstOfMonth.clone() as Calendar).apply {
            while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                add(Calendar.DAY_OF_MONTH, -1)
            }
        }

        val weeks = mutableListOf<WeekWindow>()
        while (cursor.timeInMillis <= endOfMonthMillis) {
            val startCal = cursor.clone() as Calendar
            val endCal = (cursor.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, 6)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val startDay = startCal.get(Calendar.DAY_OF_MONTH)
            val startMonth = monthNames[startCal.get(Calendar.MONTH)]
            val endDay = endCal.get(Calendar.DAY_OF_MONTH)
            val endMonth = monthNames[endCal.get(Calendar.MONTH)]
            val endYear = endCal.get(Calendar.YEAR)

            val label = if (startCal.get(Calendar.MONTH) == endCal.get(Calendar.MONTH)) {
                "$startDay - $endDay $endMonth $endYear"
            } else {
                "$startDay $startMonth - $endDay $endMonth $endYear"
            }
            weeks.add(WeekWindow(startCal.timeInMillis, endCal.timeInMillis, label))
            cursor.add(Calendar.DAY_OF_MONTH, 7)
        }
        return weeks
    }

    /** Returns the index of the week containing [referenceMillis], or the last week in the month if outside. */
    fun defaultWeekIndexForMonth(
        weeks: List<WeekWindow>,
        referenceMillis: Long = System.currentTimeMillis()
    ): Int {
        if (weeks.isEmpty()) return 0
        val idx = weeks.indexOfFirst { referenceMillis in it.startMillis..it.endMillis }
        return if (idx >= 0) idx else weeks.lastIndex
    }

    fun recentSixMonthsEndingAt(year: Int, month1To12: Int): List<Pair<Int, Int>> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val list = ArrayList<Pair<Int, Int>>(6)
        cal.add(Calendar.MONTH, -5)
        repeat(6) {
            list.add(cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1))
            cal.add(Calendar.MONTH, 1)
        }
        return list
    }

    private fun buildMillis(year: Int, month0To11: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0To11.coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
