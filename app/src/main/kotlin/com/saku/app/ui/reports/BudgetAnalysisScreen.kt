package com.saku.app.ui.reports

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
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

/** Resolves effective total monthly budget (uses custom override when set, otherwise sum of pocket limits). */
internal fun resolveEffectiveMonthlyBudget(
    pockets: List<PocketDetailItem>,
    overrideBudget: Long?
): Long {
    return overrideBudget?.coerceAtLeast(0L) ?: pockets.sumOf { it.limit.coerceAtLeast(0L) }
}

/** Computes monthly expense per pocket id for [year]/[month1To12] from [allTransactions]. */
internal fun buildMonthlyPocketExpenses(
    allTransactions: List<TransactionItem>,
    pockets: List<PocketDetailItem>,
    year: Int,
    month1To12: Int
): Map<String, Long> {
    if (pockets.isEmpty()) return emptyMap()
    val byPocketName = mutableMapOf<String, Long>()
    for (tx in allTransactions) {
        if (!tx.isExpense) continue
        if (!SakuDateUtils.isInYearMonth(tx.timestampMillis, year, month1To12)) continue
        val key = tx.pocketName.trim().lowercase()
        if (key.isNotEmpty()) {
            byPocketName[key] = (byPocketName[key] ?: 0L) + abs(tx.amount)
        }
    }
    return pockets.associate { pocket ->
        pocket.id to (byPocketName[pocket.name.trim().lowercase()] ?: 0L)
    }
}

private sealed interface BudgetEditTarget {
    data object MonthlyTotal : BudgetEditTarget
    data class Pocket(val item: PocketDetailItem) : BudgetEditTarget
}

@Composable
fun BudgetAnalysisScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToBudgetSettings: () -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    appPreferences: AppPreferences? = null,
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
    val resolvedPrefs = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }

    val colors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val headerPalette = rememberReportsHeaderColors()

    val nowCal = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH) + 1) }
    var showPeriodPicker by remember { mutableStateOf(false) }
    var activeEditTarget by remember { mutableStateOf<BudgetEditTarget?>(null) }

    val allTransactions by resolvedRepository.allTransactions.collectAsState()
    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val budgetOverride by (resolvedPrefs?.monthlyTotalBudgetOverride?.collectAsState()
        ?: remember { mutableStateOf<Long?>(null) })

    val monthShortNames = remember(isEn) { SakuDateUtils.monthShortNames(isEn) }
    val periodText = "${monthShortNames[(selectedMonth - 1).coerceIn(0, 11)]} $selectedYear"

    val monthlyStats = remember(allTransactions, selectedYear, selectedMonth) {
        buildMonthlyCashflowStats(allTransactions, selectedYear, selectedMonth)
    }
    val pocketExpensesMap = remember(allTransactions, pocketsData.pockets, selectedYear, selectedMonth) {
        buildMonthlyPocketExpenses(allTransactions, pocketsData.pockets, selectedYear, selectedMonth)
    }
    val effectiveTotalBudget = remember(pocketsData.pockets, budgetOverride) {
        resolveEffectiveMonthlyBudget(pocketsData.pockets, budgetOverride)
    }
    val budgetedPockets = remember(pocketsData.pockets) {
        pocketsData.pockets.filter { it.limit > 0L }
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
                .background(colors.background)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            ReportsSubScreenTopBar(
                title = if (isEn) "Budget" else "Anggaran",
                topInset = innerPadding.calculateTopPadding(),
                maxContentWidth = maxContentWidth,
                horizontalPadding = hPad,
                onBack = onNavigateBack,
                trailingContent = {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { showPeriodPicker = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = periodText,
                            fontSize = 14.sp,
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
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "budget_total_card") {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        BudgetAnalysisCard(
                            title = if (isEn) "Monthly Budget" else "Anggaran Bulanan",
                            budget = effectiveTotalBudget,
                            expense = monthlyStats.totalExpense,
                            isEn = isEn,
                            onClick = { activeEditTarget = BudgetEditTarget.MonthlyTotal }
                        )
                    }
                }

                if (budgetedPockets.isEmpty()) {
                    item(key = "budget_empty_pockets") {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            EmptySectionStateCard(
                                iconRes = SakuIcons.Pockets,
                                title = if (isEn) "No pocket budgets configured" else "Belum ada anggaran per kantong",
                                description = if (isEn) {
                                    "Tap Budget Settings below to allocate monthly limits for each pocket."
                                } else {
                                    "Tekan Pengaturan Anggaran di bawah untuk mengatur batas bulanan tiap kantong."
                                }
                            )
                        }
                    }
                } else {
                    items(budgetedPockets, key = { "budget_pocket_${it.id}" }) { pocket ->
                        val pocketExpense = pocketExpensesMap[pocket.id] ?: 0L
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            BudgetAnalysisCard(
                                title = pocket.name,
                                budget = pocket.limit,
                                expense = pocketExpense,
                                isEn = isEn,
                                iconRes = pocket.iconRes ?: SakuIcons.forPocketCategory(pocket.category),
                                iconTint = pocket.accentColor,
                                iconBg = pocket.bgColor,
                                onClick = { activeEditTarget = BudgetEditTarget.Pocket(pocket) }
                            )
                        }
                    }
                }
            }

            // Bottom Sticky CTA: + Pengaturan Anggaran
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .border(1.dp, colors.border)
                    .padding(vertical = 12.dp)
            ) {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Button(
                        onClick = onNavigateToBudgetSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.chipActiveText
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Budget Settings" else "Pengaturan Anggaran",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showPeriodPicker) {
        BudgetMonthYearPickerDialog(
            initialYear = selectedYear,
            initialMonth = selectedMonth,
            isEn = isEn,
            onDismiss = { showPeriodPicker = false },
            onConfirm = { y, m ->
                selectedYear = y
                selectedMonth = m
                showPeriodPicker = false
            }
        )
    }

    activeEditTarget?.let { target ->
        val sheetTitle = when (target) {
            is BudgetEditTarget.MonthlyTotal -> if (isEn) "Monthly Budget" else "Anggaran Bulanan"
            is BudgetEditTarget.Pocket -> if (isEn) {
                "Monthly Budget - ${target.item.name}"
            } else {
                "Anggaran Bulanan - ${target.item.name}"
            }
        }
        val initialVal = when (target) {
            is BudgetEditTarget.MonthlyTotal -> effectiveTotalBudget
            is BudgetEditTarget.Pocket -> target.item.limit
        }
        BudgetNumpadBottomSheet(
            title = sheetTitle,
            initialAmount = initialVal,
            onDismiss = { activeEditTarget = null },
            onConfirm = { newLimit ->
                when (target) {
                    is BudgetEditTarget.MonthlyTotal -> {
                        resolvedPrefs?.setMonthlyTotalBudgetOverride(newLimit)
                    }
                    is BudgetEditTarget.Pocket -> {
                        resolvedRepository.updatePocket(
                            id = target.item.id,
                            name = target.item.name,
                            category = target.item.category,
                            limit = newLimit
                        )
                        resolvedPrefs?.setMonthlyTotalBudgetOverride(null)
                    }
                }
                activeEditTarget = null
            }
        )
    }
}

