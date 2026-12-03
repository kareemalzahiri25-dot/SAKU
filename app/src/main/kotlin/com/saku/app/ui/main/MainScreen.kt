package com.saku.app.ui.main

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.saku.app.R
import com.saku.app.data.CategoryType
import com.saku.app.data.DashboardSummary
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.homeLedgerUi
import com.saku.app.data.localization.localizeTransactionTitle
import com.saku.app.data.localization.navCharts
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.preference.HomeBalanceMode
import com.saku.app.data.toDetail
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveInfo
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.reports.QuickExcelExportModal
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.ui.theme.SakuMint
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.SakuPurpleBg
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.ImageUtils
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

private val TabularStyle = TextStyle(fontFeatureSettings = "tnum")

private data class DailyLedgerGroup(
    val dayOfMonth: Int,
    val weekdayLabel: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val transactions: List<TransactionItem>
)

private data class DayAggregate(
    val income: Long = 0L,
    val expense: Long = 0L
)

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = run {
        val context = LocalContext.current
        viewModel { MainScreenViewModel(DefaultDataRepository.getInstance(context)) }
    }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()

    when (val state = uiState) {
        MainScreenUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(sakuColors.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = sakuColors.title)
            }
        }

        is MainScreenUiState.Success -> {
            DashboardContent(
                data = state.data,
                allTransactions = allTransactions,
                repository = viewModel.dataRepository,
                onItemClick = onItemClick,
                modifier = modifier
            )
        }

        is MainScreenUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(sakuColors.background),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Gagal memuat data: ${state.throwable.message}",
                    color = SakuExpenseRed,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardContent(
    data: DashboardSummary,
    onItemClick: (NavKey) -> Unit = {},
    modifier: Modifier = Modifier,
    allTransactions: List<TransactionItem> = data.recentTransactions,
    repository: DataRepository? = null
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = repository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val resolvedPrefs = remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }
    val homeBalanceVisible by (resolvedPrefs?.homeBalanceVisible?.collectAsState()
        ?: remember { mutableStateOf(true) })
    val homeBalanceMode by (resolvedPrefs?.homeBalanceMode?.collectAsState()
        ?: remember { mutableStateOf(HomeBalanceMode.MONTHLY) })
    val hideHomeTotalAmount by (resolvedPrefs?.hideHomeTotalAmount?.collectAsState()
        ?: remember { mutableStateOf(false) })
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val nowCal = remember { Calendar.getInstance() }
    val currentYear = remember(nowCal) { nowCal.get(Calendar.YEAR) }
    val currentMonth = remember(nowCal) { nowCal.get(Calendar.MONTH) + 1 }
    val currentDay = remember(nowCal) { nowCal.get(Calendar.DAY_OF_MONTH) }

    var selectedYear by rememberSaveable { mutableIntStateOf(currentYear) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(currentMonth) }
    var selectedDay by rememberSaveable { mutableStateOf<Int?>(null) }

    var isCalendarOpen by rememberSaveable { mutableStateOf(false) }
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableIntStateOf(0) } // 0 = All, 1 = Expense, 2 = Income

    var selectedTab by remember { mutableIntStateOf(0) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showQuickMenuSheet by remember { mutableStateOf(false) }
    var showBrandDialog by remember { mutableStateOf(false) }
    var showExcelExportSheet by remember { mutableStateOf(false) }

    val monthTransactions = remember(allTransactions, selectedYear, selectedMonth) {
        allTransactions
            .filter { SakuDateUtils.isInYearMonth(it.timestampMillis, selectedYear, selectedMonth) }
            .sortedByDescending { it.timestampMillis }
    }

    val monthIncome = remember(monthTransactions) {
        monthTransactions.filter { !it.isExpense }.sumOf { abs(it.amount) }
    }
    val monthExpense = remember(monthTransactions) {
        monthTransactions.filter { it.isExpense }.sumOf { abs(it.amount) }
    }
    val monthNetBalance = monthIncome - monthExpense
    val totalAllNetBalance = remember(allTransactions) {
        var inc = 0L
        var exp = 0L
        for (tx in allTransactions) {
            if (tx.isExpense) exp += abs(tx.amount) else inc += abs(tx.amount)
        }
        inc - exp
    }
    val displayedHeaderBalance = if (homeBalanceMode == HomeBalanceMode.TOTAL) {
        totalAllNetBalance
    } else {
        monthNetBalance
    }
    val displayedBalanceLabel = if (homeBalanceMode == HomeBalanceMode.TOTAL) {
        if (isEn) "Total Balance" else "Saldo total"
    } else {
        strings.homeLedgerUi.ledgerBalance
    }

    val dailyTotalsMap = remember(monthTransactions) {
        val map = mutableMapOf<Int, DayAggregate>()
        for (tx in monthTransactions) {
            val day = SakuDateUtils.dayOfMonthOf(tx.timestampMillis)
            val prev = map[day] ?: DayAggregate()
            val amt = abs(tx.amount)
            map[day] = if (tx.isExpense) {
                prev.copy(expense = prev.expense + amt)
            } else {
                prev.copy(income = prev.income + amt)
            }
        }
        map
    }

    val filteredTransactions = remember(monthTransactions, selectedDay, searchQuery, typeFilter) {
        val query = searchQuery.trim().lowercase()
        monthTransactions.filter { tx ->
            val matchesDay = selectedDay == null || SakuDateUtils.dayOfMonthOf(tx.timestampMillis) == selectedDay
            val matchesType = when (typeFilter) {
                1 -> tx.isExpense
                2 -> !tx.isExpense
                else -> true
            }
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                tx.title.lowercase().contains(query) ||
                    tx.notes.lowercase().contains(query)
            }
            matchesDay && matchesType && matchesQuery
        }
    }

    val dayGroups = remember(filteredTransactions, selectedYear, selectedMonth, isEn) {
        filteredTransactions
            .groupBy { SakuDateUtils.dayOfMonthOf(it.timestampMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { (day, txs) ->
                val dayIncome = txs.filter { !it.isExpense }.sumOf { abs(it.amount) }
                val dayExpense = txs.filter { it.isExpense }.sumOf { abs(it.amount) }
                DailyLedgerGroup(
                    dayOfMonth = day,
                    weekdayLabel = SakuDateUtils.weekdayNameForDate(selectedYear, selectedMonth, day, isEn),
                    totalIncome = dayIncome,
                    totalExpense = dayExpense,
                    transactions = txs
                )
            }
    }

    val monthShortName = remember(selectedMonth, isEn) {
        SakuDateUtils.monthShortNames(isEn)[(selectedMonth - 1).coerceIn(0, 11)]
    }
    val monthFullName = remember(selectedMonth, isEn) {
        SakuDateUtils.monthFullNames(isEn)[(selectedMonth - 1).coerceIn(0, 11)]
    }

    SakuAdaptiveMainScaffold(
        selectedTab = selectedTab,
        onTabSelected = { tab ->
            selectedTab = tab
            when (tab) {
                0 -> { /* already on Riwayat */ }
                1 -> onItemClick(com.saku.app.Charts)
                2 -> onItemClick(com.saku.app.Reports(initialTab = 0))
                3 -> onItemClick(com.saku.app.Profile)
            }
        },
        onFabClick = {
            onItemClick(com.saku.app.AddTransaction(initialTab = 0))
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // 1. Edge-to-Edge Top Header: Pengelola Keuangan + Year/Month Filter + Pengeluaran/Pemasukan/Saldo
            MoneyManagerHeader(
                topInset = innerPadding.calculateTopPadding(),
                maxContentWidth = maxContentWidth,
                horizontalPadding = hPad,
                selectedYear = selectedYear,
                monthShortName = monthShortName,
                monthExpense = monthExpense,
                monthIncome = monthIncome,
                monthBalance = displayedHeaderBalance,
                balanceLabel = displayedBalanceLabel,
                showBalanceColumn = homeBalanceVisible,
                maskAmounts = hideHomeTotalAmount,
                isSearchOpen = isSearchOpen,
                isCalendarOpen = isCalendarOpen,
                searchQuery = searchQuery,
                typeFilter = typeFilter,
                onMenuClick = { showQuickMenuSheet = true },
                onToggleSearch = {
                    isSearchOpen = !isSearchOpen
                    if (!isSearchOpen) {
                        searchQuery = ""
                        typeFilter = 0
                    }
                },
                onToggleCalendar = {
                    isCalendarOpen = !isCalendarOpen
                    if (!isCalendarOpen) {
                        selectedDay = null
                    }
                },
                onOpenMonthPicker = { showMonthPicker = true },
                onSearchQueryChange = { searchQuery = it },
                onResetSearch = {
                    searchQuery = ""
                    typeFilter = 0
                },
                onSelectTypeFilter = { typeFilter = it }
            )

            // 2. Body: Interactive Calendar + Date-Grouped Transaction Ledger
            val hasFilter = selectedDay != null || searchQuery.isNotBlank() || typeFilter != 0
            val clearAllFilters = {
                selectedDay = null
                searchQuery = ""
                typeFilter = 0
            }

            if (adaptive.isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = hPad, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(modifier = Modifier.weight(0.95f)) {
                        MonthlyFinancialCalendarCard(
                            year = selectedYear,
                            month = selectedMonth,
                            monthFullName = monthFullName,
                            monthShortName = monthShortName,
                            currentYear = currentYear,
                            currentMonth = currentMonth,
                            currentDay = currentDay,
                            selectedDay = selectedDay,
                            dailyTotals = dailyTotalsMap,
                            isEn = isEn,
                            onPrevMonth = {
                                val (y, m) = SakuDateUtils.shiftMonth(selectedYear, selectedMonth, -1)
                                selectedYear = y
                                selectedMonth = m
                                selectedDay = null
                            },
                            onNextMonth = {
                                val (y, m) = SakuDateUtils.shiftMonth(selectedYear, selectedMonth, 1)
                                selectedYear = y
                                selectedMonth = m
                                selectedDay = null
                            },
                            onSelectDay = { day ->
                                selectedDay = if (selectedDay == day) null else day
                            },
                            onClearSelectedDay = { selectedDay = null }
                        )
                    }

                    LedgerLazyList(
                        dayGroups = dayGroups,
                        monthShortName = monthShortName,
                        selectedYear = selectedYear,
                        hasActiveFilter = hasFilter,
                        isEn = isEn,
                        onTransactionClick = { tx -> onItemClick(tx.toDetail()) },
                        onResetFilters = clearAllFilters,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                    )
                }
            } else if (dayGroups.isEmpty() && !isCalendarOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = hPad),
                    contentAlignment = Alignment.Center
                ) {
                    LedgerEmptyState(
                        hasActiveFilter = hasFilter,
                        isEn = isEn,
                        onResetFilters = clearAllFilters
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (isCalendarOpen) {
                        item(key = "monthly_calendar") {
                            AdaptiveCenteredItem(
                                maxWidth = maxContentWidth,
                                horizontalPadding = hPad,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                MonthlyFinancialCalendarCard(
                                    year = selectedYear,
                                    month = selectedMonth,
                                    monthFullName = monthFullName,
                                    monthShortName = monthShortName,
                                    currentYear = currentYear,
                                    currentMonth = currentMonth,
                                    currentDay = currentDay,
                                    selectedDay = selectedDay,
                                    dailyTotals = dailyTotalsMap,
                                    isEn = isEn,
                                    onPrevMonth = {
                                        val (y, m) = SakuDateUtils.shiftMonth(selectedYear, selectedMonth, -1)
                                        selectedYear = y
                                        selectedMonth = m
                                        selectedDay = null
                                    },
                                    onNextMonth = {
                                        val (y, m) = SakuDateUtils.shiftMonth(selectedYear, selectedMonth, 1)
                                        selectedYear = y
                                        selectedMonth = m
                                        selectedDay = null
                                    },
                                    onSelectDay = { day ->
                                        selectedDay = if (selectedDay == day) null else day
                                    },
                                    onClearSelectedDay = { selectedDay = null }
                                )
                            }
                        }
                    }

                    if (dayGroups.isEmpty()) {
                        item(key = "ledger_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LedgerEmptyState(
                                    hasActiveFilter = hasFilter,
                                    isEn = isEn,
                                    onResetFilters = clearAllFilters
                                )
                            }
                        }
                    } else {
                        dayGroups.forEach { group ->
                            item(key = "day_${selectedYear}_${selectedMonth}_${group.dayOfMonth}") {
                                AdaptiveCenteredItem(maxWidth = maxContentWidth) {
                                    DailyLedgerSection(
                                        group = group,
                                        monthShortName = monthShortName,
                                        onTransactionClick = { tx -> onItemClick(tx.toDetail()) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            initialYear = selectedYear,
            initialMonth = selectedMonth,
            currentYear = currentYear,
            currentMonth = currentMonth,
            isEn = isEn,
            onDismiss = { showMonthPicker = false },
            onConfirm = { y, m ->
                selectedYear = y
                selectedMonth = m
                selectedDay = null
                showMonthPicker = false
            }
        )
    }

    if (showQuickMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sakuColors.surface
        ) {
            QuickMenuSheetContent(
                userName = data.userName,
                totalAssetBalance = data.totalBalance,
                onScanClick = {
                    showQuickMenuSheet = false
                    onItemClick(com.saku.app.AddTransaction(initialTab = 0))
                },
                onAssetsClick = {
                    showQuickMenuSheet = false
                    onItemClick(com.saku.app.Reports(initialTab = 1))
                },
                onCreatePocketClick = {
                    showQuickMenuSheet = false
                    onItemClick(com.saku.app.CreatePocket)
                },
                onPocketsClick = {
                    showQuickMenuSheet = false
                    onItemClick(com.saku.app.PocketsAndAssets(initialTab = 0))
                },
                onExcelClick = {
                    showQuickMenuSheet = false
                    showExcelExportSheet = true
                },
                onBrandInfoClick = {
                    showQuickMenuSheet = false
                    showBrandDialog = true
                }
            )
        }
    }

    if (showBrandDialog) {
        SakuBrandInfoDialog(onDismiss = { showBrandDialog = false })
    }

    if (showExcelExportSheet) {
        QuickExcelExportModal(
            allTransactions = allTransactions,
            repository = resolvedRepository,
            onDismiss = { showExcelExportSheet = false },
            onResultMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }
}

// ==========================================
// 1. TOP MONEY MANAGER HEADER + SUMMARY STRIP
// ==========================================
@Composable
private fun MoneyManagerHeader(
    topInset: androidx.compose.ui.unit.Dp,
    maxContentWidth: androidx.compose.ui.unit.Dp,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    selectedYear: Int,
    monthShortName: String,
    monthExpense: Long,
    monthIncome: Long,
    monthBalance: Long,
    balanceLabel: String = "Saldo",
    showBalanceColumn: Boolean = true,
    maskAmounts: Boolean = false,
    isSearchOpen: Boolean,
    isCalendarOpen: Boolean,
    searchQuery: String,
    typeFilter: Int,
    onMenuClick: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleCalendar: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onResetSearch: () -> Unit,
    onSelectTypeFilter: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val isDark = sakuColors.isDark
    val headerBg = if (isDark) Color(0xFF16382C) else Color(0xFFDCF0E6)
    val headerBorder = if (isDark) sakuColors.border else Color(0xFFC5E0D2)
    val headerInk = if (isDark) Color(0xFFF3F5F4) else SakuDarkGreen
    val headerMutedInk = if (isDark) Color(0xFF9CB1A7) else Color(0xFF3A6050)
    val yearStripBg = if (isDark) Color(0xFF122C22) else Color(0xFFB3D5C4)
    val selectorBg = if (isDark) Color(0xFF204C3C) else Color(0xFFCBE7D9)
    val selectorBorder = if (isDark) Color(0xFF2D6551) else Color(0xFFA7CDBC)
    val activeIconBg = if (isDark) Color(0xFF275C48) else Color(0xFFC0DFCF)

    val headerHorizontalPadding = if (horizontalPadding > 16.dp) 16.dp else horizontalPadding
    val topBarHorizontalPadding = if (headerHorizontalPadding > 8.dp) 8.dp else headerHorizontalPadding

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .padding(top = topInset)
    ) {
        // Row 1: Dead-center Title with compact Search & Calendar icons on the right
        AdaptiveCenteredItem(
            maxWidth = maxContentWidth,
            horizontalPadding = topBarHorizontalPadding
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(40.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onMenuClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = strings.homeLedgerUi.quickMenuTitle,
                        tint = headerInk,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 70.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AutoFitSingleLineText(
                        text = strings.homeLedgerUi.moneyManagerTitle,
                        color = headerInk,
                        maxFontSize = 16.5.sp,
                        minFontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSearchOpen) activeIconBg else Color.Transparent)
                            .clickable(role = Role.Button, onClick = onToggleSearch),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = strings.homeLedgerUi.searchTransactionsPlaceholder,
                            tint = headerInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCalendarOpen) activeIconBg else Color.Transparent)
                            .clickable(role = Role.Button, onClick = onToggleCalendar),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCalendarOpen) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
                            contentDescription = strings.homeLedgerUi.calendarFilterHint,
                            tint = headerInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        AdaptiveCenteredItem(
            maxWidth = maxContentWidth,
            horizontalPadding = headerHorizontalPadding
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 2: Two-tone [2026 (darker, centered) / Des ▾] + [Pengeluaran | Pemasukan | Saldo] (non-bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(selectorBg)
                            .border(1.dp, selectorBorder, RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onOpenMonthPicker),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(yearStripBg)
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = selectedYear.toString(),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDark) Color(0xFFD1E5DC) else Color(0xFF0A2B20),
                                style = TabularStyle,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = monthShortName,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = headerInk,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(1.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = headerInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderMetricColumn(
                            label = strings.monthlyExpense,
                            amount = monthExpense,
                            labelColor = headerMutedInk,
                            amountColor = headerInk,
                            maskAmount = maskAmounts,
                            modifier = Modifier.weight(1f)
                        )
                        HeaderMetricColumn(
                            label = strings.monthlyIncome,
                            amount = monthIncome,
                            labelColor = headerMutedInk,
                            amountColor = headerInk,
                            maskAmount = maskAmounts,
                            modifier = Modifier.weight(1f)
                        )
                        if (showBalanceColumn) {
                            HeaderMetricColumn(
                                label = balanceLabel,
                                amount = monthBalance,
                                labelColor = headerMutedInk,
                                amountColor = when {
                                    monthBalance < 0L && !maskAmounts -> if (isDark) Color(0xFFFCA5A5) else SakuExpenseRed
                                    else -> headerInk
                                },
                                maskAmount = maskAmounts,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Inline Search & Type Filter Drawer
                AnimatedVisibility(
                    visible = isSearchOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(sakuColors.surface)
                                .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = sakuColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = strings.homeLedgerUi.searchTransactionsPlaceholder,
                                        fontSize = 13.sp,
                                        color = sakuColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = sakuColors.textDark,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(sakuColors.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty() || typeFilter != 0) {
                                Text(
                                    text = strings.reset,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onResetSearch)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val chips = listOf(
                                0 to strings.filterAll,
                                1 to strings.filterExpense,
                                2 to strings.filterIncome
                            )
                            chips.forEach { (idx, label) ->
                                val selected = typeFilter == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) sakuColors.chipActiveBg else sakuColors.surface.copy(alpha = 0.72f))
                                        .border(
                                            1.dp,
                                            if (selected) sakuColors.chipActiveBg else headerBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectTypeFilter(idx) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) sakuColors.chipActiveText else headerInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(headerBorder)
        )
    }
}

@Composable
private fun HeaderMetricColumn(
    label: String,
    amount: Long,
    labelColor: Color,
    amountColor: Color,
    maskAmount: Boolean = false,
    modifier: Modifier = Modifier
) {
    val displayText = if (maskAmount) "••••" else formatLedgerAmount(amount)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label ${formatRupiah(amount)}"
        }
    ) {
        AutoFitSingleLineText(
            text = label,
            color = labelColor,
            maxFontSize = 11.5.sp,
            minFontSize = 9.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        AutoFitSingleLineText(
            text = displayText,
            color = amountColor,
            maxFontSize = 14.5.sp,
            minFontSize = 9.5.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ==========================================
// 2. INTERACTIVE MONTHLY CALENDAR CARD
// ==========================================
@Composable
private fun MonthlyFinancialCalendarCard(
    year: Int,
    month: Int,
    monthFullName: String,
    monthShortName: String,
    currentYear: Int,
    currentMonth: Int,
    currentDay: Int,
    selectedDay: Int?,
    dailyTotals: Map<Int, DayAggregate>,
    isEn: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onClearSelectedDay: () -> Unit
) {
    val strings = LocalAppStrings.current
    val weekdayHeaders = remember(isEn) { SakuDateUtils.weekdayShortNamesMonStart(isEn) }
    val daysInMonth = remember(year, month) { SakuDateUtils.daysInMonth(year, month) }
    val startOffset = remember(year, month) { SakuDateUtils.firstDayOffsetMonStart(year, month) }
    val totalCells = startOffset + daysInMonth
    val rowCount = (totalCells + 6) / 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        // Month navigation row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sakuColors.trackBg)
                    .clickable(role = Role.Button, onClick = onPrevMonth),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.ChevronLeft),
                    contentDescription = if (isEn) "Previous month" else "Bulan sebelumnya",
                    tint = sakuColors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = "$monthFullName $year",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    style = TabularStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.homeLedgerUi.calendarFilterHint,
                    fontSize = 11.sp,
                    color = sakuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sakuColors.trackBg)
                    .clickable(role = Role.Button, onClick = onNextMonth),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.ChevronRight),
                    contentDescription = if (isEn) "Next month" else "Bulan berikutnya",
                    tint = sakuColors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Weekday column headers
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayHeaders.forEach { dayLabel ->
                Text(
                    text = dayLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Calendar grid
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val aggregate = dailyTotals[dayNum]
                            val isSelected = selectedDay == dayNum
                            val isToday = year == currentYear && month == currentMonth && dayNum == currentDay
                            val cellBg = when {
                                isSelected -> sakuColors.primary
                                aggregate != null -> sakuColors.pillBg.copy(alpha = 0.7f)
                                else -> Color.Transparent
                            }
                            val dayTextColor = when {
                                isSelected -> if (sakuColors.isDark) Color(0xFF0F241C) else Color.White
                                isToday -> sakuColors.primary
                                else -> sakuColors.textDark
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cellBg)
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(1.5.dp, sakuColors.primary, RoundedCornerShape(10.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onSelectDay(dayNum) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Top
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = dayTextColor,
                                    style = TabularStyle
                                )

                                if (aggregate != null && aggregate.income > 0L) {
                                    Text(
                                        text = "+${formatCompactCalendarAmount(aggregate.income, isEn)}",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            if (sakuColors.isDark) Color(0xFF064E3B) else SakuEmeraldLight
                                        } else {
                                            SakuIncomeGreen
                                        },
                                        style = TabularStyle,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                                if (aggregate != null && aggregate.expense > 0L) {
                                    Text(
                                        text = "-${formatCompactCalendarAmount(aggregate.expense, isEn)}",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            if (sakuColors.isDark) Color(0xFF7F1D1D) else Color(0xFFFCA5A5)
                                        } else {
                                            SakuExpenseRed
                                        },
                                        style = TabularStyle,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        }
                    }
                }
            }
        }

        // Selected day summary bar
        if (selectedDay != null) {
            val dayAgg = dailyTotals[selectedDay] ?: DayAggregate()
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(sakuColors.trackBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$selectedDay $monthShortName $year",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title
                    )
                    Text(
                        text = "+${formatLedgerAmount(dayAgg.income)}  •  -${formatLedgerAmount(dayAgg.expense)}",
                        fontSize = 11.sp,
                        color = sakuColors.textSecondary,
                        style = TabularStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = strings.homeLedgerUi.showAllDays,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClearSelectedDay)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

// ==========================================
// 3. DAILY GROUPED TRANSACTION LEDGER
// ==========================================
@Composable
private fun LedgerLazyList(
    dayGroups: List<DailyLedgerGroup>,
    monthShortName: String,
    selectedYear: Int,
    hasActiveFilter: Boolean,
    isEn: Boolean,
    onTransactionClick: (TransactionItem) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (dayGroups.isEmpty()) {
        Box(
            modifier = modifier
                .background(sakuColors.surface)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            LedgerEmptyState(
                hasActiveFilter = hasActiveFilter,
                isEn = isEn,
                onResetFilters = onResetFilters
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.background(sakuColors.surface),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            dayGroups.forEach { group ->
                item(key = "expanded_day_${selectedYear}_${monthShortName}_${group.dayOfMonth}") {
                    DailyLedgerSection(
                        group = group,
                        monthShortName = monthShortName,
                        onTransactionClick = onTransactionClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyLedgerSection(
    group: DailyLedgerGroup,
    monthShortName: String,
    onTransactionClick: (TransactionItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val stripBg = if (sakuColors.isDark) Color(0xFF0C1D16) else sakuColors.background

    Column(modifier = Modifier.fillMaxWidth()) {
        // Day Summary Strip matching the reference screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(stripBg)
                .padding(horizontal = 16.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${group.dayOfMonth} $monthShortName  ${group.weekdayLabel}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary,
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.width(8.dp))

            val summaryText = buildList {
                if (group.totalExpense > 0L) {
                    add("${strings.monthlyExpense}: ${formatLedgerAmount(group.totalExpense)}")
                }
                if (group.totalIncome > 0L) {
                    add("${strings.monthlyIncome}: ${formatLedgerAmount(group.totalIncome)}")
                }
            }.joinToString("  ")

            if (summaryText.isNotEmpty()) {
                AutoFitSingleLineText(
                    text = summaryText,
                    color = sakuColors.textSecondary,
                    maxFontSize = 11.sp,
                    minFontSize = 8.5.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(sakuColors.border)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sakuColors.surface)
        ) {
            group.transactions.forEachIndexed { index, tx ->
                LedgerTransactionRow(
                    item = tx,
                    onClick = { onTransactionClick(tx) }
                )
                if (index < group.transactions.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 66.dp)
                            .height(1.dp)
                            .background(sakuColors.divider)
                    )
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

@Composable
private fun LedgerTransactionRow(
    item: TransactionItem,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current

    val (badgeBg, iconTint) = when {
        !item.isExpense || item.categoryType == CategoryType.INCOME ->
            Pair(if (sakuColors.isDark) Color(0xFF163E2F) else SakuMint, SakuIncomeGreen)
        item.categoryType == CategoryType.FOOD -> Pair(SakuAmberBg, SakuAmber)
        item.categoryType == CategoryType.TRANSPORT -> Pair(SakuBlueBg, SakuBlue)
        item.categoryType == CategoryType.ENTERTAINMENT -> Pair(SakuPurpleBg, SakuPurple)
        else -> Pair(sakuColors.pillBg, sakuColors.primary)
    }

    val formattedAmount = if (item.isExpense) {
        "-${formatLedgerAmount(abs(item.amount))}"
    } else {
        formatLedgerAmount(abs(item.amount))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(badgeBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.forCategoryType(item.categoryType)),
                    contentDescription = item.title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = strings.localizeTransactionTitle(item.title),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = formattedAmount,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Normal,
            color = if (item.isExpense) SakuExpenseRed else SakuIncomeGreen,
            style = TabularStyle,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun LedgerEmptyState(
    hasActiveFilter: Boolean,
    isEn: Boolean,
    onResetFilters: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(sakuColors.pillBg, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.History),
                contentDescription = null,
                tint = sakuColors.primary,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (isEn) "No records" else "Tidak ada catatan",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = sakuColors.textSecondary,
            textAlign = TextAlign.Center
        )

        if (hasActiveFilter) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(sakuColors.pillBg)
                    .clickable(onClick = onResetFilters)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.resetFilterBtn,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.pillText
                )
            }
        }
    }
}

// ==========================================
// 4. QUICK MENU BOTTOM SHEET (HAMBURGER)
// ==========================================
@Composable
private fun QuickMenuSheetContent(
    userName: String,
    totalAssetBalance: Long,
    onScanClick: () -> Unit,
    onAssetsClick: () -> Unit,
    onCreatePocketClick: () -> Unit,
    onPocketsClick: () -> Unit,
    onExcelClick: () -> Unit,
    onBrandInfoClick: () -> Unit
) {
    val context = LocalContext.current
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val profileImagePath by appPreferences.profileImagePath.collectAsState(initial = null)
    val avatarBitmap = ImageUtils.rememberProfileBitmap(profileImagePath)
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val trimmedName = userName.trim()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Greeting & Active Total Balance Snapshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(sakuColors.trackBg)
                .clickable(onClick = onBrandInfoClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SakuDarkGreen),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (trimmedName.isNotEmpty()) {
                    Text(
                        text = trimmedName.take(1).uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                } else {
                    Icon(
                        painter = painterResource(id = SakuIcons.Profile),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (trimmedName.isNotEmpty()) trimmedName else if (isEn) "SAKU User" else "Sahabat SAKU",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${strings.totalBalance}: ${formatRupiah(totalAssetBalance)}",
                    fontSize = 12.sp,
                    color = sakuColors.textSecondary,
                    style = TabularStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                painter = painterResource(id = SakuIcons.ChevronRight),
                contentDescription = null,
                tint = sakuColors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        // 2x2 Quick Shortcuts Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickMenuTile(
                    label = strings.actionScanReceipt,
                    iconRes = SakuIcons.ScanOcr,
                    onClick = onScanClick,
                    modifier = Modifier.weight(1f)
                )
                QuickMenuTile(
                    label = strings.actionMyAssets,
                    iconRes = SakuIcons.AssetBank,
                    onClick = onAssetsClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickMenuTile(
                    label = strings.actionCreatePocket,
                    iconRes = SakuIcons.Pockets,
                    onClick = onCreatePocketClick,
                    modifier = Modifier.weight(1f)
                )
                QuickMenuTile(
                    label = strings.actionExcelRecap,
                    iconRes = SakuIcons.Excel,
                    onClick = onExcelClick,
                    modifier = Modifier.weight(1f)
                )
            }
            QuickMenuTile(
                label = strings.myPocketsSection,
                iconRes = SakuIcons.Pockets,
                onClick = onPocketsClick,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun QuickMenuTile(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(sakuColors.surfaceVariant)
            .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(sakuColors.iconBoxBg, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = sakuColors.iconBoxTint,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = sakuColors.textDark,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp
        )
    }
}

// ==========================================
// 4B. MONTH & YEAR PICKER DIALOG (2026 / Des)
// ==========================================
@Composable
private fun MonthYearPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    currentYear: Int,
    currentMonth: Int,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val shortMonths = remember(isEn) { SakuDateUtils.monthShortNames(isEn) }
    val fullMonths = remember(isEn) { SakuDateUtils.monthFullNames(isEn) }

    var tempYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    var tempMonth by remember(initialMonth) { mutableIntStateOf(initialMonth.coerceIn(1, 12)) }
    var showYearMenu by remember { mutableStateOf(false) }

    val yearOptions = remember(currentYear) { ((currentYear - 5)..(currentYear + 2)).toList() }
    val titleText = "${fullMonths[(tempMonth - 1).coerceIn(0, 11)]} $tempYear"
    val selectedTextColor = if (sakuColors.isDark) Color(0xFF062217) else Color.White
    val currentSelectedRingColor = if (sakuColors.isDark) Color(0xFFA7F3D0) else Color(0xFF0A2B20)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = sakuColors.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                // Header: e.g. "Desember 2026" or "November 2026"
                Text(
                    text = titleText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.textDark,
                    textAlign = TextAlign.Center,
                    style = TabularStyle,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Year Dropdown + Prev/Next Year Arrows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showYearMenu = true }
                                .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tempYear.toString(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = sakuColors.textSecondary,
                                style = TabularStyle
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = sakuColors.textDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showYearMenu,
                            onDismissRequest = { showYearMenu = false },
                            containerColor = sakuColors.surface
                        ) {
                            yearOptions.forEach { yr ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = yr.toString(),
                                            fontWeight = if (yr == tempYear) FontWeight.Bold else FontWeight.Normal,
                                            color = if (yr == tempYear) sakuColors.primary else sakuColors.textDark,
                                            style = TabularStyle
                                        )
                                    },
                                    onClick = {
                                        tempYear = yr
                                        showYearMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { tempYear -= 1 },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronLeft),
                                contentDescription = if (isEn) "Previous year" else "Tahun sebelumnya",
                                tint = sakuColors.textDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { tempYear += 1 },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronRight),
                                contentDescription = if (isEn) "Next year" else "Tahun berikutnya",
                                tint = sakuColors.textDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4x3 Month Grid (airy vertical rhythm matching reference screenshots)
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 4) {
                                val monthIndex = row * 4 + col + 1
                                val isSelected = tempMonth == monthIndex
                                val isCurrentRealMonth = tempYear == currentYear && monthIndex == currentMonth

                                val pillBg = if (isSelected) sakuColors.primary else Color.Transparent
                                val borderMod = when {
                                    isSelected && isCurrentRealMonth ->
                                        Modifier.border(1.4.dp, currentSelectedRingColor, RoundedCornerShape(50))
                                    !isSelected && isCurrentRealMonth ->
                                        Modifier.border(1.2.dp, sakuColors.primary, RoundedCornerShape(50))
                                    else -> Modifier
                                }
                                val textColor = if (isSelected) selectedTextColor else sakuColors.textDark

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(pillBg)
                                        .then(borderMod)
                                        .clickable { tempMonth = monthIndex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortMonths[monthIndex - 1],
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Bottom Actions: Batalkan | Konfirmasi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Cancel" else "Batalkan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = sakuColors.primary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onConfirm(tempYear, tempMonth) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Confirm" else "Konfirmasi",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = sakuColors.primary
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. SHARED AUTO-FIT TEXT & FORMATTERS
// ==========================================
@Composable
internal fun AutoFitSingleLineText(
    text: String,
    color: Color,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    fontWeight: FontWeight,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        val density = LocalDensity.current
        val fittedFontSize = remember(
            text,
            maxWidthPx,
            maxFontSize,
            minFontSize,
            fontWeight,
            letterSpacing,
            density.density,
            density.fontScale
        ) {
            if (maxWidthPx == Constraints.Infinity || maxWidthPx <= 0) {
                maxFontSize
            } else {
                var sizeSp = maxFontSize.value
                val minSp = minFontSize.value
                while (sizeSp > minSp) {
                    val measured = textMeasurer.measure(
                        text = text,
                        style = TextStyle(
                            fontSize = sizeSp.sp,
                            fontWeight = fontWeight,
                            letterSpacing = letterSpacing,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        constraints = Constraints(maxWidth = maxWidthPx)
                    )
                    if (!measured.didOverflowWidth) break
                    sizeSp = (sizeSp - 0.5f).coerceAtLeast(minSp)
                }
                sizeSp.sp
            }
        }

        Text(
            text = text,
            fontSize = fittedFontSize,
            fontWeight = fontWeight,
            color = color,
            letterSpacing = letterSpacing,
            textAlign = textAlign,
            style = TabularStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = if (textAlign != TextAlign.Start) Modifier.fillMaxWidth() else Modifier
        )
    }
}

internal fun formatCompactRupiah(amount: Long, isEn: Boolean): String {
    val prefix = if (amount < 0) "-Rp " else "Rp "
    val absAmount = abs(amount)
    return when {
        absAmount >= 1_000_000L -> {
            val whole = absAmount / 1_000_000L
            val remainderTenths = (absAmount % 1_000_000L) / 100_000L
            val suffix = if (isEn) "M" else " Jt"
            if (remainderTenths > 0) {
                val sep = if (isEn) "." else ","
                "$prefix$whole$sep$remainderTenths$suffix"
            } else {
                "$prefix$whole$suffix"
            }
        }
        absAmount >= 1_000L -> {
            val suffix = if (isEn) "k" else "rb"
            "$prefix${absAmount / 1_000L}$suffix"
        }
        else -> "$prefix$absAmount"
    }
}

private fun formatCompactCalendarAmount(amount: Long, isEn: Boolean): String {
    val absAmount = abs(amount)
    return when {
        absAmount >= 1_000_000L -> {
            val whole = absAmount / 1_000_000L
            val tenths = (absAmount % 1_000_000L) / 100_000L
            val suffix = if (isEn) "m" else "jt"
            if (tenths > 0) "$whole,$tenths$suffix" else "$whole$suffix"
        }
        absAmount >= 1_000L -> {
            val suffix = if (isEn) "k" else "rb"
            "${absAmount / 1_000L}$suffix"
        }
        else -> absAmount.toString()
    }
}

fun formatLedgerAmount(amount: Long): String {
    val isNegative = amount < 0
    val absAmount = abs(amount)
    val formatted = String.format("%,d", absAmount).replace(',', '.')
    return if (isNegative) "-$formatted" else formatted
}

fun formatRupiah(amount: Long): String {
    val isNegative = amount < 0
    val absAmount = abs(amount)
    val formatted = String.format("%,d", absAmount).replace(',', '.')
    return if (isNegative) "-Rp $formatted" else "Rp $formatted"
}

// ==========================================
// 6. BOTTOM NAVIGATION BAR & ELEVATED FAB
// ==========================================
@Composable
fun SakuBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .align(Alignment.BottomCenter),
            color = sakuColors.bottomNavBg,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(sakuColors.bottomNavBorder)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .height(68.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Item 0: Riwayat
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navHome,
                        iconRes = SakuIcons.History,
                        isSelected = selectedTab == 0,
                        onClick = { onTabSelected(0) }
                    )

                    // Item 1: Grafik
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navCharts,
                        iconRes = SakuIcons.Charts,
                        isSelected = selectedTab == 1,
                        onClick = { onTabSelected(1) }
                    )

                    // Slot 2: Center Slot for FAB + "Tambah" Label
                    val isAddSelected = selectedTab == 4
                    val addActiveColor = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onFabClick)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Spacer(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.navAdd,
                            fontSize = 11.sp,
                            fontWeight = if (isAddSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = addActiveColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Item 2: Laporan
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navReport,
                        iconRes = SakuIcons.Reports,
                        isSelected = selectedTab == 2,
                        onClick = { onTabSelected(2) }
                    )

                    // Item 3: Profil
                    BottomNavItem(
                        modifier = Modifier.weight(1f),
                        label = strings.navProfile,
                        iconRes = SakuIcons.Profile,
                        isSelected = selectedTab == 3,
                        onClick = { onTabSelected(3) }
                    )
                }

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsBottomHeight(WindowInsets.navigationBars)
                )
            }
        }

        val isAddActive = selectedTab == 4
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .size(48.dp)
                .shadow(
                    elevation = if (isAddActive) 8.dp else 6.dp,
                    shape = CircleShape,
                    spotColor = Color(0x35114232)
                )
                .background(
                    when {
                        isAddActive && !sakuColors.isDark -> SakuEmerald
                        sakuColors.isDark -> SakuEmerald
                        else -> SakuDarkGreen
                    },
                    CircleShape
                )
                .border(
                    width = 3.5.dp,
                    color = if (isAddActive && sakuColors.isDark) SakuEmeraldLight else sakuColors.fabBorder,
                    shape = CircleShape
                )
                .clip(CircleShape)
                .clickable(onClick = onFabClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.Add),
                contentDescription = strings.navAdd,
                tint = if (sakuColors.isDark) Color(0xFF0F241C) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun BottomNavItem(
    label: String,
    @DrawableRes iconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (sakuColors.isDark) SakuEmeraldLight else SakuDarkGreen
    val inactiveColor = sakuColors.textMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            tint = if (isSelected) activeColor else inactiveColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) activeColor else inactiveColor
        )
    }
}

// ==========================================
// 7. SAKU BRAND & ABOUT DIALOG
// ==========================================
@Composable
fun SakuBrandInfoDialog(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = sakuColors.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.saku_app_icon),
                    contentDescription = "SAKU App Icon",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "SAKU",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = strings.brandDialogSubtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SakuEmerald,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.brandDialogDesc,
                    fontSize = 13.sp,
                    color = sakuColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sakuColors.pillBg, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = strings.brandDialogVersion,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.pillText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = strings.close,
                    color = sakuColors.title,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// ==========================================
// 8. PREVIEWS FOR ANDROID STUDIO
// ==========================================
@Preview(
    name = "SAKU Riwayat - Phone Light",
    showBackground = true,
    device = Devices.PIXEL_7,
    showSystemUi = true
)
@Composable
fun SakuDashboardPreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Riwayat - Dark Mode",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun SakuDashboardDarkPreview() {
    SAKUTheme(darkTheme = true) {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Riwayat - Small Phone & Large Font",
    showBackground = true,
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.4f
)
@Composable
fun SakuDashboardSmallFontPreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Riwayat - Landscape",
    showBackground = true,
    widthDp = 800,
    heightDp = 412
)
@Composable
fun SakuDashboardLandscapePreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}

@Preview(
    name = "SAKU Riwayat - Tablet Expanded",
    showBackground = true,
    device = Devices.PIXEL_TABLET
)
@Composable
fun SakuDashboardTabletPreview() {
    SAKUTheme {
        DashboardContent(
            data = DashboardSummary()
        )
    }
}
