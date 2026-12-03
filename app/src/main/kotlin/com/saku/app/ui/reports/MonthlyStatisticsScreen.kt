package com.saku.app.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.EmptySectionStateCard
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.SakuDateUtils
import java.util.Calendar
import kotlin.math.abs

/** Aggregated monthly cashflow row for [MonthlyStatisticsScreen]. */
data class MonthlyStatRow(
    val year: Int,
    val month: Int,
    val expense: Long,
    val income: Long,
    val balance: Long
)

/**
 * Groups [allTransactions] by `(year, month)` sorted newest first, optionally filtered by [yearFilter].
 */
internal fun buildMonthlyStatisticsRows(
    allTransactions: List<TransactionItem>,
    yearFilter: Int?
): List<MonthlyStatRow> {
    if (allTransactions.isEmpty()) return emptyList()
    val grouped = linkedMapOf<Pair<Int, Int>, Pair<Long, Long>>() // (year, month) -> (expense, income)
    for (tx in allTransactions) {
        val (y, m) = SakuDateUtils.yearMonthOf(tx.timestampMillis)
        if (yearFilter != null && y != yearFilter) continue
        val prev = grouped[y to m] ?: (0L to 0L)
        val amt = abs(tx.amount)
        grouped[y to m] = if (tx.isExpense) {
            (prev.first + amt) to prev.second
        } else {
            prev.first to (prev.second + amt)
        }
    }
    return grouped.entries
        .sortedWith(compareByDescending<Map.Entry<Pair<Int, Int>, Pair<Long, Long>>> { it.key.first }.thenByDescending { it.key.second })
        .map { (ym, totals) ->
            val exp = totals.first
            val inc = totals.second
            MonthlyStatRow(
                year = ym.first,
                month = ym.second,
                expense = exp,
                income = inc,
                balance = inc - exp
            )
        }
}

