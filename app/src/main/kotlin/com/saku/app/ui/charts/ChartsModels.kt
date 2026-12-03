package com.saku.app.ui.charts

import androidx.compose.ui.graphics.Color
import com.saku.app.data.CategoryType
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.ChartsUiStrings
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.util.SakuDateUtils
import com.saku.app.util.SakuExcelExporter
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class ChartGranularity {
    WEEK,
    MONTH,
    YEAR,
    CUSTOM
}

enum class ChartFlowType {
    EXPENSE,
    INCOME
}

enum class ChartDetailSortMode {
    AMOUNT,
    DATE
}

data class ChartPeriodTab(
    val id: String,
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
    val granularity: ChartGranularity,
    val year: Int,
    val month1To12: Int = 1,
    val subtitle: String = ""
)

data class CategoryChartRow(
    val categoryKey: String,
    val title: String,
    val categoryType: CategoryType,
    val iconRes: Int,
    val amount: Long,
    val shareFraction: Float,
    val color: Color,
    val transactionCount: Int
)

data class DonutSliceItem(
    val id: String,
    val label: String,
    val amount: Long,
    val shareFraction: Float,
    val color: Color
)

data class ChartTrendPoint(
    val label: String,
    val amount: Long,
    val showTickLabel: Boolean
)

data class ChartTrendSeries(
    val points: List<ChartTrendPoint>,
    val totalAmount: Long,
    val averageAmount: Long,
    val maxAmount: Long
)

data class ChartDetailTxRow(
    val transaction: TransactionItem,
    val absAmount: Long,
    val shareFraction: Float
)

data class ChartSummaryBundle(
    val filteredTransactions: List<TransactionItem>,
    val totalAmount: Long,
    val categoryRows: List<CategoryChartRow>,
    val categoryDonutSlices: List<DonutSliceItem>,
    val subPeriodDonutSlices: List<DonutSliceItem>,
    val trendSeries: ChartTrendSeries
)

private val LightChartPalette = listOf(
    SakuDarkGreen,
    Color(0xFF0D9488),
    SakuAmber,
    SakuBlue,
    SakuPurple,
    SakuExpenseRed,
    Color(0xFF65A30D)
)

private val DarkChartPalette = listOf(
    SakuEmerald,
    Color(0xFF2DD4BF),
    Color(0xFFF59E0B),
    Color(0xFF60A5FA),
    Color(0xFFA78BFA),
    Color(0xFFF87171),
    SakuEmeraldLight
)

private val OthersSliceColor = Color(0xFF6B7280)

internal fun chartPaletteForTheme(isDark: Boolean): List<Color> =
    if (isDark) DarkChartPalette else LightChartPalette

/**
 * Generates expandable period tabs across `[loadedStartYear..currentYear]` sorted chronologically
 * from left (oldest) to right (active current period). Clicking the left `<` control prepends
 * an additional earlier year cleanly.
 */
