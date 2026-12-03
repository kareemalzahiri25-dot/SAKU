package com.saku.app.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.CategoryChartDetail
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.chartsUi
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun ChartsScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onCategoryClick: (CategoryChartDetail) -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    referenceNowMillis: Long = remember { System.currentTimeMillis() },
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val chartsStrings = strings.chartsUi
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    val resolvedRepository = remember(dataRepository, context, isPreview) {
        if (isPreview) dataRepository
        else if (dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }

    val allTransactions by resolvedRepository.allTransactions.collectAsState()

    val currentCal = remember(referenceNowMillis) {
        Calendar.getInstance().apply { timeInMillis = referenceNowMillis }
    }
    val currentYear = remember(currentCal) { currentCal.get(Calendar.YEAR) }
    val currentMonth = remember(currentCal) { currentCal.get(Calendar.MONTH) + 1 }

    var flowType by rememberSaveable { mutableStateOf(ChartFlowType.EXPENSE) }
    var granularity by rememberSaveable { mutableStateOf(ChartGranularity.MONTH) }
    var lastNonCustomGranularity by rememberSaveable { mutableStateOf(ChartGranularity.MONTH) }
    var loadedStartYear by rememberSaveable { mutableIntStateOf(currentYear) }

    val defaultMonthBounds = remember(currentYear, currentMonth) {
        SakuDateUtils.monthDateBoundsMillis(currentYear, currentMonth)
    }
    var customStartMillis by rememberSaveable { mutableLongStateOf(defaultMonthBounds.first) }
    var customEndMillis by rememberSaveable { mutableLongStateOf(defaultMonthBounds.second) }
    var showCustomPeriodDialog by remember { mutableStateOf(false) }

    val periodTabs = remember(granularity, loadedStartYear, referenceNowMillis, chartsStrings, isEn) {
        buildChartPeriodTabs(
            granularity = granularity,
            loadedStartYear = loadedStartYear,
            nowMillis = referenceNowMillis,
            chartsStrings = chartsStrings,
            isEn = isEn
        )
    }

    var selectedTabId by rememberSaveable { mutableStateOf("") }
    val activeTab = remember(periodTabs, selectedTabId) {
        periodTabs.find { it.id == selectedTabId } ?: periodTabs.lastOrNull()
    }

    val tabListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Reset default selection to rightmost ("Bulan ini" / "Minggu ini" / "Tahun ini") when switching granularity
    LaunchedEffect(granularity) {
        if (granularity != ChartGranularity.CUSTOM && periodTabs.isNotEmpty()) {
            selectedTabId = periodTabs.last().id
            tabListState.scrollToItem(periodTabs.lastIndex)
        }
    }

    // Keep rightmost tab visible on initial composition
    LaunchedEffect(periodTabs.size) {
        if (granularity != ChartGranularity.CUSTOM && periodTabs.isNotEmpty() && selectedTabId.isEmpty()) {
            selectedTabId = periodTabs.last().id
            tabListState.scrollToItem(periodTabs.lastIndex)
        }
    }

    val rangeStartMillis = if (granularity == ChartGranularity.CUSTOM) {
        customStartMillis
    } else {
        activeTab?.startMillis ?: defaultMonthBounds.first
    }
    val rangeEndMillis = if (granularity == ChartGranularity.CUSTOM) {
        customEndMillis
    } else {
        activeTab?.endMillis ?: defaultMonthBounds.second
    }

    val summary = remember(
        allTransactions,
        flowType,
        granularity,
        rangeStartMillis,
        rangeEndMillis,
        chartsStrings.othersCategory,
        isEn,
        sakuColors.isDark
    ) {
        buildChartSummaryBundle(
            allTransactions = allTransactions,
            flowType = flowType,
            granularity = granularity,
            rangeStartMillis = rangeStartMillis,
            rangeEndMillis = rangeEndMillis,
            othersLabel = chartsStrings.othersCategory,
            isEn = isEn,
            isDark = sakuColors.isDark
        )
    }

    val customRangeLabel = remember(customStartMillis, customEndMillis, isEn) {
        "${SakuDateUtils.formatShortDateWithYear(customStartMillis, isEn)} ~ ${
            SakuDateUtils.formatShortDateWithYear(customEndMillis, isEn)
        }"
    }

    val isCustomMode = granularity == ChartGranularity.CUSTOM

    val onSelectGranularity: (ChartGranularity) -> Unit = { chosen ->
        if (chosen == ChartGranularity.CUSTOM) {
            showCustomPeriodDialog = true
        } else {
            lastNonCustomGranularity = chosen
            granularity = chosen
            if (chosen == ChartGranularity.YEAR && loadedStartYear > currentYear - 2) {
                loadedStartYear = currentYear - 2
            }
            selectedTabId = ""
        }
    }

    val onPrependYear: () -> Unit = {
        val prevCount = periodTabs.size
        val nextStartYear = loadedStartYear - 1
        loadedStartYear = nextStartYear
        val addedCount = when (granularity) {
            ChartGranularity.MONTH -> 12
            ChartGranularity.YEAR -> 1
            ChartGranularity.WEEK -> 52
            ChartGranularity.CUSTOM -> 0
        }
        if (addedCount > 0 && prevCount > 0) {
            coroutineScope.launch {
                // Keep newly prepended tabs visible at index 0 so user sees the earlier year immediately
                tabListState.animateScrollToItem(0)
            }
        }
    }

    val contentBody: @Composable (PaddingValues, androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp) -> Unit =
        { innerPadding, maxContentWidth, hPad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(sakuColors.background)
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                ChartsTopHeader(
                    topInset = innerPadding.calculateTopPadding(),
                    maxContentWidth = maxContentWidth,
                    horizontalPadding = hPad,
                    flowType = flowType,
                    onFlowTypeChange = { flowType = it },
                    expenseLabel = strings.expense,
                    incomeLabel = strings.income,
                    isCustomMode = isCustomMode,
                    customRangeLabel = customRangeLabel,
                    granularity = granularity,
                    chartsStrings = chartsStrings,
                    onGranularitySelected = onSelectGranularity,
                    onBackFromCustom = {
                        granularity = lastNonCustomGranularity
                    },
                    onCustomRangeClick = { showCustomPeriodDialog = true },
                    backContentDescription = strings.back
                )

                if (!isCustomMode && periodTabs.isNotEmpty()) {
                    ChartPeriodTabStrip(
                        tabs = periodTabs,
                        selectedTabId = activeTab?.id ?: "",
                        listState = tabListState,
                        maxContentWidth = maxContentWidth,
                        loadPreviousYearDesc = chartsStrings.loadPreviousYearDesc,
                        onPrependPreviousYear = onPrependYear,
                        onSelectTab = { selectedTabId = it.id }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (summary.categoryRows.isEmpty()) {
                        item(key = "charts_empty_state") {
                            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                                ChartEmptyStateCard(message = chartsStrings.noRecords)
                            }
                        }
                    } else {
                        // Kartu Grafik Utama (Donut breakdown per kategori)
                        item(key = "charts_main_donut") {
                            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                                ChartDonutSlideCard(
                                    title = "",
                                    totalAmount = summary.totalAmount,
                                    slices = summary.categoryDonutSlices,
                                    showAmountInLegend = false,
                                    totalLabel = chartsStrings.totalPrefix
                                )
                            }
                        }

                        // Daftar Peringkat Kategori Terpadu
                        item(key = "charts_category_list") {
                            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(sakuColors.surface)
                                        .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
                                ) {
                                    summary.categoryRows.forEachIndexed { index, row ->
                                        CategoryChartRankingRow(row = row)
                                        if (index < summary.categoryRows.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 68.dp, end = 16.dp)
                                                    .height(1.dp)
                                                    .background(sakuColors.divider)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    SakuAdaptiveMainScaffold(
        selectedTab = 1,
        onTabSelected = { tab ->
            when (tab) {
                0 -> onNavigateToHome()
                1 -> { /* already on Grafik */ }
                2 -> onNavigateToReports()
                3 -> onNavigateToProfile()
            }
        },
        onFabClick = onNavigateToAdd,
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp
        contentBody(innerPadding, maxContentWidth, hPad)
    }

    if (showCustomPeriodDialog) {
        ChartPeriodRangeDialog(
            initialStartMillis = rangeStartMillis,
            initialEndMillis = rangeEndMillis,
            chartsStrings = chartsStrings,
            isEn = isEn,
            onDismiss = { showCustomPeriodDialog = false },
            onConfirm = { newStart, newEnd ->
                customStartMillis = newStart
                customEndMillis = newEnd
                granularity = ChartGranularity.CUSTOM
                showCustomPeriodDialog = false
            }
        )
    }
}

@Composable
private fun CategoryChartRankingRow(
    row: CategoryChartRow
) {
    val sakuColors = LocalSakuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(row.color.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = row.iconRes),
                contentDescription = null,
                tint = row.color,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = row.title,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formatLedgerAmount(row.amount),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    style = ChartsTabularStyle,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(sakuColors.trackBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(row.shareFraction.coerceIn(0.02f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(row.color)
                    )
                }
                Text(
                    text = formatSharePercentage(row.shareFraction),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary,
                    style = ChartsTabularStyle,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = 40.dp)
                )
            }
        }
    }
}

@Preview(name = "Charts Screen", showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun PreviewChartsScreen() {
    SAKUTheme {
        ChartsScreen(dataRepository = DefaultDataRepository())
    }
}
