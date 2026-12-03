package com.saku.app.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.saku.app.data.localization.ChartsUiStrings
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.SakuDateUtils
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

internal val ChartsTabularStyle = TextStyle(fontFeatureSettings = "tnum")

@Composable
internal fun chartsHeaderBackground(): Color {
    val sakuColors = LocalSakuColors.current
    return if (sakuColors.isDark) Color(0xFF0F241C) else SakuDarkGreen
}

private data class ChartsMainHeaderColors(
    val background: Color,
    val bottomBorder: Color,
    val segmentBorder: Color,
    val activeBg: Color,
    val activeText: Color,
    val inactiveText: Color,
    val chipSurface: Color,
    val activeAccent: Color
)

@Composable
private fun rememberChartsMainHeaderColors(): ChartsMainHeaderColors {
    val isDark = LocalSakuColors.current.isDark
    return if (isDark) {
        ChartsMainHeaderColors(
            background = Color(0xFF16382C),
            bottomBorder = Color(0xFF234D3E),
            segmentBorder = SakuEmeraldLight,
            activeBg = SakuEmeraldLight,
            activeText = Color(0xFF0F241C),
            inactiveText = Color(0xFFE2EFE9),
            chipSurface = Color(0xFF204839),
            activeAccent = SakuEmerald
        )
    } else {
        ChartsMainHeaderColors(
            background = Color(0xFFDCF0E6),
            bottomBorder = Color(0xFFC5E0D2),
            segmentBorder = SakuDarkGreen,
            activeBg = SakuDarkGreen,
            activeText = Color.White,
            inactiveText = SakuDarkGreen,
            chipSurface = Color(0xFFEBF7F1),
            activeAccent = SakuDarkGreen
        )
    }
}

/**
 * Header halaman Grafik Utama yang selaras dengan identitas mint/forest SAKU:
 * - Segmented control `Pengeluaran | Pemasukan` tepat di tengah
 * - Ikon kalender kanan untuk memilih granularitas (`Pekan`, `Bulan`, `Tahun`, `Periode`)
 * - Bar rentang kustom (`customRangeLabel ▾` + tombol reset `✕`) saat mode Periode aktif
 */
@Composable
fun ChartsTopHeader(
    topInset: Dp,
    maxContentWidth: Dp,
    horizontalPadding: Dp,
    flowType: ChartFlowType,
    onFlowTypeChange: (ChartFlowType) -> Unit,
    expenseLabel: String,
    incomeLabel: String,
    isCustomMode: Boolean,
    customRangeLabel: String,
    granularity: ChartGranularity,
    chartsStrings: ChartsUiStrings,
    onGranularitySelected: (ChartGranularity) -> Unit,
    onBackFromCustom: () -> Unit,
    onCustomRangeClick: () -> Unit,
    backContentDescription: String,
    modifier: Modifier = Modifier
) {
    val headerColors = rememberChartsMainHeaderColors()
    val sakuColors = LocalSakuColors.current
    var showMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerColors.background)
            .padding(top = topInset)
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(modifier = Modifier.size(44.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CompactFlowSegmentedPill(
                        flowType = flowType,
                        expenseLabel = expenseLabel,
                        incomeLabel = incomeLabel,
                        onFlowTypeChange = onFlowTypeChange,
                        borderColor = headerColors.segmentBorder,
                        activeBg = headerColors.activeBg,
                        activeText = headerColors.activeText,
                        inactiveText = headerColors.inactiveText,
                        modifier = Modifier
                            .widthIn(min = 196.dp, max = 236.dp)
                            .fillMaxWidth()
                    )
                }

                if (!isCustomMode) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.DropdownList) { showMenu = true }
                                .semantics { contentDescription = chartsStrings.selectGranularityDesc },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Calendar),
                                contentDescription = chartsStrings.selectGranularityDesc,
                                tint = headerColors.inactiveText,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            listOf(
                                ChartGranularity.WEEK to chartsStrings.granularityWeek,
                                ChartGranularity.MONTH to chartsStrings.granularityMonth,
                                ChartGranularity.YEAR to chartsStrings.granularityYear,
                                ChartGranularity.CUSTOM to chartsStrings.granularityPeriod
                            ).forEach { (itemGranularity, label) ->
                                val isCurrent = granularity == itemGranularity
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) headerColors.activeAccent else sakuColors.title
                                        )
                                    },
                                    trailingIcon = if (isCurrent) {
                                        {
                                            Icon(
                                                painter = painterResource(id = SakuIcons.Check),
                                                contentDescription = null,
                                                tint = headerColors.activeAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        showMenu = false
                                        onGranularitySelected(itemGranularity)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }

            if (isCustomMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(headerColors.chipSurface)
                            .border(
                                width = 1.dp,
                                color = headerColors.segmentBorder.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable(role = Role.Button, onClick = onCustomRangeClick)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Calendar),
                            contentDescription = null,
                            tint = headerColors.inactiveText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = customRangeLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = headerColors.inactiveText,
                            style = ChartsTabularStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = headerColors.inactiveText,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = backContentDescription,
                                onClick = onBackFromCustom
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Close),
                            contentDescription = backContentDescription,
                            tint = headerColors.inactiveText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(headerColors.bottomBorder)
        )
    }
}