fun buildChartPeriodTabs(
    granularity: ChartGranularity,
    loadedStartYear: Int,
    nowMillis: Long,
    chartsStrings: ChartsUiStrings,
    isEn: Boolean
): List<ChartPeriodTab> {
    if (granularity == ChartGranularity.CUSTOM) return emptyList()

    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val currentYear = nowCal.get(Calendar.YEAR)
    val currentMonth = nowCal.get(Calendar.MONTH) + 1
    val safeStartYear = loadedStartYear.coerceAtMost(currentYear)
    val monthNames = SakuDateUtils.monthShortNames(isEn)

    return when (granularity) {
        ChartGranularity.MONTH -> {
            val (prevYear, prevMonth) = SakuDateUtils.shiftMonth(currentYear, currentMonth, -1)
            val tabs = mutableListOf<ChartPeriodTab>()
            for (year in safeStartYear..currentYear) {
                val maxMonth = if (year == currentYear) currentMonth else 12
                for (month in 1..maxMonth) {
                    val (startMillis, endMillis) = SakuDateUtils.monthDateBoundsMillis(year, month)
                    val label = when {
                        year == currentYear && month == currentMonth -> chartsStrings.thisMonth
                        year == prevYear && month == prevMonth -> chartsStrings.lastMonth
                        else -> "${monthNames[month - 1]} $year"
                    }
                    tabs.add(
                        ChartPeriodTab(
                            id = "M_${year}_$month",
                            label = label,
                            startMillis = startMillis,
                            endMillis = endMillis,
                            granularity = ChartGranularity.MONTH,
                            year = year,
                            month1To12 = month
                        )
                    )
                }
            }
            tabs
        }

        ChartGranularity.WEEK -> {
            val jan1Cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, safeStartYear)
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                    add(Calendar.DAY_OF_MONTH, -1)
                }
            }
            val nowDayEnd = dayEndMillis(nowMillis)
            val rawWeeks = mutableListOf<Triple<Long, Long, Pair<Int, Int>>>()
            val cursor = jan1Cal.clone() as Calendar
            while (cursor.timeInMillis <= nowDayEnd) {
                val startMillis = cursor.timeInMillis
                val endCal = (cursor.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, 6)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                val anchorCal = (cursor.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, 3)
                }
                val anchorYear = anchorCal.get(Calendar.YEAR)
                val weekInYear = anchorCal.get(Calendar.WEEK_OF_YEAR)
                rawWeeks.add(Triple(startMillis, endCal.timeInMillis, anchorYear to weekInYear))
                cursor.add(Calendar.DAY_OF_MONTH, 7)
            }

            rawWeeks.mapIndexed { idx, (startMillis, endMillis, yearWeek) ->
                val (anchorYear, weekNum) = yearWeek
                val label = when (idx) {
                    rawWeeks.lastIndex -> chartsStrings.thisWeek
                    rawWeeks.lastIndex - 1 -> chartsStrings.lastWeek
                    else -> if (anchorYear == currentYear) {
                        "${chartsStrings.weekPrefix} $weekNum"
                    } else {
                        "${chartsStrings.weekPrefix} $weekNum $anchorYear"
                    }
                }
                val subtitle = "${SakuDateUtils.formatShortDayMonth(startMillis, isEn)} - ${SakuDateUtils.formatShortDayMonth(endMillis, isEn)}"
                ChartPeriodTab(
                    id = "W_${startMillis}",
                    label = label,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    granularity = ChartGranularity.WEEK,
                    year = anchorYear,
                    month1To12 = Calendar.getInstance().apply { timeInMillis = startMillis }.get(Calendar.MONTH) + 1,
                    subtitle = subtitle
                )
            }
        }

        ChartGranularity.YEAR -> {
            (safeStartYear..currentYear).map { year ->
                val (startMillis, endMillis) = SakuDateUtils.yearDateBoundsMillis(year)
                val label = when (year) {
                    currentYear -> chartsStrings.thisYear
                    currentYear - 1 -> chartsStrings.lastYear
                    else -> year.toString()
                }
                ChartPeriodTab(
                    id = "Y_$year",
                    label = label,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    granularity = ChartGranularity.YEAR,
                    year = year,
                    month1To12 = 1
                )
            }
        }

        ChartGranularity.CUSTOM -> emptyList()
    }
}

internal data class ResolvedCategoryIdentity(
    val key: String,
    val title: String,
    val categoryType: CategoryType,
    val iconRes: Int
)

