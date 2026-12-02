package com.saku.app.util

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object SakuDateUtils {

    private val monthShortId = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val monthShortEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val monthFullId = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val monthFullEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val weekdayFullId = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    private val weekdayFullEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val weekdayShortId = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    private val weekdayShortEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun monthShortNames(isEn: Boolean): List<String> = if (isEn) monthShortEn else monthShortId

    fun monthFullNames(isEn: Boolean): List<String> = if (isEn) monthFullEn else monthFullId

    fun weekdayShortNamesMonStart(isEn: Boolean): List<String> = if (isEn) weekdayShortEn else weekdayShortId

    fun dayOfMonthOf(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun daysInMonth(year: Int, month1To12: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Monday .. 6 for Sunday for the 1st day of [year]/[month1To12]. */
    fun firstDayOffsetMonStart(year: Int, month1To12: Int): Int {
        val millis = buildMillis(year, (month1To12 - 1).coerceIn(0, 11), 1, 12, 0)
        return dayOfWeekMonToSunIndex(millis)
    }

    fun weekdayNameForDate(year: Int, month1To12: Int, day: Int, isEn: Boolean): String {
        val millis = buildMillis(year, (month1To12 - 1).coerceIn(0, 11), day, 12, 0)
        val idx = dayOfWeekMonToSunIndex(millis).coerceIn(0, 6)
        return if (isEn) weekdayShortEn[idx] else weekdayFullId[idx]
    }

    private val monthLookup: Map<String, Int> = buildMap {
        monthShortId.forEachIndexed { idx, name -> put(name.lowercase(Locale.ROOT), idx) }
        monthShortEn.forEachIndexed { idx, name -> put(name.lowercase(Locale.ROOT), idx) }
        monthFullId.forEachIndexed { idx, name -> put(name.lowercase(Locale.ROOT), idx) }
        monthFullEn.forEachIndexed { idx, name -> put(name.lowercase(Locale.ROOT), idx) }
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

    /** Formats calendar date components into ISO `yyyy-MM-dd`. */
    fun formatBirthDateIso(year: Int, month1To12: Int, day: Int): String {
        return String.format(Locale.ROOT, "%04d-%02d-%02d", year, month1To12, day)
    }

    /** Parses ISO `yyyy-MM-dd` into UTC midnight millis for Material3 `DatePicker`, or null if invalid. */
    fun parseBirthDateIsoToUtcMillis(isoDate: String): Long? {
        val match = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(isoDate.trim()) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month1To12 = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (month1To12 !in 1..12 || day !in 1..31) return null

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            isLenient = false
            clear()
            set(year, month1To12 - 1, day, 0, 0, 0)
        }
        return runCatching { cal.timeInMillis }.getOrNull()
    }

    /** Converts UTC midnight millis from Material3 `DatePicker` to ISO `yyyy-MM-dd`. */
    fun utcMillisToBirthDateIso(utcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return formatBirthDateIso(
            year = cal.get(Calendar.YEAR),
            month1To12 = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Formats ISO `yyyy-MM-dd` into a localized display date (e.g. `14 Mei 1998`). */
    fun formatBirthDateForDisplay(isoDate: String, isEn: Boolean = false): String {
        val utcMillis = parseBirthDateIsoToUtcMillis(isoDate) ?: return ""
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val month = if (isEn) monthFullEn[monthIdx] else monthFullId[monthIdx]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    /** Shifts `(year, month1To12)` by [deltaMonths] and returns the resulting `(year, month1To12)`. */
    fun shiftMonth(year: Int, month1To12: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    /**
     * Shifts the active week window by [deltaWeeks] even across month and year boundaries,
     * returning `(newYear, newMonth1To12, newWeekIndex)`.
     */
    fun shiftWeekAcrossMonths(
        year: Int,
        month1To12: Int,
        weekIndex: Int,
        deltaWeeks: Int,
        isEn: Boolean = false
    ): Triple<Int, Int, Int> {
        val currentWeeks = weeksInMonth(year, month1To12, isEn)
        if (currentWeeks.isEmpty()) return Triple(year, month1To12, 0)
        val clampedIdx = weekIndex.coerceIn(0, currentWeeks.lastIndex)
        val currentStart = currentWeeks[clampedIdx].startMillis

        val shiftedCal = Calendar.getInstance().apply {
            timeInMillis = currentStart
            add(Calendar.DAY_OF_MONTH, deltaWeeks * 7)
        }
        val targetStartMillis = shiftedCal.timeInMillis

        // Anchor to Thursday (start + 3 days) so ISO month ownership avoids duplicate edge weeks
        val anchorCal = (shiftedCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 3)
        }
        val targetYear = anchorCal.get(Calendar.YEAR)
        val targetMonth = anchorCal.get(Calendar.MONTH) + 1
        val targetWeeks = weeksInMonth(targetYear, targetMonth, isEn)
        val matchedIdx = targetWeeks.indexOfFirst { it.startMillis == targetStartMillis }
            .takeIf { it >= 0 }
            ?: targetWeeks.indexOfFirst { anchorCal.timeInMillis in it.startMillis..it.endMillis }
                .coerceAtLeast(0)
        return Triple(targetYear, targetMonth, matchedIdx)
    }

    /** Returns local start (`00:00:00.000`) and end (`23:59:59.999`) millis for [year]/[month1To12]. */
    fun monthDateBoundsMillis(year: Int, month1To12: Int): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    /** Returns local start (`00:00:00.000` Jan 1) and end (`23:59:59.999` Dec 31) millis for [year]. */
    fun yearDateBoundsMillis(year: Int): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    /** Converts a Material3 `DatePicker` UTC midnight timestamp to local `00:00:00.000` millis. */
    fun localDayStartFromUtcPicker(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /** Converts a Material3 `DatePicker` UTC midnight timestamp to local `23:59:59.999` millis. */
    fun localDayEndFromUtcPicker(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                23,
                59,
                59
            )
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    /** Converts local millis into UTC midnight millis suitable for Material3 `DateRangePickerState`. */
    fun localMillisToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }.timeInMillis
    }

    /** Formats a localized date range such as `1 - 30 Nov 2026` or `28 Des 2026 - 3 Jan 2027`. */
    fun formatDateRangeShort(startMillis: Long, endMillis: Long, isEn: Boolean = false): String {
        val monthNames = if (isEn) monthShortEn else monthShortId
        val startCal = Calendar.getInstance().apply { timeInMillis = minOf(startMillis, endMillis) }
        val endCal = Calendar.getInstance().apply { timeInMillis = maxOf(startMillis, endMillis) }

        val sDay = startCal.get(Calendar.DAY_OF_MONTH)
        val sMonthIdx = startCal.get(Calendar.MONTH).coerceIn(0, 11)
        val sYear = startCal.get(Calendar.YEAR)

        val eDay = endCal.get(Calendar.DAY_OF_MONTH)
        val eMonthIdx = endCal.get(Calendar.MONTH).coerceIn(0, 11)
        val eYear = endCal.get(Calendar.YEAR)

        return when {
            sYear == eYear && sMonthIdx == eMonthIdx && sDay == eDay ->
                "$sDay ${monthNames[sMonthIdx]} $sYear"
            sYear == eYear && sMonthIdx == eMonthIdx ->
                "$sDay - $eDay ${monthNames[eMonthIdx]} $eYear"
            sYear == eYear ->
                "$sDay ${monthNames[sMonthIdx]} - $eDay ${monthNames[eMonthIdx]} $eYear"
            else ->
                "$sDay ${monthNames[sMonthIdx]} $sYear - $eDay ${monthNames[eMonthIdx]} $eYear"
        }
    }

    /** Formats a single local date concisely as `01 Nov 2026`. */
    fun formatShortDateWithYear(millis: Long, isEn: Boolean = false): String {
        val monthNames = if (isEn) monthShortEn else monthShortId
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = monthNames[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    /** Computes inclusive calendar day count between [startMillis] and [endMillis] (minimum 1). */
    fun daysBetweenInclusive(startMillis: Long, endMillis: Long): Int {
        val sUtc = localMillisToUtcPickerMillis(minOf(startMillis, endMillis))
        val eUtc = localMillisToUtcPickerMillis(maxOf(startMillis, endMillis))
        return (((eUtc - sUtc) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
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
