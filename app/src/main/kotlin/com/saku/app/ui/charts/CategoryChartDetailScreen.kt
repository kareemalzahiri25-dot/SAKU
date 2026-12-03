package com.saku.app.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.CategoryChartDetail
import com.saku.app.TransactionDetail
import com.saku.app.data.CategoryType
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.chartsUi
import com.saku.app.data.toDetail
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.SakuDateUtils

@Composable
fun CategoryChartDetailScreen(
    route: CategoryChartDetail,
    onNavigateBack: () -> Unit = {},
    onTransactionClick: (TransactionDetail) -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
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

    var rangeStartMillis by rememberSaveable { mutableLongStateOf(route.rangeStartMillis) }
    var rangeEndMillis by rememberSaveable { mutableLongStateOf(route.rangeEndMillis) }
    var sortMode by rememberSaveable { mutableStateOf(ChartDetailSortMode.AMOUNT) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    val (detailRows, trendSeries) = remember(
        allTransactions,
        route.categoryKey,
        route.isExpense,
        rangeStartMillis,
        rangeEndMillis,
        sortMode,
        isEn
    ) {
        buildCategoryDetailData(
            allTransactions = allTransactions,
            categoryKey = route.categoryKey,
            isExpense = route.isExpense,
            rangeStartMillis = rangeStartMillis,
            rangeEndMillis = rangeEndMillis,
            sortMode = sortMode,
            isEn = isEn
        )
    }

    val headerRangeLabel = remember(rangeStartMillis, rangeEndMillis, isEn) {
        "${SakuDateUtils.formatShortDateWithYear(rangeStartMillis, isEn)} ~ ${
            SakuDateUtils.formatShortDateWithYear(rangeEndMillis, isEn)
        }"
    }

    val accentColor = if (sakuColors.isDark) SakuEmerald else SakuDarkGreen
    val flowAccentColor = if (route.isExpense) SakuExpenseRed else accentColor

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 900.dp else 680.dp
        val headerBg = chartsHeaderBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(sakuColors.background)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Top bar with Back arrow, Category Title, and Date Range chip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(top = innerPadding.calculateTopPadding())
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = strings.back,
                                    onClick = onNavigateBack
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Back),
                                contentDescription = strings.back,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = route.categoryTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(role = Role.Button) { showDateRangeDialog = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Calendar),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = headerRangeLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            style = ChartsTabularStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "detail_trend_card") {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        ChartTrendLineCard(
                            trendSeries = trendSeries,
                            totalPrefix = chartsStrings.totalPrefix,
                            averagePrefix = chartsStrings.averagePrefix,
                            lineColor = accentColor
                        )
                    }
                }

                item(key = "detail_sort_controls") {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (route.isExpense) strings.expense else strings.income,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.title
                                )
                                Text(
                                    text = if (isEn) "${detailRows.size} entries" else "${detailRows.size} catatan",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = sakuColors.textSecondary,
                                    style = ChartsTabularStyle
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(sakuColors.surface)
                                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SortModeButton(
                                    label = chartsStrings.sortByAmount,
                                    selected = sortMode == ChartDetailSortMode.AMOUNT,
                                    activeColor = accentColor,
                                    onClick = { sortMode = ChartDetailSortMode.AMOUNT },
                                    modifier = Modifier.weight(1f)
                                )
                                SortModeButton(
                                    label = chartsStrings.sortByDate,
                                    selected = sortMode == ChartDetailSortMode.DATE,
                                    activeColor = accentColor,
                                    onClick = { sortMode = ChartDetailSortMode.DATE },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (detailRows.isEmpty()) {
                    item(key = "detail_empty_state") {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            ChartEmptyStateCard(message = chartsStrings.noRecords)
                        }
                    }
                } else {
                    items(
                        items = detailRows,
                        key = { row -> row.transaction.id }
                    ) { row ->
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            CategoryDetailTxRowCard(
                                row = row,
                                accentColor = flowAccentColor,
                                barColor = accentColor,
                                isEn = isEn,
                                onClick = { onTransactionClick(row.transaction.toDetail()) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDateRangeDialog) {
        ChartPeriodRangeDialog(
            initialStartMillis = rangeStartMillis,
            initialEndMillis = rangeEndMillis,
            chartsStrings = chartsStrings,
            isEn = isEn,
            onDismiss = { showDateRangeDialog = false },
            onConfirm = { newStart, newEnd ->
                rangeStartMillis = newStart
                rangeEndMillis = newEnd
                showDateRangeDialog = false
            }
        )
    }
}

@Composable
private fun SortModeButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else sakuColors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryDetailTxRowCard(
    row: ChartDetailTxRow,
    accentColor: Color,
    barColor: Color,
    isEn: Boolean,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val tx = row.transaction
    val iconRes = iconForPocketOrCategory(tx.pocketName, tx.categoryType)
    val dateLabel = remember(tx.timestampMillis, tx.dateText, isEn) {
        if (tx.timestampMillis > 0L) {
            SakuDateUtils.formatTimestamp(tx.timestampMillis, isEn)
        } else {
            tx.dateText
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(barColor.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = barColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tx.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatLedgerAmount(row.absAmount),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    style = ChartsTabularStyle,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(sakuColors.trackBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(row.shareFraction.coerceIn(0.02f, 1f))
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor)
                    )
                }
                Text(
                    text = formatSharePercentage(row.shareFraction),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary,
                    style = ChartsTabularStyle,
                    maxLines = 1
                )
            }

            Text(
                text = dateLabel,
                fontSize = 11.sp,
                color = sakuColors.textMuted,
                style = ChartsTabularStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(name = "Category Chart Detail", showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun PreviewCategoryChartDetailScreen() {
    SAKUTheme {
        CategoryChartDetailScreen(
            route = CategoryChartDetail(
                categoryKey = "CAT:${CategoryType.FOOD.name}",
                categoryTitle = "Makan & Minum",
                isExpense = true,
                rangeStartMillis = 0L,
                rangeEndMillis = System.currentTimeMillis()
            ),
            dataRepository = DefaultDataRepository()
        )
    }
}