internal fun resolveChartCategoryIdentity(
    tx: TransactionItem,
    isEn: Boolean
): ResolvedCategoryIdentity {
    val pocket = tx.pocketName.trim()
    if (pocket.isNotEmpty()) {
        return ResolvedCategoryIdentity(
            key = "POCKET:${pocket.lowercase(Locale.ROOT)}",
            title = pocket,
            categoryType = tx.categoryType,
            iconRes = iconForPocketOrCategory(pocket, tx.categoryType)
        )
    }
    if (!tx.isExpense) {
        val rawTitle = tx.title.trim()
        val label = if (rawTitle.isNotEmpty()) {
            rawTitle
        } else {
            SakuExcelExporter.categoryLabelForReport(CategoryType.INCOME, isExpense = false, isEn = isEn)
        }
        return ResolvedCategoryIdentity(
            key = "INC:${label.lowercase(Locale.ROOT)}",
            title = label,
            categoryType = CategoryType.INCOME,
            iconRes = SakuIcons.Income
        )
    }
    val catTitle = SakuExcelExporter.categoryLabelForReport(tx.categoryType, isExpense = true, isEn = isEn)
    return ResolvedCategoryIdentity(
        key = "CAT:${tx.categoryType.name}",
        title = catTitle,
        categoryType = tx.categoryType,
        iconRes = SakuIcons.forCategoryType(tx.categoryType)
    )
}

internal fun iconForPocketOrCategory(name: String, fallbackType: CategoryType): Int {
    val lower = name.lowercase(Locale.ROOT)
    return when {
        lower.contains("belanja") || lower.contains("pokok") || lower.contains("grocer") -> SakuIcons.Groceries
        lower.contains("makan") || lower.contains("kopi") || lower.contains("food") -> SakuIcons.Food
        lower.contains("transport") || lower.contains("bensin") || lower.contains("parkir") -> SakuIcons.Transport
        lower.contains("hiburan") || lower.contains("keinginan") || lower.contains("entertain") -> SakuIcons.Entertainment
        lower.contains("darurat") || lower.contains("kesehatan") || lower.contains("health") -> SakuIcons.Health
        lower.contains("tabungan") || lower.contains("invest") || lower.contains("saving") -> SakuIcons.Savings
        lower.contains("tagihan") || lower.contains("listrik") || lower.contains("bill") -> SakuIcons.Bills
        lower.contains("pendidik") || lower.contains("educat") -> SakuIcons.Education
        lower.contains("hadiah") || lower.contains("gift") -> SakuIcons.Gift
        else -> SakuIcons.forCategoryType(fallbackType)
    }
}

/**
 * Computes category rankings, donut slices, sub-period breakdown, and trend line series for [ChartsScreen].
 */
fun buildChartSummaryBundle(
    allTransactions: List<TransactionItem>,
    flowType: ChartFlowType,
    granularity: ChartGranularity,
    rangeStartMillis: Long,
    rangeEndMillis: Long,
    othersLabel: String,
    isEn: Boolean,
    isDark: Boolean
): ChartSummaryBundle {
    val normalizedStart = minOf(rangeStartMillis, rangeEndMillis)
    val normalizedEnd = maxOf(rangeStartMillis, rangeEndMillis)
    val wantExpense = flowType == ChartFlowType.EXPENSE
    val palette = chartPaletteForTheme(isDark)

    val filtered = allTransactions.filter { tx ->
        tx.isExpense == wantExpense && tx.timestampMillis in normalizedStart..normalizedEnd
    }

    val totalAmount = filtered.sumOf { abs(it.amount) }

    // 1. Group by category
    val grouped = linkedMapOf<String, MutableList<TransactionItem>>()
    val identityByKey = mutableMapOf<String, ResolvedCategoryIdentity>()
    filtered.forEach { tx ->
        val identity = resolveChartCategoryIdentity(tx, isEn)
        identityByKey[identity.key] = identity
        grouped.getOrPut(identity.key) { mutableListOf() }.add(tx)
    }

    val sortedEntries = grouped.entries
        .map { (key, txs) ->
            val amt = txs.sumOf { abs(it.amount) }
            Triple(key, txs, amt)
        }
        .sortedWith(compareByDescending<Triple<String, MutableList<TransactionItem>, Long>> { it.third }.thenBy { it.first })

    val categoryRows = sortedEntries.mapIndexed { index, (key, txs, amt) ->
        val id = identityByKey.getValue(key)
        val share = if (totalAmount > 0L) amt.toFloat() / totalAmount.toFloat() else 0f
        CategoryChartRow(
            categoryKey = key,
            title = id.title,
            categoryType = id.categoryType,
            iconRes = id.iconRes,
            amount = amt,
            shareFraction = share,
            color = palette[index % palette.size],
            transactionCount = txs.size
        )
    }

    // 2. Category Donut Slices (top 5 + Lainnya overflow bucket)
    val categoryDonutSlices = collapseTopDonutSlices(
        entries = categoryRows.map { Triple(it.categoryKey, it.title, it.amount) to it.color },
        totalAmount = totalAmount,
        othersLabel = othersLabel
    )

    // 3. Sub-period Donut Slices (Slide 2 in WEEK / MONTH / YEAR)
    val subPeriodDonutSlices = buildSubPeriodDonutSlices(
        filteredTransactions = filtered,
        granularity = granularity,
        rangeStartMillis = normalizedStart,
        totalAmount = totalAmount,
        othersLabel = othersLabel,
        isEn = isEn,
        palette = palette
    )

    // 4. Trend Line Series
    val trendSeries = buildTrendSeries(
        filteredTransactions = filtered,
        granularity = granularity,
        rangeStartMillis = normalizedStart,
        rangeEndMillis = normalizedEnd,
        isEn = isEn
    )

    return ChartSummaryBundle(
        filteredTransactions = filtered,
        totalAmount = totalAmount,
        categoryRows = categoryRows,
        categoryDonutSlices = categoryDonutSlices,
        subPeriodDonutSlices = subPeriodDonutSlices,
        trendSeries = trendSeries
    )
}