@Composable
fun MonthlyStatisticsScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToHomeDisplaySettings: () -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = remember(dataRepository, context, isPreview) {
        if (!isPreview && dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    val colors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val headerPalette = rememberReportsHeaderColors()

    val nowYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedYearFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    var showYearDropdown by remember { mutableStateOf(false) }
    var showCustomYearDialog by remember { mutableStateOf(false) }

    val allTransactions by resolvedRepository.allTransactions.collectAsState()
    val rows = remember(allTransactions, selectedYearFilter) {
        buildMonthlyStatisticsRows(allTransactions, selectedYearFilter)
    }
    val totalExpense = remember(rows) { rows.sumOf { it.expense } }
    val totalIncome = remember(rows) { rows.sumOf { it.income } }
    val totalBalance = totalIncome - totalExpense

    val monthShortNames = remember(isEn) { SakuDateUtils.monthShortNames(isEn) }
    val yearDropdownOptions = remember(nowYear) { (nowYear downTo (nowYear - 4)).toList() }

    val groupedByYear = remember(rows, selectedYearFilter) {
        if (selectedYearFilter == null) {
            rows.groupBy { it.year }.toSortedMap(compareByDescending { it })
        } else {
            emptyMap()
        }
    }

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Top Hero Section (Back + Filter Dropdown + Saldo total/Saldo + Gear + Pengeluaran/Pemasukan)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerPalette.container)
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                AdaptiveCenteredItem(
                    maxWidth = maxContentWidth,
                    horizontalPadding = hPad
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        // Top Row: Back & Year Filter Dropdown
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button, onClick = onNavigateBack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Back),
                                    contentDescription = if (isEn) "Back" else "Kembali",
                                    tint = headerPalette.ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) { showYearDropdown = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = selectedYearFilter?.toString()
                                            ?: if (isEn) "All" else "Semua",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = headerPalette.ink,
                                        style = ReportsTabularTextStyle
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = headerPalette.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showYearDropdown,
                                    onDismissRequest = { showYearDropdown = false },
                                    modifier = Modifier.background(colors.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isEn) "All" else "Semua",
                                                fontWeight = if (selectedYearFilter == null) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selectedYearFilter == null) colors.primary else colors.textDark
                                            )
                                        },
                                        onClick = {
                                            selectedYearFilter = null
                                            showYearDropdown = false
                                        }
                                    )
                                    yearDropdownOptions.forEach { yr ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = yr.toString(),
                                                    style = ReportsTabularTextStyle,
                                                    fontWeight = if (selectedYearFilter == yr) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selectedYearFilter == yr) colors.primary else colors.textDark
                                                )
                                            },
                                            onClick = {
                                                selectedYearFilter = yr
                                                showYearDropdown = false
                                            }
                                        )
                                    }
                                    HorizontalDivider(color = colors.border)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isEn) "Other" else "Lainnya",
                                                color = colors.textDark
                                            )
                                        },
                                        onClick = {
                                            showYearDropdown = false
                                            showCustomYearDialog = true
                                        }
                                    )
                                }
                            }
                        }

                        // Hero Balance + Gear Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 52.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (selectedYearFilter == null) {
                                        if (isEn) "Total Balance" else "Saldo total"
                                    } else {
                                        if (isEn) "Balance" else "Saldo"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = headerPalette.mutedInk
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                AutoFitSingleLineText(
                                    text = formatLedgerAmount(totalBalance),
                                    color = if (totalBalance < 0L) SakuExpenseRed else headerPalette.ink,
                                    maxFontSize = 26.sp,
                                    minFontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface.copy(alpha = if (colors.isDark) 0.16f else 0.72f))
                                    .border(1.dp, headerPalette.border, CircleShape)
                                    .clickable(role = Role.Button, onClick = onNavigateToHomeDisplaySettings),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = if (isEn) "Home display settings" else "Pengaturan tampilan saldo",
                                    tint = headerPalette.ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Expense | Income Split Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.expense,
                                    fontSize = 12.sp,
                                    color = headerPalette.mutedInk
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                AutoFitSingleLineText(
                                    text = formatLedgerAmount(totalExpense),
                                    color = headerPalette.ink,
                                    maxFontSize = 15.sp,
                                    minFontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(headerPalette.border)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.income,
                                    fontSize = 12.sp,
                                    color = headerPalette.mutedInk
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                AutoFitSingleLineText(
                                    text = formatLedgerAmount(totalIncome),
                                    color = headerPalette.ink,
                                    maxFontSize = 15.sp,
                                    minFontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Sticky 4-column Table Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
            ) {
                AdaptiveCenteredItem(
                    maxWidth = maxContentWidth,
                    horizontalPadding = hPad
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Month" else "Bulan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(0.7f)
                        )
                        Text(
                            text = strings.expense,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = strings.income,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (isEn) "Balance" else "Saldo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.border)

            // Table Body
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (rows.isEmpty()) {
                    item(key = "stats_empty") {
                        AdaptiveCenteredItem(
                            maxWidth = maxContentWidth,
                            horizontalPadding = hPad,
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            EmptySectionStateCard(
                                iconRes = SakuIcons.Reports,
                                title = if (isEn) "No monthly records yet" else "Belum ada catatan bulanan",
                                description = if (isEn) {
                                    "Transactions recorded in this period will appear as monthly cashflow summaries."
                                } else {
                                    "Transaksi yang tercatat pada periode ini akan dirangkum di tabel statistik bulanan."
                                }
                            )
                        }
                    }
                } else if (selectedYearFilter == null) {
                    groupedByYear.forEach { (year, yearRows) ->
                        item(key = "year_hdr_$year") {
                            AdaptiveCenteredItem(
                                maxWidth = maxContentWidth,
                                horizontalPadding = hPad
                            ) {
                                Text(
                                    text = year.toString(),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    style = ReportsTabularTextStyle,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                                )
                            }
                        }
                        items(yearRows, key = { "row_${it.year}_${it.month}" }) { row ->
                            MonthlyStatTableRow(
                                row = row,
                                monthName = monthShortNames[(row.month - 1).coerceIn(0, 11)],
                                maxContentWidth = maxContentWidth,
                                horizontalPadding = hPad
                            )
                        }
                    }
                } else {
                    items(rows, key = { "row_${it.year}_${it.month}" }) { row ->
                        MonthlyStatTableRow(
                            row = row,
                            monthName = monthShortNames[(row.month - 1).coerceIn(0, 11)],
                            maxContentWidth = maxContentWidth,
                            horizontalPadding = hPad
                        )
                    }
                }
            }
        }
    }

    if (showCustomYearDialog) {
        YearGridPickerDialog(
            initialYear = selectedYearFilter ?: nowYear,
            isEn = isEn,
            onDismiss = { showCustomYearDialog = false },
            onConfirm = { pickedYear ->
                selectedYearFilter = pickedYear
                showCustomYearDialog = false
            }
        )
    }
}

@Composable
private fun MonthlyStatTableRow(
    row: MonthlyStatRow,
    monthName: String,
    maxContentWidth: androidx.compose.ui.unit.Dp,
    horizontalPadding: androidx.compose.ui.unit.Dp
) {
    val colors = LocalSakuColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
    ) {
        AdaptiveCenteredItem(
            maxWidth = maxContentWidth,
            horizontalPadding = horizontalPadding
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthName,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.7f)
                )
                AutoFitSingleLineText(
                    text = formatLedgerAmount(row.expense),
                    color = colors.textDark,
                    maxFontSize = 13.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                AutoFitSingleLineText(
                    text = formatLedgerAmount(row.income),
                    color = colors.textDark,
                    maxFontSize = 13.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                AutoFitSingleLineText(
                    text = formatLedgerAmount(row.balance),
                    color = if (row.balance < 0L) SakuExpenseRed else colors.textDark,
                    maxFontSize = 13.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalDivider(color = colors.divider)
    }
}

@Preview(showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun MonthlyStatisticsScreenPreview() {
    SAKUTheme {
        MonthlyStatisticsScreen()
    }
}
