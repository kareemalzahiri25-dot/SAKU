package com.saku.app.ui.reports

import com.saku.app.data.CategoryType
import com.saku.app.data.TransactionItem
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SakuDateUtilsAndReportsTest {

    @Test
    fun parseDateTextToMillis_supportsIndonesianEnglishAndIsoFormats() {
        val idMillis = SakuDateUtils.parseDateTextToMillis("25 Okt 2026, 16:10")
        val (idYear, idMonth) = SakuDateUtils.yearMonthOf(idMillis)
        assertEquals(2026, idYear)
        assertEquals(10, idMonth)

        val enMillis = SakuDateUtils.parseDateTextToMillis("15 May 2026, 09:00")
        val (enYear, enMonth) = SakuDateUtils.yearMonthOf(enMillis)
        assertEquals(2026, enYear)
        assertEquals(5, enMonth)

        val isoMillis = SakuDateUtils.parseDateTextToMillis("2026-11-29 19:45")
        val cal = Calendar.getInstance().apply { timeInMillis = isoMillis }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, cal.get(Calendar.MONTH))
        assertEquals(29, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun dynamicReportFiltersAndCharts_reflectNewTransactionsOnAnyDate() {
        val nov29 = SakuDateUtils.parseDateTextToMillis("29 Nov 2026, 18:00")
        val nov18 = SakuDateUtils.parseDateTextToMillis("18 Nov 2026, 14:30")
        val oct10 = SakuDateUtils.parseDateTextToMillis("10 Okt 2026, 10:00")

        val txs = listOf(
            TransactionItem("1", "Makan Malam", "", -120_000L, true, CategoryType.FOOD, "Kebutuhan Pokok", "29 Nov 2026, 18:00", timestampMillis = nov29),
            TransactionItem("2", "Groceries", "", -450_000L, true, CategoryType.FOOD, "Kebutuhan Pokok", "18 Nov 2026, 14:30", timestampMillis = nov18),
            TransactionItem("3", "Servis", "", -280_000L, true, CategoryType.TRANSPORT, "Transportasi", "10 Okt 2026, 10:00", timestampMillis = oct10)
        )

        val weeks = SakuDateUtils.weeksInMonth(2026, 11, isEn = false)
        val weekWith29 = weeks.first { nov29 in it.startMillis..it.endMillis }

        // Weekly filter must include 29 Nov 2026 (which was missed by old hardcoded day filter)
        val weeklyTxs = filterTransactionsForPeriod(txs, periodTab = 0, selectedYear = 2026, selectedMonth = 11, weekWindow = weekWith29)
        assertEquals(1, weeklyTxs.size)
        assertEquals("1", weeklyTxs.first().id)

        // 29 Nov 2026 is Sunday -> bar index 6 ("Min")
        val weeklyBars = buildWeeklyChartBars(txs, weekWith29, isEn = false)
        assertEquals("Min", weeklyBars[6].first)
        assertEquals(120_000L, weeklyBars[6].third)

        // Monthly 6-month bars ending Nov 2026: Okt = 280k, Nov = 570k
        val monthlyBars = buildMonthlyChartBars(txs, selectedYear = 2026, selectedMonth = 11, isEn = false)
        assertEquals(6, monthlyBars.size)
        assertEquals("Okt", monthlyBars[4].first)
        assertEquals(280_000L, monthlyBars[4].third)
        assertEquals("Nov", monthlyBars[5].first)
        assertEquals(570_000L, monthlyBars[5].third)

        // Yearly Q4 bar = 850k
        val yearlyBars = buildYearlyChartBars(txs, selectedYear = 2026, isEn = false)
        assertTrue(yearlyBars[0].third == 0L)
        assertEquals(850_000L, yearlyBars[3].third)
    }

    @Test
    fun birthDateIsoHelpers_roundTripWithoutTimezoneShiftAndValidateDates() {
        val iso = SakuDateUtils.formatBirthDateIso(1998, 5, 14)
        assertEquals("1998-05-14", iso)

        val utcMillis = SakuDateUtils.parseBirthDateIsoToUtcMillis(iso)
        assertTrue(utcMillis != null)
        assertEquals(iso, SakuDateUtils.utcMillisToBirthDateIso(utcMillis!!))

        assertEquals("14 Mei 1998", SakuDateUtils.formatBirthDateForDisplay(iso, isEn = false))
        assertEquals("14 May 1998", SakuDateUtils.formatBirthDateForDisplay(iso, isEn = true))

        assertNull(SakuDateUtils.parseBirthDateIsoToUtcMillis(""))
        assertNull(SakuDateUtils.parseBirthDateIsoToUtcMillis("1998-02-30"))
        assertEquals("", SakuDateUtils.formatBirthDateForDisplay("invalid-date", isEn = false))
    }

    @Test
    fun periodNavigationHelpers_shiftMonthsWeeksAndCustomRangesAccurately() {
        assertEquals(2025 to 12, SakuDateUtils.shiftMonth(2026, 1, -1))
        assertEquals(2027 to 1, SakuDateUtils.shiftMonth(2026, 12, 1))

        // Step backward from first week of Dec 2026 into Nov 2026 without duplicating edge week
        val (prevY, prevM, prevW) = SakuDateUtils.shiftWeekAcrossMonths(2026, 12, 0, -1, isEn = false)
        val decWeek0 = SakuDateUtils.weeksInMonth(2026, 12, isEn = false)[0]
        val prevWeek = SakuDateUtils.weeksInMonth(prevY, prevM, isEn = false)[prevW]
        assertTrue(prevWeek.endMillis < decWeek0.startMillis)

        // Step forward back to Dec 2026 week 0
        val (backY, backM, backW) = SakuDateUtils.shiftWeekAcrossMonths(prevY, prevM, prevW, 1, isEn = false)
        val backWeek = SakuDateUtils.weeksInMonth(backY, backM, isEn = false)[backW]
        assertEquals(decWeek0.startMillis, backWeek.startMillis)

        // Custom range filter & chart bars
        val nov05 = SakuDateUtils.parseDateTextToMillis("05 Nov 2026, 10:00")
        val nov18 = SakuDateUtils.parseDateTextToMillis("18 Nov 2026, 14:30")
        val nov29 = SakuDateUtils.parseDateTextToMillis("29 Nov 2026, 18:00")
        val txs = listOf(
            TransactionItem("1", "A", "", -100_000L, true, CategoryType.FOOD, "Pokok", "05 Nov 2026, 10:00", timestampMillis = nov05),
            TransactionItem("2", "B", "", -250_000L, true, CategoryType.TRANSPORT, "Transport", "18 Nov 2026, 14:30", timestampMillis = nov18),
            TransactionItem("3", "C", "", -400_000L, true, CategoryType.ENTERTAINMENT, "Hiburan", "29 Nov 2026, 18:00", timestampMillis = nov29)
        )
        val customStart = SakuDateUtils.parseDateTextToMillis("10 Nov 2026, 00:00")
        val customEnd = SakuDateUtils.parseDateTextToMillis("20 Nov 2026, 23:59")
        val customFiltered = filterTransactionsForPeriod(
            allTransactions = txs,
            periodTab = 3,
            selectedYear = 2026,
            selectedMonth = 11,
            weekWindow = decWeek0,
            customStartMillis = customStart,
            customEndMillis = customEnd
        )
        assertEquals(1, customFiltered.size)
        assertEquals("2", customFiltered.first().id)

        val customBars = buildCustomChartBars(txs, customStart, customEnd, isEn = false)
        assertEquals(250_000L, customBars.sumOf { it.third })
    }
}