private fun collapseTopDonutSlices(
    entries: List<Pair<Triple<String, String, Long>, Color>>,
    totalAmount: Long,
    othersLabel: String
): List<DonutSliceItem> {
    if (entries.isEmpty() || totalAmount <= 0L) return emptyList()
    val maxDirect = 5
    val result = mutableListOf<DonutSliceItem>()
    entries.take(maxDirect).forEach { (meta, color) ->
        val (id, label, amt) = meta
        result.add(
            DonutSliceItem(
                id = id,
                label = label,
                amount = amt,
                shareFraction = amt.toFloat() / totalAmount.toFloat(),
                color = color
            )
        )
    }
    if (entries.size > maxDirect) {
        val othersAmount = entries.drop(maxDirect).sumOf { it.first.third }
        if (othersAmount > 0L) {
            result.add(
                DonutSliceItem(
                    id = "__OTHERS__",
                    label = othersLabel,
                    amount = othersAmount,
                    shareFraction = othersAmount.toFloat() / totalAmount.toFloat(),
                    color = OthersSliceColor
                )
            )
        }
    }
    return result
}

private fun buildSubPeriodDonutSlices(
    filteredTransactions: List<TransactionItem>,
    granularity: ChartGranularity,
    rangeStartMillis: Long,
    totalAmount: Long,
    othersLabel: String,
    isEn: Boolean,
    palette: List<Color>
): List<DonutSliceItem> {
    if (granularity == ChartGranularity.CUSTOM || filteredTransactions.isEmpty() || totalAmount <= 0L) {
        return emptyList()
    }

    val rawBuckets: List<Triple<String, String, Long>> = when (granularity) {
        ChartGranularity.YEAR -> {
            val monthNames = SakuDateUtils.monthShortNames(isEn)
            val byMonth = LongArray(12)
            filteredTransactions.forEach { tx ->
                val (_, month1To12) = SakuDateUtils.yearMonthOf(tx.timestampMillis)
                byMonth[(month1To12 - 1).coerceIn(0, 11)] += abs(tx.amount)
            }
            (0..11)
                .filter { byMonth[it] > 0L }
                .map { idx -> Triple("SUB_M_$idx", monthNames[idx], byMonth[idx]) }
                .sortedByDescending { it.third }
        }

        ChartGranularity.MONTH -> {
            val (year, month) = SakuDateUtils.yearMonthOf(rangeStartMillis)
            val weeks = SakuDateUtils.weeksInMonth(year, month, isEn)
            val monthNames = SakuDateUtils.monthShortNames(isEn)
            val weekSums = LongArray(weeks.size)
            filteredTransactions.forEach { tx ->
                val wIdx = weeks.indexOfFirst { tx.timestampMillis in it.startMillis..it.endMillis }
                if (wIdx >= 0) weekSums[wIdx] += abs(tx.amount)
            }
            weeks.mapIndexedNotNull { idx, win ->
                val amt = weekSums[idx]
                if (amt <= 0L) {
                    null
                } else {
                    val sCal = Calendar.getInstance().apply { timeInMillis = win.startMillis }
                    val eCal = Calendar.getInstance().apply { timeInMillis = win.endMillis }
                    val shortLabel = if (sCal.get(Calendar.MONTH) == eCal.get(Calendar.MONTH)) {
                        "${sCal.get(Calendar.DAY_OF_MONTH)}-${eCal.get(Calendar.DAY_OF_MONTH)} ${monthNames[eCal.get(Calendar.MONTH)]}"
                    } else {
                        "${sCal.get(Calendar.DAY_OF_MONTH)} ${monthNames[sCal.get(Calendar.MONTH)]}-${eCal.get(Calendar.DAY_OF_MONTH)} ${monthNames[eCal.get(Calendar.MONTH)]}"
                    }
                    Triple("SUB_W_$idx", shortLabel, amt)
                }
            }.sortedByDescending { it.third }
        }

        ChartGranularity.WEEK -> {
            val weekdays = SakuDateUtils.weekdayShortNamesMonStart(isEn)
            val byDay = LongArray(7)
            filteredTransactions.forEach { tx ->
                val dayIdx = SakuDateUtils.dayOfWeekMonToSunIndex(tx.timestampMillis).coerceIn(0, 6)
                byDay[dayIdx] += abs(tx.amount)
            }
            (0..6)
                .filter { byDay[it] > 0L }
                .map { idx -> Triple("SUB_D_$idx", weekdays[idx], byDay[idx]) }
                .sortedByDescending { it.third }
        }

        ChartGranularity.CUSTOM -> emptyList()
    }

    val colored = rawBuckets.mapIndexed { idx, bucket -> bucket to palette[idx % palette.size] }
    return collapseTopDonutSlices(colored, totalAmount = totalAmount, othersLabel = othersLabel)
}