@Composable
private fun BudgetAnalysisCard(
    title: String,
    budget: Long,
    expense: Long,
    isEn: Boolean,
    iconRes: Int? = null,
    iconTint: Color = Color.Unspecified,
    iconBg: Color = Color.Unspecified,
    onClick: () -> Unit
) {
    val colors = LocalSakuColors.current
    val remaining = budget - expense
    val dashedColor = colors.border

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = colors.cardShadow)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (iconRes != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (iconBg == Color.Unspecified) colors.iconBoxBg else iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = if (iconTint == Color.Unspecified) colors.iconBoxTint else iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                painter = painterResource(id = SakuIcons.Edit),
                contentDescription = if (isEn) "Edit budget" else "Ubah anggaran",
                tint = colors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BudgetMetricLine(
                    label = if (isEn) "Budget :" else "Anggaran :",
                    value = formatLedgerAmount(budget),
                    valueColor = colors.textDark
                )
                BudgetMetricLine(
                    label = if (isEn) "Expenses :" else "Pengeluaran :",
                    value = formatLedgerAmount(expense),
                    valueColor = colors.textDark
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                ) {
                    drawLine(
                        color = dashedColor,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                }
                BudgetMetricLine(
                    label = if (isEn) "Remaining :" else "Tersisa :",
                    value = formatLedgerAmount(remaining),
                    valueColor = if (remaining < 0L) SakuExpenseRed else colors.textDark,
                    isBold = true
                )
            }

            LiquidWaveProgressCircle(
                totalBudget = budget,
                spentAmount = expense,
                isEn = isEn,
                size = 86.dp
            )
        }
    }
}

@Composable
private fun BudgetMetricLine(
    label: String,
    value: String,
    valueColor: Color,
    isBold: Boolean = false
) {
    val colors = LocalSakuColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = colors.textSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(8.dp))
        AutoFitSingleLineText(
            text = value,
            color = valueColor,
            maxFontSize = 13.sp,
            minFontSize = 10.5.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun BudgetAnalysisScreenPreview() {
    SAKUTheme {
        BudgetAnalysisScreen()
    }
}
