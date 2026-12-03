package com.saku.app.ui.reports

import com.saku.app.data.CategoryType
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.TransactionItem
import com.saku.app.data.preference.HomeBalanceMode
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuMint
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

    @Test
    fun budgetMetricsAndFormatting_computeRemainingPercentAndOverbudgetStates() {
        val m1 = computeBudgetMetrics(budget = 90_330_000L, spent = 63_300L)
        assertEquals(90_266_700L, m1.remaining)
        assertEquals("99,93%", formatRemainingPercentText(m1, isEn = false))
        assertEquals("99.93%", formatRemainingPercentText(m1, isEn = true))
        assertTrue(!m1.isOverBudget && !m1.isWarning)

        val m2 = computeBudgetMetrics(budget = 330_000L, spent = 63_300L)
        assertEquals(266_700L, m2.remaining)
        assertEquals("80,82%", formatRemainingPercentText(m2, isEn = false))

        val mFull = computeBudgetMetrics(budget = 90_000_000L, spent = 0L)
        assertEquals("100%", formatRemainingPercentText(mFull, isEn = false))

        val mWarning = computeBudgetMetrics(budget = 1_000_000L, spent = 850_000L)
        assertTrue(mWarning.isWarning && !mWarning.isOverBudget)

        val mOver = computeBudgetMetrics(budget = 500_000L, spent = 600_000L)
        assertTrue(mOver.isOverBudget)
        assertEquals(-100_000L, mOver.remaining)
        assertEquals("0%", formatRemainingPercentText(mOver, isEn = false))

        val mEmpty = computeBudgetMetrics(budget = 0L, spent = 0L)
        assertEquals("--", formatRemainingPercentText(mEmpty, isEn = false))
    }

    @Test
    fun monthlyStatisticsRows_filterByYearAndSortNewestFirst() {
        val dec26 = SakuDateUtils.parseDateTextToMillis("02 Des 2026, 10:00")
        val nov26 = SakuDateUtils.parseDateTextToMillis("15 Nov 2026, 12:00")
        val dec25 = SakuDateUtils.parseDateTextToMillis("20 Des 2025, 09:00")

        val txs = listOf(
            TransactionItem("1", "Belanja", "", -63_300L, true, CategoryType.GENERAL, "Belanja", "02 Des 2026, 10:00", timestampMillis = dec26),
            TransactionItem("2", "Bonus", "", 9_000L, false, CategoryType.INCOME, "", "02 Des 2026, 10:00", timestampMillis = dec26),
            TransactionItem("3", "Makan", "", -100_000L, true, CategoryType.FOOD, "Pokok", "15 Nov 2026, 12:00", timestampMillis = nov26),
            TransactionItem("4", "Gaji", "", 5_000_000L, false, CategoryType.INCOME, "", "20 Des 2025, 09:00", timestampMillis = dec25)
        )

        val allRows = buildMonthlyStatisticsRows(txs, yearFilter = null)
        assertEquals(3, allRows.size)
        assertEquals(2026, allRows[0].year)
        assertEquals(12, allRows[0].month)
        assertEquals(-54_300L, allRows[0].balance)
        assertEquals(2026, allRows[1].year)
        assertEquals(11, allRows[1].month)
        assertEquals(2025, allRows[2].year)

        val rows2026 = buildMonthlyStatisticsRows(txs, yearFilter = 2026)
        assertEquals(2, rows2026.size)
        assertTrue(rows2026.all { it.year == 2026 })
    }

    @Test
    fun monthlyPocketExpensesAndEffectiveBudget_aggregateCorrectly() {
        val dec26 = SakuDateUtils.parseDateTextToMillis("02 Des 2026, 10:00")
        val nov26 = SakuDateUtils.parseDateTextToMillis("02 Nov 2026, 10:00")
        val pockets = listOf(
            PocketDetailItem("p1", "Belanja", PocketCategory.KEINGINAN, 63_300L, 330_000L, 266_700L, "Aman", SakuEmerald, SakuMint, SakuEmerald, SakuMint),
            PocketDetailItem("p2", "Hiburan", PocketCategory.KEINGINAN, 0L, 90_000_000L, 90_000_000L, "Aman", SakuEmerald, SakuMint, SakuEmerald, SakuMint)
        )
        val txs = listOf(
            TransactionItem("1", "Mart", "", -63_300L, true, CategoryType.GENERAL, "Belanja", "02 Des 2026, 10:00", timestampMillis = dec26),
            TransactionItem("2", "Mart Lalu", "", -50_000L, true, CategoryType.GENERAL, "Belanja", "02 Nov 2026, 10:00", timestampMillis = nov26)
        )

        val decExpenses = buildMonthlyPocketExpenses(txs, pockets, 2026, 12)
        assertEquals(63_300L, decExpenses["p1"])
        assertEquals(0L, decExpenses["p2"])

        assertEquals(90_330_000L, resolveEffectiveMonthlyBudget(pockets, null))
        assertEquals(50_000_000L, resolveEffectiveMonthlyBudget(pockets, 50_000_000L))
        assertEquals(HomeBalanceMode.TOTAL, HomeBalanceMode.fromCode("total"))
        assertEquals(HomeBalanceMode.MONTHLY, HomeBalanceMode.fromCode("unknown"))
    }
}
