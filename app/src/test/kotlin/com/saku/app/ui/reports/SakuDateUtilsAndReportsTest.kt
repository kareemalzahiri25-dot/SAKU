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
    fun monthlyCashflowStats_aggregatesIncomeExpenseNetAndCountsPerMonth() {
        val nov29 = SakuDateUtils.parseDateTextToMillis("29 Nov 2026, 18:00")
        val nov18 = SakuDateUtils.parseDateTextToMillis("18 Nov 2026, 14:30")
        val nov01 = SakuDateUtils.parseDateTextToMillis("01 Nov 2026, 09:00")
        val oct10 = SakuDateUtils.parseDateTextToMillis("10 Okt 2026, 10:00")

        val txs = listOf(
            TransactionItem("1", "Makan Malam", "", -120_000L, true, CategoryType.FOOD, "Kebutuhan Pokok", "29 Nov 2026, 18:00", timestampMillis = nov29),
            TransactionItem("2", "Groceries", "", -450_000L, true, CategoryType.FOOD, "Kebutuhan Pokok", "18 Nov 2026, 14:30", timestampMillis = nov18),
            TransactionItem("3", "Gaji", "", 5_000_000L, false, CategoryType.INCOME, "", "01 Nov 2026, 09:00", timestampMillis = nov01),
            TransactionItem("4", "Servis", "", -280_000L, true, CategoryType.TRANSPORT, "Transportasi", "10 Okt 2026, 10:00", timestampMillis = oct10)
        )

        val novStats = buildMonthlyCashflowStats(txs, year = 2026, month1To12 = 11)
        assertEquals(5_000_000L, novStats.totalIncome)
        assertEquals(570_000L, novStats.totalExpense)
        assertEquals(4_430_000L, novStats.netCashflow)
        assertEquals(1, novStats.incomeCount)
        assertEquals(2, novStats.expenseCount)
        assertEquals(3, novStats.totalCount)

        val octStats = buildMonthlyCashflowStats(txs, year = 2026, month1To12 = 10)
        assertEquals(0L, octStats.totalIncome)
        assertEquals(280_000L, octStats.totalExpense)
        assertEquals(-280_000L, octStats.netCashflow)
        assertEquals(0, octStats.incomeCount)
        assertEquals(1, octStats.expenseCount)

        val decStats = buildMonthlyCashflowStats(txs, year = 2026, month1To12 = 12)
        assertEquals(0, decStats.totalCount)
        assertEquals(0L, decStats.netCashflow)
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

        val (prevY, prevM, prevW) = SakuDateUtils.shiftWeekAcrossMonths(2026, 12, 0, -1, isEn = false)
        val decWeek0 = SakuDateUtils.weeksInMonth(2026, 12, isEn = false)[0]
        val prevWeek = SakuDateUtils.weeksInMonth(prevY, prevM, isEn = false)[prevW]
        assertTrue(prevWeek.endMillis < decWeek0.startMillis)

        val (backY, backM, backW) = SakuDateUtils.shiftWeekAcrossMonths(prevY, prevM, prevW, 1, isEn = false)
        val backWeek = SakuDateUtils.weeksInMonth(backY, backM, isEn = false)[backW]
        assertEquals(decWeek0.startMillis, backWeek.startMillis)

        val monthBounds = SakuDateUtils.monthDateBoundsMillis(2026, 11)
        assertEquals("1 - 30 Nov 2026", SakuDateUtils.formatDateRangeShort(monthBounds.first, monthBounds.second, isEn = false))
    }

    @Test
    fun calendarGridHelpers_computeDaysOffsetAndWeekdayNamesAccurately() {
        assertEquals(31, SakuDateUtils.daysInMonth(2026, 12))
        assertEquals(28, SakuDateUtils.daysInMonth(2026, 2))
        assertEquals(29, SakuDateUtils.daysInMonth(2024, 2))
        // 1 Dec 2026 is Tuesday -> Monday-start offset is 1
        assertEquals(1, SakuDateUtils.firstDayOffsetMonStart(2026, 12))
        assertEquals("Selasa", SakuDateUtils.weekdayNameForDate(2026, 12, 1, isEn = false))
        assertEquals("Rabu", SakuDateUtils.weekdayNameForDate(2026, 12, 2, isEn = false))
        assertEquals("Wed", SakuDateUtils.weekdayNameForDate(2026, 12, 2, isEn = true))
    }
}
