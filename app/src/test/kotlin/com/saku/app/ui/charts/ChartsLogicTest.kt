package com.saku.app.ui.charts

import com.saku.app.data.CategoryType
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.chartsUiStringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ChartsLogicTest {

    private val chartsStrings = chartsUiStringsFor(isEn = false)

    private fun localMillis(year: Int, month1To12: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1To12 - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun buildChartPeriodTabs_monthMode_startsAtJanuaryAndPrependingAddsPriorYear() {
        val nowMillis = localMillis(2026, 4, 15)

        val currentYearTabs = buildChartPeriodTabs(
            granularity = ChartGranularity.MONTH,
            loadedStartYear = 2026,
            nowMillis = nowMillis,
            chartsStrings = chartsStrings,
            isEn = false
        )

        assertEquals(listOf("Jan 2026", "Feb 2026", "Bulan lalu", "Bulan ini"), currentYearTabs.map { it.label })

        val withPreviousYearTabs = buildChartPeriodTabs(
            granularity = ChartGranularity.MONTH,
            loadedStartYear = 2025,
            nowMillis = nowMillis,
            chartsStrings = chartsStrings,
            isEn = false
        )

        assertEquals(16, withPreviousYearTabs.size)
        assertEquals("Jan 2025", withPreviousYearTabs.first().label)
        assertEquals("Des 2025", withPreviousYearTabs[11].label)
        assertEquals("Bulan ini", withPreviousYearTabs.last().label)
    }

    @Test
    fun buildChartPeriodTabs_weekAndYearModes_labelCurrentAndPreviousCorrectly() {
        val nowMillis = localMillis(2026, 4, 15)

        val yearTabs = buildChartPeriodTabs(
            granularity = ChartGranularity.YEAR,
            loadedStartYear = 2024,
            nowMillis = nowMillis,
            chartsStrings = chartsStrings,
            isEn = false
        )
        assertEquals(listOf("2024", "Tahun lalu", "Tahun ini"), yearTabs.map { it.label })

        val weekTabs = buildChartPeriodTabs(
            granularity = ChartGranularity.WEEK,
            loadedStartYear = 2026,
            nowMillis = nowMillis,
            chartsStrings = chartsStrings,
            isEn = false
        )
        assertTrue(weekTabs.size >= 15)
        assertEquals("Minggu lalu", weekTabs[weekTabs.size - 2].label)
        assertEquals("Minggu ini", weekTabs.last().label)
        assertEquals("13 Apr - 19 Apr", weekTabs.last().subtitle)
        assertTrue(yearTabs.last().subtitle.isEmpty())
    }

    @Test
    fun buildChartSummaryBundle_aggregatesCategoriesTop5PlusOthersAndSubPeriods() {
        val txs = listOf(
            TransactionItem("1", "Makan Siang", "", -300_000L, true, CategoryType.FOOD, "Makan & Minum", timestampMillis = localMillis(2026, 4, 2)),
            TransactionItem("2", "Kopi", "", -100_000L, true, CategoryType.FOOD, "Makan & Minum", timestampMillis = localMillis(2026, 4, 3)),
            TransactionItem("3", "Bensin", "", -200_000L, true, CategoryType.TRANSPORT, "Transportasi", timestampMillis = localMillis(2026, 4, 5)),
            TransactionItem("4", "Bioskop", "", -150_000L, true, CategoryType.ENTERTAINMENT, "Hiburan", timestampMillis = localMillis(2026, 4, 8)),
            TransactionItem("5", "Listrik", "", -120_000L, true, CategoryType.GENERAL, "Tagihan", timestampMillis = localMillis(2026, 4, 10)),
            TransactionItem("6", "Vitamin", "", -80_000L, true, CategoryType.GENERAL, "Kesehatan", timestampMillis = localMillis(2026, 4, 12)),
            TransactionItem("7", "Buku", "", -50_000L, true, CategoryType.GENERAL, "Pendidikan", timestampMillis = localMillis(2026, 4, 14)),
            TransactionItem("8", "Gaji", "", 5_000_000L, false, CategoryType.INCOME, "", timestampMillis = localMillis(2026, 4, 1))
        )

        val monthTabs = buildChartPeriodTabs(
            granularity = ChartGranularity.MONTH,
            loadedStartYear = 2026,
            nowMillis = localMillis(2026, 4, 15),
            chartsStrings = chartsStrings,
            isEn = false
        )
        val aprilTab = monthTabs.last()

        val expenseSummary = buildChartSummaryBundle(
            allTransactions = txs,
            flowType = ChartFlowType.EXPENSE,
            granularity = ChartGranularity.MONTH,
            rangeStartMillis = aprilTab.startMillis,
            rangeEndMillis = aprilTab.endMillis,
            othersLabel = "Lainnya",
            isEn = false,
            isDark = false
        )

        assertEquals(1_000_000L, expenseSummary.totalAmount)
        assertEquals(6, expenseSummary.categoryRows.size)
        assertEquals("Makan & Minum", expenseSummary.categoryRows.first().title)
        assertEquals(400_000L, expenseSummary.categoryRows.first().amount)
        assertEquals(0.4f, expenseSummary.categoryRows.first().shareFraction, 0.001f)

        // Top 5 + "Lainnya"
        assertEquals(6, expenseSummary.categoryDonutSlices.size)
        assertEquals("Lainnya", expenseSummary.categoryDonutSlices.last().label)
        assertEquals(50_000L, expenseSummary.categoryDonutSlices.last().amount)

        // Sub-periods exist for Month granularity
        assertTrue(expenseSummary.subPeriodDonutSlices.isNotEmpty())
        assertEquals(30, expenseSummary.trendSeries.points.size)
        assertEquals(1_000_000L, expenseSummary.trendSeries.totalAmount)
        assertEquals(33_333L, expenseSummary.trendSeries.averageAmount)

        val incomeSummary = buildChartSummaryBundle(
            allTransactions = txs,
            flowType = ChartFlowType.INCOME,
            granularity = ChartGranularity.MONTH,
            rangeStartMillis = aprilTab.startMillis,
            rangeEndMillis = aprilTab.endMillis,
            othersLabel = "Lainnya",
            isEn = false,
            isDark = false
        )
        assertEquals(5_000_000L, incomeSummary.totalAmount)
        assertEquals(1, incomeSummary.categoryRows.size)
        assertEquals("Gaji", incomeSummary.categoryRows.first().title)
    }

    @Test
    fun buildCategoryDetailData_sortsByAmountAndDateAccurately() {
        val txs = listOf(
            TransactionItem("a", "Kopi Pagi", "", -25_000L, true, CategoryType.FOOD, "Makan & Minum", timestampMillis = localMillis(2026, 4, 10)),
            TransactionItem("b", "Makan Malam", "", -150_000L, true, CategoryType.FOOD, "Makan & Minum", timestampMillis = localMillis(2026, 4, 3)),
            TransactionItem("c", "Sarapan", "", -50_000L, true, CategoryType.FOOD, "Makan & Minum", timestampMillis = localMillis(2026, 4, 8))
        )

        val start = localMillis(2026, 4, 1, hour = 0)
        val end = localMillis(2026, 4, 30, hour = 23)

        val (byAmount, trend) = buildCategoryDetailData(
            allTransactions = txs,
            categoryKey = "POCKET:makan & minum",
            isExpense = true,
            rangeStartMillis = start,
            rangeEndMillis = end,
            sortMode = ChartDetailSortMode.AMOUNT,
            isEn = false
        )
        assertEquals(listOf("b", "c", "a"), byAmount.map { it.transaction.id })
        assertEquals(225_000L, trend.totalAmount)

        val (byDate, _) = buildCategoryDetailData(
            allTransactions = txs,
            categoryKey = "POCKET:makan & minum",
            isExpense = true,
            rangeStartMillis = start,
            rangeEndMillis = end,
            sortMode = ChartDetailSortMode.DATE,
            isEn = false
        )
        assertEquals(listOf("a", "c", "b"), byDate.map { it.transaction.id })
    }
}