/** Builds trend points, total, and period average over the given `[rangeStartMillis..rangeEndMillis]`. */
fun buildTrendSeries(
    filteredTransactions: List<TransactionItem>,
    granularity: ChartGranularity,
    rangeStartMillis: Long,
    rangeEndMillis: Long,
    isEn: Boolean
): ChartTrendSeries {
    val startMillis = minOf(rangeStartMillis, rangeEndMillis)
    val endMillis = maxOf(rangeStartMillis, rangeEndMillis)
    val totalAmount = filteredTransactions.sumOf { abs(it.amount) }

    val points: List<ChartTrendPoint>
    val averageDivisor: Int

    when (granularity) {
        ChartGranularity.YEAR -> {
            val monthNames = SakuDateUtils.monthShortNames(isEn)
            val buckets = LongArray(12)
            filteredTransactions.forEach { tx ->
                val (_, month1To12) = SakuDateUtils.yearMonthOf(tx.timestampMillis)
                buckets[(month1To12 - 1).coerceIn(0, 11)] += abs(tx.amount)
            }
            points = (0..11).map { idx ->
                ChartTrendPoint(
                    label = monthNames[idx],
                    amount = buckets[idx],
                    showTickLabel = idx % 2 == 0 || idx == 11
                )
            }
            averageDivisor = 12
        }

        ChartGranularity.MONTH -> {
            val (year, month) = SakuDateUtils.yearMonthOf(startMillis)
            val dayCount = SakuDateUtils.daysInMonth(year, month).coerceAtLeast(1)
            val buckets = LongArray(dayCount)
            filteredTransactions.forEach { tx ->
                val day = SakuDateUtils.dayOfMonthOf(tx.timestampMillis)
                buckets[(day - 1).coerceIn(0, dayCount - 1)] += abs(tx.amount)
            }
            points = (0 until dayCount).map { idx ->
                val dayNum = idx + 1
                val showTick = dayNum == 1 || dayNum == 8 || dayNum == 15 || dayNum == 22 || dayNum == dayCount
                ChartTrendPoint(
                    label = dayNum.toString(),
                    amount = buckets[idx],
                    showTickLabel = showTick
                )
            }
            averageDivisor = dayCount
        }

        ChartGranularity.WEEK -> {
            val weekdays = SakuDateUtils.weekdayShortNamesMonStart(isEn)
            val buckets = LongArray(7)
            filteredTransactions.forEach { tx ->
                val dayIdx = SakuDateUtils.dayOfWeekMonToSunIndex(tx.timestampMillis).coerceIn(0, 6)
                buckets[dayIdx] += abs(tx.amount)
            }
            points = (0..6).map { idx ->
                ChartTrendPoint(
                    label = weekdays[idx],
                    amount = buckets[idx],
                    showTickLabel = true
                )
            }
            averageDivisor = 7
        }

        ChartGranularity.CUSTOM -> {
            val days = SakuDateUtils.daysBetweenInclusive(startMillis, endMillis).coerceAtLeast(1)
            if (days <= 31) {
                val buckets = LongArray(days)
                val startDayUtc = SakuDateUtils.localMillisToUtcPickerMillis(startMillis)
                filteredTransactions.forEach { tx ->
                    val txDayUtc = SakuDateUtils.localMillisToUtcPickerMillis(tx.timestampMillis)
                    val offset = ((txDayUtc - startDayUtc) / 86_400_000L).toInt().coerceIn(0, days - 1)
                    buckets[offset] += abs(tx.amount)
                }
                val cal = Calendar.getInstance()
                val tickStep = (days / 4).coerceAtLeast(1)
                points = (0 until days).map { offset ->
                    cal.timeInMillis = startMillis
                    cal.add(Calendar.DAY_OF_MONTH, offset)
                    val lbl = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
                    ChartTrendPoint(
                        label = lbl,
                        amount = buckets[offset],
                        showTickLabel = offset == 0 || offset == days - 1 || (offset % tickStep == 0 && days - 1 - offset >= 2)
                    )
                }
                averageDivisor = days
            } else {
                // Aggregate into ~12 even segments across the custom date window
                val segmentCount = 12
                val buckets = LongArray(segmentCount)
                val span = (endMillis - startMillis).coerceAtLeast(1L)
                filteredTransactions.forEach { tx ->
                    val ratio = ((tx.timestampMillis - startMillis).toDouble() / span.toDouble()).coerceIn(0.0, 0.9999)
                    val idx = (ratio * segmentCount).toInt().coerceIn(0, segmentCount - 1)
                    buckets[idx] += abs(tx.amount)
                }
                val cal = Calendar.getInstance()
                val monthNames = SakuDateUtils.monthShortNames(isEn)
                points = (0 until segmentCount).map { idx ->
                    val segMillis = startMillis + (span * idx) / segmentCount
                    cal.timeInMillis = segMillis
                    val lbl = "${cal.get(Calendar.DAY_OF_MONTH)} ${monthNames[cal.get(Calendar.MONTH)]}"
                    ChartTrendPoint(
                        label = lbl,
                        amount = buckets[idx],
                        showTickLabel = idx == 0 || idx == segmentCount / 2 || idx == segmentCount - 1
                    )
                }
                averageDivisor = days
            }
        }
    }

    val averageAmount = if (averageDivisor > 0) {
        (totalAmount.toDouble() / averageDivisor.toDouble()).roundToLong()
    } else {
        0L
    }
    val maxAmount = points.maxOfOrNull { it.amount } ?: 0L

    return ChartTrendSeries(
        points = points,
        totalAmount = totalAmount,
        averageAmount = averageAmount,
        maxAmount = maxAmount
    )
}