/**
 * Dual-option flow selector (`Pengeluaran | Pemasukan`) seragam dengan segmented control `ReportsHeader`.
 */
@Composable
fun CompactFlowSegmentedPill(
    flowType: ChartFlowType,
    expenseLabel: String,
    incomeLabel: String,
    onFlowTypeChange: (ChartFlowType) -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = SakuDarkGreen,
    activeBg: Color = SakuDarkGreen,
    activeText: Color = Color.White,
    inactiveText: Color = SakuDarkGreen
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowSegmentChip(
            label = expenseLabel,
            selected = flowType == ChartFlowType.EXPENSE,
            isStart = true,
            borderColor = borderColor,
            activeBg = activeBg,
            activeText = activeText,
            inactiveText = inactiveText,
            onClick = { onFlowTypeChange(ChartFlowType.EXPENSE) },
            modifier = Modifier.weight(1f)
        )
        FlowSegmentChip(
            label = incomeLabel,
            selected = flowType == ChartFlowType.INCOME,
            isStart = false,
            borderColor = borderColor,
            activeBg = activeBg,
            activeText = activeText,
            inactiveText = inactiveText,
            onClick = { onFlowTypeChange(ChartFlowType.INCOME) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FlowSegmentChip(
    label: String,
    selected: Boolean,
    isStart: Boolean,
    borderColor: Color,
    activeBg: Color,
    activeText: Color,
    inactiveText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val segmentShape = if (isStart) {
        RoundedCornerShape(topStart = 9.dp, bottomStart = 9.dp)
    } else {
        RoundedCornerShape(topEnd = 9.dp, bottomEnd = 9.dp)
    }

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 34.dp)
                .clip(segmentShape)
                .background(if (selected) activeBg else Color.Transparent)
                .border(1.dp, borderColor, segmentShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) activeText else inactiveText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Horizontally scrollable period strip (direct swipe, zero scrollbar UI) with `<` year-prepend trigger
 * at the left edge and optional 2-line subtitle (e.g. week date range).
 */
@Composable
fun ChartPeriodTabStrip(
    tabs: List<ChartPeriodTab>,
    selectedTabId: String,
    listState: LazyListState,
    maxContentWidth: Dp,
    loadPreviousYearDesc: String,
    onPrependPreviousYear: () -> Unit,
    onSelectTab: (ChartPeriodTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val activeAccent = if (sakuColors.isDark) SakuEmerald else SakuDarkGreen

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(sakuColors.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Far-left `<` button to prepend an earlier year of tabs
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 52.dp)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = loadPreviousYearDesc,
                            onClick = onPrependPreviousYear
                        )
                        .semantics { contentDescription = loadPreviousYearDesc },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.ChevronLeft),
                        contentDescription = loadPreviousYearDesc,
                        tint = sakuColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(sakuColors.border)
                )

                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(tabs, key = { _, item -> item.id }) { _, tab ->
                        val isSelected = tab.id == selectedTabId
                        val showSubtitle = isSelected && tab.subtitle.isNotBlank()
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clickable(role = Role.Tab) { onSelectTab(tab) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) activeAccent else sakuColors.textSecondary,
                                    style = ChartsTabularStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (showSubtitle) {
                                    Text(
                                        text = tab.subtitle,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = sakuColors.textMuted,
                                        style = ChartsTabularStyle,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .width(36.dp)
                                        .height(2.5.dp)
                                        .background(activeAccent, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(sakuColors.border)
            )
        }
    }
}

/**
 * Donut chart card utama (`ChartDonutSlideCard`) dengan legend ring + micro proportion bar dan fokus irisan interaktif.
 */
@Composable
fun ChartDonutSlideCard(
    title: String = "",
    totalAmount: Long,
    slices: List<DonutSliceItem>,
    showAmountInLegend: Boolean,
    totalLabel: String,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    var focusedSliceId by remember(slices) { mutableStateOf<String?>(null) }
    val focusedSlice = remember(slices, focusedSliceId) {
        slices.find { it.id == focusedSliceId }
    }
    val holeBackground = if (sakuColors.isDark) Color(0xFF111E18) else Color(0xFFFAFAF7)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (title.isNotBlank()) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 18.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = sakuColors.trackBg,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )

                    if (slices.isNotEmpty() && totalAmount > 0L) {
                        val gapAngle = if (slices.size > 1) 2.4f else 0f
                        var currentStart = -90f
                        slices.forEach { slice ->
                            val rawSweep = (slice.shareFraction * 360f).coerceAtLeast(1.5f)
                            val sweep = (rawSweep - gapAngle).coerceAtLeast(1.2f)
                            val isFocused = focusedSlice?.id == slice.id
                            val isDimmed = focusedSlice != null && !isFocused
                            val sliceStroke = if (isFocused) strokePx + 2.dp.toPx() else strokePx
                            val sliceInset = sliceStroke / 2f
                            drawArc(
                                color = slice.color.copy(alpha = if (isDimmed) 0.28f else 1f),
                                startAngle = currentStart,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(sliceInset, sliceInset),
                                size = Size(size.width - sliceStroke, size.height - sliceStroke),
                                style = Stroke(width = sliceStroke, cap = StrokeCap.Butt)
                            )
                            currentStart += rawSweep
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(holeBackground)
                        .clickable(
                            enabled = focusedSlice != null,
                            role = Role.Button
                        ) { focusedSliceId = null }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = focusedSlice?.label ?: totalLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = sakuColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    AutoFitSingleLineText(
                        text = formatLedgerAmount(focusedSlice?.amount ?: totalAmount),
                        color = sakuColors.title,
                        maxFontSize = 12.sp,
                        minFontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slices.forEach { slice ->
                    val isFocused = focusedSlice?.id == slice.id
                    val isDimmed = focusedSlice != null && !isFocused
                    val itemAlpha = if (isDimmed) 0.40f else 1f

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isFocused) slice.color.copy(alpha = 0.09f) else Color.Transparent)
                            .clickable(role = Role.Button) {
                                focusedSliceId = if (isFocused) null else slice.id
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .border(
                                        width = 2.5.dp,
                                        color = slice.color.copy(alpha = itemAlpha),
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = slice.label,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                                color = sakuColors.title.copy(alpha = itemAlpha),
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            val rightText = if (showAmountInLegend) {
                                formatLedgerAmount(slice.amount)
                            } else {
                                formatSharePercentage(slice.shareFraction)
                            }
                            Text(
                                text = rightText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textSecondary.copy(alpha = itemAlpha),
                                style = ChartsTabularStyle,
                                textAlign = TextAlign.End,
                                maxLines = 1
                            )
                        }

                        if (!showAmountInLegend) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 15.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(sakuColors.trackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(slice.shareFraction.coerceIn(0.05f, 1f))
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(slice.color.copy(alpha = itemAlpha))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Trend Line Chart card shared by Slide 3 of [ChartsScreen] and [CategoryChartDetailScreen].
 */
@Composable
fun ChartTrendLineCard(
    trendSeries: ChartTrendSeries,
    totalPrefix: String,
    averagePrefix: String,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val textMeasurer = rememberTextMeasurer()
    val axisTextColor = sakuColors.textMuted
    val gridColor = sakuColors.divider
    val surfaceBg = sakuColors.surface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$totalPrefix: ${formatRupiah(trendSeries.totalAmount)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.title,
                    style = ChartsTabularStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$averagePrefix: ${formatRupiah(trendSeries.averageAmount)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textSecondary,
                    style = ChartsTabularStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
        ) {
            val leftPad = 42.dp.toPx()
            val rightPad = 12.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 24.dp.toPx()
            val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val maxVal = max(trendSeries.maxAmount, 1L)
            val yLabelStyle = TextStyle(
                color = axisTextColor,
                fontSize = 10.sp,
                fontFeatureSettings = "tnum"
            )

            // Horizontal guide lines (top, mid, bottom)
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = topPad + plotHeight * frac
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Y-axis top & bottom labels
            val topLabelText = if (trendSeries.maxAmount > 0L) formatCompactAxisAmount(maxVal) else "0"
            val topLayout = textMeasurer.measure(topLabelText, style = yLabelStyle)
            drawText(
                textLayoutResult = topLayout,
                topLeft = Offset(0f, topPad - (topLayout.size.height / 2f).coerceAtLeast(0f))
            )

            val zeroLayout = textMeasurer.measure("0", style = yLabelStyle)
            drawText(
                textLayoutResult = zeroLayout,
                topLeft = Offset(
                    (leftPad - zeroLayout.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    topPad + plotHeight - zeroLayout.size.height / 2f
                )
            )

            val pts = trendSeries.points
            if (pts.isNotEmpty()) {
                val stepX = if (pts.size > 1) plotWidth / (pts.size - 1).toFloat() else 0f
                val coords = pts.mapIndexed { idx, pt ->
                    val x = if (pts.size == 1) leftPad + plotWidth / 2f else leftPad + idx * stepX
                    val yRatio = if (trendSeries.maxAmount > 0L) {
                        (pt.amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val y = topPad + plotHeight * (1f - yRatio)
                    Offset(x, y)
                }

                // Soft translucent fill under curve
                val fillPath = Path().apply {
                    moveTo(coords.first().x, topPad + plotHeight)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, topPad + plotHeight)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.20f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + plotHeight
                    )
                )

                if (coords.size > 1) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        coords.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Data nodes
                coords.forEachIndexed { idx, offset ->
                    val hasValue = pts[idx].amount > 0L
                    if (hasValue || coords.size <= 14) {
                        drawCircle(
                            color = if (hasValue) lineColor else gridColor,
                            radius = if (hasValue) 3.6.dp.toPx() else 2.2.dp.toPx(),
                            center = offset
                        )
                        if (hasValue) {
                            drawCircle(
                                color = surfaceBg,
                                radius = 1.6.dp.toPx(),
                                center = offset
                            )
                        }
                    }

                    if (pts[idx].showTickLabel) {
                        val xLayout = textMeasurer.measure(pts[idx].label, style = yLabelStyle)
                        val xDraw = (offset.x - xLayout.size.width / 2f)
                            .coerceIn(leftPad - 4.dp.toPx(), size.width - xLayout.size.width)
                        drawText(
                            textLayoutResult = xLayout,
                            topLeft = Offset(xDraw, topPad + plotHeight + 6.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean 3-dot (or 2-dot in Periode mode) pager indicator with zero text buttons.
 */
@Composable
fun ChartPagerDotsIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val activeColor = if (sakuColors.isDark) SakuEmerald else SakuDarkGreen
    val inactiveColor = sakuColors.textMuted.copy(alpha = 0.42f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            Box(
                modifier = Modifier
                    .height(7.dp)
                    .width(if (isSelected) 18.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
fun ChartEmptyStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
            .padding(vertical = 44.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(sakuColors.trackBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.EmptyReceipt),
                contentDescription = null,
                tint = sakuColors.textMuted,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = message,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = sakuColors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Modal `Pilih Periode` dialog (`Waktu mulai`, `Waktu selesai`, `Batalkan`, `Konfirmasi`)
 * launching native Material3 [DatePickerDialog] for both start & end bounds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartPeriodRangeDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    chartsStrings: ChartsUiStrings,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val accent = if (sakuColors.isDark) SakuEmerald else SakuDarkGreen

    var draftStartMillis by remember(initialStartMillis) { mutableLongStateOf(dayStartMillis(initialStartMillis)) }
    var draftEndMillis by remember(initialEndMillis) { mutableLongStateOf(dayEndMillis(initialEndMillis)) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(sakuColors.surface)
                .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = chartsStrings.selectPeriodDialogTitle,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title
            )

            PeriodDateFieldRow(
                label = chartsStrings.startTimeLabel,
                formattedDate = SakuDateUtils.formatShortDateWithYear(draftStartMillis, isEn),
                onClick = { pickingStart = true }
            )

            PeriodDateFieldRow(
                label = chartsStrings.endTimeLabel,
                formattedDate = SakuDateUtils.formatShortDateWithYear(draftEndMillis, isEn),
                onClick = { pickingEnd = true }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = chartsStrings.cancelAction,
                        color = sakuColors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val s = minOf(dayStartMillis(draftStartMillis), dayStartMillis(draftEndMillis))
                        val e = maxOf(dayEndMillis(draftStartMillis), dayEndMillis(draftEndMillis))
                        onConfirm(s, e)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = chartsStrings.confirmAction,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (pickingStart) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = SakuDateUtils.localMillisToUtcPickerMillis(draftStartMillis)
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            val picked = SakuDateUtils.localDayStartFromUtcPicker(utc)
                            draftStartMillis = picked
                            if (picked > draftEndMillis) {
                                draftEndMillis = dayEndMillis(picked)
                            }
                        }
                        pickingStart = false
                    }
                ) {
                    Text(chartsStrings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = false }) {
                    Text(chartsStrings.cancelAction)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickingEnd) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = SakuDateUtils.localMillisToUtcPickerMillis(draftEndMillis)
        )
        DatePickerDialog(
            onDismissRequest = { pickingEnd = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            val picked = SakuDateUtils.localDayEndFromUtcPicker(utc)
                            draftEndMillis = picked
                            if (picked < draftStartMillis) {
                                draftStartMillis = dayStartMillis(picked)
                            }
                        }
                        pickingEnd = false
                    }
                ) {
                    Text(chartsStrings.confirmAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingEnd = false }) {
                    Text(chartsStrings.cancelAction)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun PeriodDateFieldRow(
    label: String,
    formattedDate: String,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(sakuColors.surfaceVariant)
            .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = sakuColors.textSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formattedDate,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.title,
                style = ChartsTabularStyle
            )
            Icon(
                painter = painterResource(id = SakuIcons.Calendar),
                contentDescription = null,
                tint = sakuColors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

internal fun formatSharePercentage(fraction: Float): String {
    val pct = (fraction * 100f).coerceIn(0f, 100f)
    val roundedInt = pct.roundToInt()
    return if (pct > 0f && pct < 1f) {
        String.format(Locale.US, "%.1f%%", pct)
    } else if (roundedInt == 0 && pct > 0f) {
        "1%"
    } else {
        "$roundedInt%"
    }
}
