package com.saku.app.ui.reports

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.TransactionDetail
import com.saku.app.data.AssetItem
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.assets.ManageAssetBottomSheet
import com.saku.app.ui.assets.assetsPortfolioItems
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveGridColumns
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

private val ReportsTabularStyle = TextStyle(fontFeatureSettings = "tnum")

/** Aggregated monthly cashflow statistics (income, expense, net, and counts). */
data class MonthlyCashflowStats(
    val totalIncome: Long,
    val totalExpense: Long,
    val netCashflow: Long,
    val incomeCount: Int,
    val expenseCount: Int
) {
    val totalCount: Int get() = incomeCount + expenseCount
}

/** Computes monthly income, expense, and net statistics for [year]/[month1To12]. */
internal fun buildMonthlyCashflowStats(
    allTransactions: List<TransactionItem>,
    year: Int,
    month1To12: Int
): MonthlyCashflowStats {
    var income = 0L
    var expense = 0L
    var incomeCount = 0
    var expenseCount = 0
    allTransactions.forEach { tx ->
        if (SakuDateUtils.isInYearMonth(tx.timestampMillis, year, month1To12)) {
            if (tx.isExpense) {
                expense += abs(tx.amount)
                expenseCount++
            } else {
                income += tx.amount.coerceAtLeast(0L)
                incomeCount++
            }
        }
    }
    return MonthlyCashflowStats(
        totalIncome = income,
        totalExpense = expense,
        netCashflow = income - expense,
        incomeCount = incomeCount,
        expenseCount = expenseCount
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    initialTab: Int = 0,
    onNavigateToHome: () -> Unit = {},
    onNavigateToPockets: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    onNavigateToAddAsset: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onTransactionClick: (TransactionDetail) -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = remember(dataRepository, context) {
        if (dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    val resolvedPreferences = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }
    val customIcons = if (resolvedPreferences != null) {
        resolvedPreferences.customAssetIcons.collectAsState().value
    } else {
        emptyList()
    }
    val brandLogos = if (resolvedPreferences != null) {
        resolvedPreferences.brandAssetLogos.collectAsState().value
    } else {
        AppPreferences.DEFAULT_BRAND_ASSET_LOGOS
    }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var editingAsset by remember { mutableStateOf<AssetItem?>(null) }

    val nowCal = remember { Calendar.getInstance() }
    val currentYear = remember(nowCal) { nowCal.get(Calendar.YEAR) }
    val currentMonth = remember(nowCal) { nowCal.get(Calendar.MONTH) + 1 }

    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    var showMonthPicker by remember { mutableStateOf(false) }

    val allTransactions by resolvedRepository.allTransactions.collectAsState()
    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val assetsData by resolvedRepository.assetsData.collectAsState()

    val monthShortNames = remember(isEn) { SakuDateUtils.monthShortNames(isEn) }
    val selectedMonthShortName = monthShortNames[(selectedMonth - 1).coerceIn(0, 11)]

    val monthlyStats = remember(allTransactions, selectedYear, selectedMonth) {
        buildMonthlyCashflowStats(allTransactions, selectedYear, selectedMonth)
    }

    val fontScale = LocalDensity.current.fontScale

    SakuAdaptiveMainScaffold(
        selectedTab = 2,
        onTabSelected = { tab ->
            when (tab) {
                0 -> onNavigateToHome()
                1 -> onNavigateToPockets()
                2 -> { /* already here */ }
                3 -> onNavigateToProfile()
            }
        },
        onFabClick = onNavigateToAdd,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp
        val railWidth = if (adaptive.useNavigationRail) 88.dp else 0.dp
        val gridAvailableWidth = (adaptive.maxWidth - railWidth).coerceAtMost(maxContentWidth) - (hPad * 2)
        val assetColumns = adaptiveGridColumns(
            availableWidth = gridAvailableWidth,
            minItemWidth = 152.dp,
            spacing = 12.dp,
            maxColumns = 4,
            fontScale = fontScale
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            ReportsHeader(
                topInset = innerPadding.calculateTopPadding(),
                maxContentWidth = maxContentWidth,
                horizontalPadding = hPad,
                firstLabel = if (isEn) "Analysis" else "Analisis",
                secondLabel = if (isEn) "Accounts" else "Rekening",
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (selectedTab == 0) {
                    // ==========================================
                    // TAB 0: ANALISIS (Statistik Bulanan + Anggaran Bulanan)
                    // ==========================================
                    item(key = "reports_monthly_stats_card") {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            MonthlyStatisticsCard(
                                monthShortName = selectedMonthShortName,
                                stats = monthlyStats,
                                expenseLabel = strings.expense,
                                incomeLabel = strings.income,
                                balanceLabel = if (isEn) "Balance" else "Saldo",
                                isEn = isEn,
                                onClick = { showMonthPicker = true }
                            )
                        }
                    }

                    item(key = "reports_monthly_budget_card") {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            MonthlyBudgetCard(
                                totalBudget = pocketsData.totalBudget,
                                monthlyExpense = monthlyStats.totalExpense,
                                isEn = isEn,
                                onClick = onNavigateToPockets
                            )
                        }
                    }
                } else {
                    // ==========================================
                    // TAB 1: REKENING (Portofolio Aset)
                    // ==========================================
                    item(key = "reports_accounts_add_row") {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(sakuColors.pillBg)
                                        .clickable(role = Role.Button, onClick = onNavigateToAddAsset)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.btnAddAsset,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.pillText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    assetsPortfolioItems(
                        assetsData = assetsData,
                        columns = assetColumns,
                        maxContentWidth = maxContentWidth,
                        horizontalPadding = hPad,
                        isEn = isEn,
                        emptyTitle = strings.emptyAssetsTitle,
                        emptyDescription = strings.emptyAssetsDesc,
                        addAssetLabel = strings.btnAddAsset,
                        onAddAssetClick = onNavigateToAddAsset,
                        onAssetClick = { asset -> editingAsset = asset }
                    )
                }

                item(key = "reports_bottom_spacer") {
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }

    if (showMonthPicker) {
        ModalBottomSheet(
            onDismissRequest = { showMonthPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sakuColors.surface
        ) {
            MonthSelectorSheetContent(
                initialYear = selectedYear,
                initialMonth = selectedMonth,
                currentYear = currentYear,
                currentMonth = currentMonth,
                allTransactions = allTransactions,
                isEn = isEn,
                onApply = { y, m ->
                    selectedYear = y
                    selectedMonth = m
                    showMonthPicker = false
                },
                onCancel = { showMonthPicker = false }
            )
        }
    }

    editingAsset?.let { targetAsset ->
        val linkedPocketNames = remember(pocketsData, targetAsset.id) {
            pocketsData.pockets
                .filter { pocket -> pocket.fundingSources.any { it.assetId == targetAsset.id } }
                .map { it.name }
        }
        ManageAssetBottomSheet(
            asset = targetAsset,
            linkedPocketNames = linkedPocketNames,
            customIcons = customIcons,
            brandLogos = brandLogos,
            onDismiss = { editingAsset = null },
            onSave = { newName, newAmount, newIconKey, newCustomIconPath ->
                resolvedRepository.updateAssetWithOptions(
                    id = targetAsset.id,
                    name = newName,
                    institution = targetAsset.institution,
                    amount = newAmount,
                    assetClass = targetAsset.assetClass,
                    yieldText = targetAsset.badgeText,
                    isLiquid = targetAsset.isLiquid,
                    includeInBalance = targetAsset.includeInBalance,
                    iconKey = newIconKey,
                    customIconPath = newCustomIconPath,
                    updateIcon = true
                )
                editingAsset = null
                scope.launch {
                    snackbarHostState.showSnackbar(strings.assetUpdatedSuccess)
                }
            },
            onDelete = {
                resolvedRepository.deleteAsset(targetAsset.id)
                editingAsset = null
                scope.launch {
                    snackbarHostState.showSnackbar(strings.assetDeletedSuccess)
                }
            }
        )
    }
}

@Composable
private fun ReportsHeader(
    topInset: Dp,
    maxContentWidth: Dp,
    horizontalPadding: Dp,
    firstLabel: String,
    secondLabel: String,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val isDark = sakuColors.isDark
    val headerBg = if (isDark) Color(0xFF16382C) else Color(0xFFDCF0E6)
    val segBorder = if (isDark) SakuEmeraldLight else SakuDarkGreen
    val activeBg = if (isDark) SakuEmeraldLight else SakuDarkGreen
    val activeText = if (isDark) Color(0xFF0F241C) else Color.White
    val inactiveText = if (isDark) Color(0xFFE2EFE9) else SakuDarkGreen

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .padding(top = topInset + 6.dp, bottom = 8.dp)
    ) {
        AdaptiveCenteredItem(
            maxWidth = maxContentWidth,
            horizontalPadding = horizontalPadding
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(min = 212.dp, max = 260.dp)
                        .width(IntrinsicSize.Max)
                ) {
                    ReportsHeaderSegment(
                        label = firstLabel,
                        isSelected = selectedTab == 0,
                        isStart = true,
                        borderColor = segBorder,
                        activeBg = activeBg,
                        activeText = activeText,
                        inactiveText = inactiveText,
                        onClick = { onSelectTab(0) },
                        modifier = Modifier.weight(1f)
                    )
                    ReportsHeaderSegment(
                        label = secondLabel,
                        isSelected = selectedTab == 1,
                        isStart = false,
                        borderColor = segBorder,
                        activeBg = activeBg,
                        activeText = activeText,
                        inactiveText = inactiveText,
                        onClick = { onSelectTab(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportsHeaderSegment(
    label: String,
    isSelected: Boolean,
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
                .background(if (isSelected) activeBg else Color.Transparent)
                .border(1.dp, borderColor, segmentShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) activeText else inactiveText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun MonthlyStatisticsCard(
    monthShortName: String,
    stats: MonthlyCashflowStats,
    expenseLabel: String,
    incomeLabel: String,
    balanceLabel: String,
    isEn: Boolean,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val title = if (isEn) {
        "Monthly Stats - $monthShortName"
    } else {
        "Statistik Bulanan - $monthShortName"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(16.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp)
            .testTag("MonthlyStatisticsCard"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(id = SakuIcons.ChevronRight),
                contentDescription = null,
                tint = sakuColors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonthlyStatColumn(
                label = expenseLabel,
                amountText = formatLedgerAmount(stats.totalExpense),
                modifier = Modifier.weight(1f)
            )
            MonthlyStatColumn(
                label = incomeLabel,
                amountText = formatLedgerAmount(stats.totalIncome),
                modifier = Modifier.weight(1f)
            )
            MonthlyStatColumn(
                label = balanceLabel,
                amountText = formatLedgerAmount(stats.netCashflow),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthlyStatColumn(
    label: String,
    amountText: String,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Normal,
            color = sakuColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        AutoFitSingleLineText(
            text = amountText,
            color = sakuColors.textDark,
            maxFontSize = 13.5.sp,
            minFontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MonthlyBudgetCard(
    totalBudget: Long,
    monthlyExpense: Long,
    isEn: Boolean,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val remaining = totalBudget - monthlyExpense
    val hasBudget = totalBudget > 0L
    val usedFraction = if (hasBudget) (monthlyExpense.toFloat() / totalBudget.toFloat()).coerceIn(0f, 1f) else 0f
    val usedPercent = if (hasBudget) ((monthlyExpense.toFloat() / totalBudget.toFloat()) * 100f).roundToInt().coerceAtLeast(0) else 0

    val trackColor = if (sakuColors.isDark) Color(0xFF225241) else Color(0xFFD1D5DB)
    val arcColor = when {
        !hasBudget -> trackColor
        monthlyExpense > totalBudget -> SakuExpenseRed
        sakuColors.isDark -> SakuEmeraldLight
        else -> SakuEmerald
    }
    val dashedColor = sakuColors.border

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(16.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp)
            .testTag("MonthlyBudgetCard"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEn) "Monthly Budget" else "Anggaran Bulanan",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(id = SakuIcons.ChevronRight),
                contentDescription = null,
                tint = sakuColors.textMuted,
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
                BudgetSummaryLine(
                    label = if (isEn) "Budget :" else "Anggaran :",
                    value = formatLedgerAmount(totalBudget)
                )
                BudgetSummaryLine(
                    label = if (isEn) "Expenses :" else "Pengeluaran :",
                    value = formatLedgerAmount(monthlyExpense)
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
                BudgetSummaryLine(
                    label = if (isEn) "Remaining :" else "Tersisa :",
                    value = formatLedgerAmount(remaining)
                )
            }

            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 5.5.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                    if (hasBudget && usedFraction > 0f) {
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = 360f * usedFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = if (hasBudget) "$usedPercent%" else "--",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (hasBudget && monthlyExpense > totalBudget) SakuExpenseRed else sakuColors.textDark,
                        style = ReportsTabularStyle,
                        maxLines = 1
                    )
                    Text(
                        text = if (hasBudget) {
                            if (isEn) "Used" else "Terpakai"
                        } else {
                            if (isEn) "Settings" else "Pengaturan"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = sakuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetSummaryLine(
    label: String,
    value: String
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = sakuColors.textSecondary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(8.dp))
        AutoFitSingleLineText(
            text = value,
            color = sakuColors.textDark,
            maxFontSize = 13.sp,
            minFontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun MonthSelectorSheetContent(
    initialYear: Int,
    initialMonth: Int,
    currentYear: Int,
    currentMonth: Int,
    allTransactions: List<TransactionItem>,
    isEn: Boolean,
    onApply: (Int, Int) -> Unit,
    onCancel: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val months = remember(isEn) { SakuDateUtils.monthShortNames(isEn) }
    var tempYear by remember { mutableIntStateOf(initialYear) }
    var tempMonth by remember { mutableIntStateOf(initialMonth) }
    val (prevY, prevM) = remember(currentYear, currentMonth) {
        SakuDateUtils.shiftMonth(currentYear, currentMonth, -1)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            text = if (isEn) "Select Month" else "Pilih Bulan",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = sakuColors.title
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(sakuColors.pillBg)
                    .clickable {
                        tempYear = currentYear
                        tempMonth = currentMonth
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEn) "This Month" else "Bulan Ini",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.primary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(sakuColors.trackBg)
                    .border(1.dp, sakuColors.border, RoundedCornerShape(10.dp))
                    .clickable {
                        tempYear = prevY
                        tempMonth = prevM
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEn) "Last Month" else "Bulan Lalu",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.title
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sakuColors.trackBg, RoundedCornerShape(12.dp))
                .padding(vertical = 4.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { tempYear -= 1 }) {
                Icon(
                    painter = painterResource(id = SakuIcons.ChevronLeft),
                    contentDescription = if (isEn) "Previous year" else "Tahun Sebelumnya",
                    tint = sakuColors.primary
                )
            }
            Text(
                text = tempYear.toString(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title,
                style = ReportsTabularStyle
            )
            IconButton(onClick = { tempYear += 1 }) {
                Icon(
                    painter = painterResource(id = SakuIcons.ChevronRight),
                    contentDescription = if (isEn) "Next year" else "Tahun Berikutnya",
                    tint = sakuColors.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until 4) {
                        val monthIndex = row * 4 + col + 1
                        val isSelected = tempMonth == monthIndex
                        val hasTx = remember(allTransactions, tempYear, monthIndex) {
                            allTransactions.any { SakuDateUtils.isInYearMonth(it.timestampMillis, tempYear, monthIndex) }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) sakuColors.primary else sakuColors.trackBg)
                                .border(
                                    1.dp,
                                    if (isSelected) sakuColors.primary else sakuColors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { tempMonth = monthIndex }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = months[monthIndex - 1],
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else sakuColors.title
                            )
                            if (hasTx) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            if (isSelected) Color.White else SakuEmerald,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = sakuColors.trackBg,
                    contentColor = sakuColors.title
                )
            ) {
                Text(text = if (isEn) "Cancel" else "Batal", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = { onApply(tempYear, tempMonth) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = sakuColors.primary,
                    contentColor = Color.White
                )
            ) {
                Text(text = if (isEn) "Apply" else "Terapkan", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ReportsBottomBar(
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    SakuBottomNavigation(
        selectedTab = 2,
        onTabSelected = onTabSelected,
        onFabClick = onFabClick
    )
}

@Preview(name = "Reports Screen - Statistics", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun ReportsScreenPreview() {
    SAKUTheme {
        ReportsScreen(initialTab = 0)
    }
}

@Preview(name = "Reports Screen - My Assets", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun ReportsAssetsPreview() {
    SAKUTheme {
        ReportsScreen(initialTab = 1)
    }
}

@Preview(name = "Reports Screen - Tablet", showBackground = true, device = Devices.PIXEL_TABLET)
@Composable
fun ReportsScreenTabletPreview() {
    SAKUTheme {
        ReportsScreen(initialTab = 0)
    }
}

@Preview(
    name = "Reports Screen - Small Phone",
    showBackground = true,
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.3f
)
@Composable
fun ReportsScreenSmallPhonePreview() {
    SAKUTheme {
        ReportsScreen(initialTab = 0)
    }
}