/** Filters transactions for a specific category key and sorts them by amount or date. */
fun buildCategoryDetailData(
    allTransactions: List<TransactionItem>,
    categoryKey: String,
    isExpense: Boolean,
    rangeStartMillis: Long,
    rangeEndMillis: Long,
    sortMode: ChartDetailSortMode,
    isEn: Boolean
): Pair<List<ChartDetailTxRow>, ChartTrendSeries> {
    val startMillis = minOf(rangeStartMillis, rangeEndMillis)
    val endMillis = maxOf(rangeStartMillis, rangeEndMillis)

    val matching = allTransactions.filter { tx ->
        tx.isExpense == isExpense &&
            tx.timestampMillis in startMillis..endMillis &&
            resolveChartCategoryIdentity(tx, isEn).key == categoryKey
    }

    val totalAmount = matching.sumOf { abs(it.amount) }
    val sorted = when (sortMode) {
        ChartDetailSortMode.AMOUNT -> matching.sortedWith(
            compareByDescending<TransactionItem> { abs(it.amount) }.thenByDescending { it.timestampMillis }
        )
        ChartDetailSortMode.DATE -> matching.sortedWith(
            compareByDescending<TransactionItem> { it.timestampMillis }.thenByDescending { abs(it.amount) }
        )
    }

    val rows = sorted.map { tx ->
        val amt = abs(tx.amount)
        ChartDetailTxRow(
            transaction = tx,
            absAmount = amt,
            shareFraction = if (totalAmount > 0L) amt.toFloat() / totalAmount.toFloat() else 0f
        )
    }

    val daySpan = SakuDateUtils.daysBetweenInclusive(startMillis, endMillis)
    val inferredGranularity = when {
        daySpan >= 360 -> ChartGranularity.YEAR
        daySpan == 7 -> ChartGranularity.WEEK
        daySpan in 28..31 && isWholeCalendarMonth(startMillis, endMillis) -> ChartGranularity.MONTH
        else -> ChartGranularity.CUSTOM
    }

    val trend = buildTrendSeries(
        filteredTransactions = matching,
        granularity = inferredGranularity,
        rangeStartMillis = startMillis,
        rangeEndMillis = endMillis,
        isEn = isEn
    )

    return rows to trend
}

private fun isWholeCalendarMonth(startMillis: Long, endMillis: Long): Boolean {
    val (y, m) = SakuDateUtils.yearMonthOf(startMillis)
    val (ey, em) = SakuDateUtils.yearMonthOf(endMillis)
    if (y != ey || m != em) return false
    val (ms, me) = SakuDateUtils.monthDateBoundsMillis(y, m)
    return abs(startMillis - ms) < 1_000L && abs(endMillis - me) < 1_000L
}

fun formatCompactAxisAmount(amount: Long): String {
    val absAmt = abs(amount)
    return when {
        absAmt >= 1_000_000_000L -> {
            val v = absAmt / 1_000_000_000.0
            if (v % 1.0 == 0.0) "${v.toInt()}M" else String.format(Locale.US, "%.1fM", v)
        }
        absAmt >= 1_000_000L -> {
            val v = absAmt / 1_000_000.0
            if (v % 1.0 == 0.0) "${v.toInt()}Jt" else String.format(Locale.US, "%.1fJt", v)
        }
        absAmt >= 1_000L -> {
            val v = absAmt / 1_000.0
            if (v % 1.0 == 0.0) "${v.toInt()}rb" else String.format(Locale.US, "%.1frb", v)
        }
        else -> absAmt.toString()
    }
}

fun dayStartMillis(millis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun dayEndMillis(millis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}
