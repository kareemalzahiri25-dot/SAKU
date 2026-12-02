package com.saku.app.ui.reports

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.saku.app.TransactionDetail
import com.saku.app.data.CategoryType
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.ExportFormat
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.localization.localizeTransactionTitle
import com.saku.app.data.localization.reportsUi
import com.saku.app.data.toDetail
import com.saku.app.util.SakuDateUtils
import com.saku.app.util.SakuExcelExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.ui.theme.SakuMint
import com.saku.app.ui.theme.SakuPurple
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot

private val monthShortNamesId = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

private data class TxFilterOption(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val activeBg: Color,
    val activeContent: Color
)
private val monthFullNamesId = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
private val monthShortNamesEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val monthFullNamesEn = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToPockets: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    onTransactionClick: (TransactionDetail) -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val resolvedRepository = remember(dataRepository, context) {
        if (dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val nowCal = remember { Calendar.getInstance() }
    val currentYear = remember(nowCal) { nowCal.get(Calendar.YEAR) }
    val currentMonth = remember(nowCal) { nowCal.get(Calendar.MONTH) + 1 }

    // 1. Rentang Waktu Laporan State (berbasis tanggal perangkat)
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) } // 1-12
    var periodTab by remember { mutableIntStateOf(1) } // 0 = Mingguan, 1 = Bulanan, 2 = Tahunan, 3 = Kustom
    var showPeriodPicker by remember { mutableStateOf(false) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportScopeFiltered by remember { mutableStateOf(false) }
    var selectedExportFormat by remember { mutableStateOf(ExportFormat.XLSX) }
    var selectedCategoryName by remember { mutableStateOf<String?>(null) }
    var showCategoryDetailSheet by remember { mutableStateOf(false) }

    val initialMonthBounds = remember(currentYear, currentMonth) {
        SakuDateUtils.monthDateBoundsMillis(currentYear, currentMonth)
    }
    var customStartMillis by remember { mutableStateOf(initialMonthBounds.first) }
    var customEndMillis by remember { mutableStateOf(initialMonthBounds.second) }

    val weeksInSelectedMonth = remember(selectedYear, selectedMonth, isEn) {
        SakuDateUtils.weeksInMonth(selectedYear, selectedMonth, isEn)
    }
    var selectedWeekIndex by remember {
        mutableIntStateOf(
            SakuDateUtils.defaultWeekIndexForMonth(
                SakuDateUtils.weeksInMonth(currentYear, currentMonth, isEn)
            )
        )
    }
    val clampedWeekIndex = selectedWeekIndex.coerceIn(0, (weeksInSelectedMonth.size - 1).coerceAtLeast(0))
    val activeWeekWindow = weeksInSelectedMonth.getOrElse(clampedWeekIndex) {
        SakuDateUtils.WeekWindow(0L, Long.MAX_VALUE, "")
    }

    // 2. Sorting & Filter State
    var selectedTxFilter by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = Pengeluaran, 2 = Pemasukan
    var sortCategoriesDesc by remember { mutableStateOf(true) } // Sort category breakdown by amount

    val allTransactions by resolvedRepository.allTransactions.collectAsState()

    val monthFullName = if (isEn) monthFullNamesEn[selectedMonth - 1] else monthFullNamesId[selectedMonth - 1]
    val monthBounds = remember(selectedYear, selectedMonth) {
        SakuDateUtils.monthDateBoundsMillis(selectedYear, selectedMonth)
    }
    val periodLabel = when (periodTab) {
        0 -> activeWeekWindow.label
        2 -> if (isEn) "Year $selectedYear" else "Tahun $selectedYear"
        3 -> SakuDateUtils.formatDateRangeShort(customStartMillis, customEndMillis, isEn)
        else -> "$monthFullName $selectedYear"
    }
    val dateRangeSubLabel = when (periodTab) {
        0 -> activeWeekWindow.label
        2 -> if (isEn) "1 Jan - 31 Dec $selectedYear" else "1 Jan - 31 Des $selectedYear"
        3 -> "${SakuDateUtils.daysBetweenInclusive(customStartMillis, customEndMillis)} ${if (isEn) "days" else "hari"}"
        else -> SakuDateUtils.formatDateRangeShort(monthBounds.first, monthBounds.second, isEn)
    }
    val isCurrentPeriod = when (periodTab) {
        0 -> System.currentTimeMillis() in activeWeekWindow.startMillis..activeWeekWindow.endMillis
        1 -> selectedYear == currentYear && selectedMonth == currentMonth
        2 -> selectedYear == currentYear
        else -> false
    }

    // Dynamic Filter by Period (timestampMillis nyata)
    val periodTransactions = remember(
        allTransactions,
        periodTab,
        selectedMonth,
        selectedYear,
        activeWeekWindow,
        customStartMillis,
        customEndMillis
    ) {
        filterTransactionsForPeriod(
            allTransactions = allTransactions,
            periodTab = periodTab,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            weekWindow = activeWeekWindow,
            customStartMillis = customStartMillis,
            customEndMillis = customEndMillis
        )
    }

    val expenseTransactions = periodTransactions.filter { it.isExpense }
    val totalExpense = expenseTransactions.sumOf { abs(it.amount) }
    val totalIncome = periodTransactions.filter { !it.isExpense }.sumOf { it.amount }

    // Category Breakdown Calculation
    val foodExpense = expenseTransactions.filter { it.categoryType == CategoryType.FOOD }.sumOf { abs(it.amount) }
    val transportExpense = expenseTransactions.filter { it.categoryType == CategoryType.TRANSPORT }.sumOf { abs(it.amount) }
    val entertainmentExpense = expenseTransactions.filter { it.categoryType == CategoryType.ENTERTAINMENT }.sumOf { abs(it.amount) }
    val billsExpense = expenseTransactions.filter {
        it.categoryType != CategoryType.FOOD &&
        it.categoryType != CategoryType.TRANSPORT &&
        it.categoryType != CategoryType.ENTERTAINMENT &&
        it.categoryType != CategoryType.INCOME
    }.sumOf { abs(it.amount) }

    // Accurate Percentages without rounding bug (0 rupiah stays 0%)
    val baseExpense = if (totalExpense > 0L) totalExpense.toDouble() else 1.0
    val foodPct = if (foodExpense > 0L) Math.round((foodExpense.toDouble() / baseExpense) * 100).toInt() else 0
    val transportPct = if (transportExpense > 0L) Math.round((transportExpense.toDouble() / baseExpense) * 100).toInt() else 0
    val entertainmentPct = if (entertainmentExpense > 0L) Math.round((entertainmentExpense.toDouble() / baseExpense) * 100).toInt() else 0
    val billsPct = if (billsExpense > 0L) (100 - foodPct - transportPct - entertainmentPct).coerceAtLeast(0) else 0

    // Category Proportions Data (shared between summary card and detail sheet)
    val catFood = if (isEn) "Food & Beverage" else "Makan & Minum"
    val catTrans = if (isEn) "Transportation" else "Transportasi"
    val catFun = if (isEn) "Entertainment" else "Keinginan & Hiburan"
    val catBills = if (isEn) "Bills & Utilities" else "Tagihan & Lainnya"

    // Filtered Transactions for the bottom list (respecting type filter AND optional category tap)
    val filteredTransactions = remember(periodTransactions, selectedTxFilter, selectedCategoryName, catFood, catTrans, catFun, catBills) {
        val byType = when (selectedTxFilter) {
            1 -> periodTransactions.filter { it.isExpense }
            2 -> periodTransactions.filter { !it.isExpense }
            else -> periodTransactions
        }
        when (selectedCategoryName) {
            catFood -> byType.filter { it.isExpense && it.categoryType == CategoryType.FOOD }
            catTrans -> byType.filter { it.isExpense && it.categoryType == CategoryType.TRANSPORT }
            catFun -> byType.filter { it.isExpense && it.categoryType == CategoryType.ENTERTAINMENT }
            catBills -> byType.filter {
                it.isExpense &&
                    it.categoryType != CategoryType.FOOD &&
                    it.categoryType != CategoryType.TRANSPORT &&
                    it.categoryType != CategoryType.ENTERTAINMENT &&
                    it.categoryType != CategoryType.INCOME
            }
            else -> byType
        }
    }

    // Adaptive daily average
    val daysInPeriod = when (periodTab) {
        0 -> 7
        2 -> 365
        3 -> SakuDateUtils.daysBetweenInclusive(customStartMillis, customEndMillis)
        else -> Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, (selectedMonth - 1).coerceIn(0, 11))
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val dailyAverage = if (expenseTransactions.isNotEmpty()) totalExpense / daysInPeriod else 0L

    val hasActiveSubFilter = selectedTxFilter != 0 || selectedCategoryName != null
    val activeSubFilterSummary = buildString {
        when (selectedTxFilter) {
            1 -> append(strings.filterExpense)
            2 -> append(strings.filterIncome)
            else -> append(strings.filterAll)
        }
        if (selectedCategoryName != null) {
            append(" • ")
            append(selectedCategoryName)
        }
    }

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(SakuExcelExporter.MIME_XLSX)
    ) { targetUri ->
        if (targetUri != null) {
            val exportList = if (exportScopeFiltered && hasActiveSubFilter) filteredTransactions else periodTransactions
            val scopeText = if (exportScopeFiltered && hasActiveSubFilter) activeSubFilterSummary else strings.reportsUi.exportScopeAllInPeriod
            val metadata = SakuExcelExporter.ExportMetadata(
                periodLabel = periodLabel,
                dateRangeText = dateRangeSubLabel,
                scopeLabel = scopeText,
                daysInPeriod = daysInPeriod,
                isEn = isEn
            )
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    resolvedRepository.writeTransactionsExportToUri(
                        context = context,
                        targetUri = targetUri,
                        format = ExportFormat.XLSX,
                        transactions = exportList,
                        metadata = metadata
                    )
                }
                isExporting = false
                if (ok) {
                    showExportSheet = false
                    snackbarHostState.showSnackbar(
                        if (isEn) "Excel (.xlsx) report saved successfully."
                        else "Laporan Excel (.xlsx) berhasil disimpan."
                    )
                } else {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Failed to save Excel report."
                        else "Gagal menyimpan laporan Excel."
                    )
                }
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(SakuExcelExporter.MIME_CSV)
    ) { targetUri ->
        if (targetUri != null) {
            val exportList = if (exportScopeFiltered && hasActiveSubFilter) filteredTransactions else periodTransactions
            val scopeText = if (exportScopeFiltered && hasActiveSubFilter) activeSubFilterSummary else strings.reportsUi.exportScopeAllInPeriod
            val metadata = SakuExcelExporter.ExportMetadata(
                periodLabel = periodLabel,
                dateRangeText = dateRangeSubLabel,
                scopeLabel = scopeText,
                daysInPeriod = daysInPeriod,
                isEn = isEn
            )
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    resolvedRepository.writeTransactionsExportToUri(
                        context = context,
                        targetUri = targetUri,
                        format = ExportFormat.CSV,
                        transactions = exportList,
                        metadata = metadata
                    )
                }
                isExporting = false
                if (ok) {
                    showExportSheet = false
                    snackbarHostState.showSnackbar(
                        if (isEn) "CSV report saved successfully."
                        else "Laporan CSV berhasil disimpan."
                    )
                } else {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Failed to save CSV report."
                        else "Gagal menyimpan laporan CSV."
                    )
                }
            }
        }
    }

    val rawCategories = listOf(
        CategoryBreakdownData(catFood, foodExpense, foodPct, SakuAmber),
        CategoryBreakdownData(catTrans, transportExpense, transportPct, SakuBlue),
        CategoryBreakdownData(catFun, entertainmentExpense, entertainmentPct, SakuExpenseRed),
        CategoryBreakdownData(catBills, billsExpense, billsPct, SakuPurple)
    )
    val categories = if (sortCategoriesDesc) {
        rawCategories.sortedByDescending { it.amount }
    } else {
        rawCategories.sortedBy { it.amount }
    }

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

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==========================================
            // 1. TOP BAR: Title + Export Action
            // ==========================================
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.reportsTitle,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        val exportBtnLabel = if (adaptive.isNarrowPhone) strings.reportsUi.exportShortBtn else strings.exportExcelBtn
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(sakuColors.pillBg)
                                .border(1.dp, sakuColors.primary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable {
                                    exportScopeFiltered = false
                                    showExportSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Excel),
                                contentDescription = strings.exportExcelBtn,
                                tint = sakuColors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = exportBtnLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 2. UNIFIED DATE FILTER CARD: Mode Tabs + Stepper + Quick Reset
            // ==========================================
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    UnifiedPeriodFilterCard(
                        periodTab = periodTab,
                        periodLabel = periodLabel,
                        dateRangeSubLabel = dateRangeSubLabel,
                        txCount = periodTransactions.size,
                        isCurrentPeriod = isCurrentPeriod,
                        customStartMillis = customStartMillis,
                        customEndMillis = customEndMillis,
                        isEn = isEn,
                        onSelectPeriodTab = { newTab ->
                            periodTab = newTab
                        },
                        onStepPrevious = {
                            when (periodTab) {
                                0 -> {
                                    val (y, m, w) = SakuDateUtils.shiftWeekAcrossMonths(
                                        year = selectedYear,
                                        month1To12 = selectedMonth,
                                        weekIndex = clampedWeekIndex,
                                        deltaWeeks = -1,
                                        isEn = isEn
                                    )
                                    selectedYear = y
                                    selectedMonth = m
                                    selectedWeekIndex = w
                                }
                                1 -> {
                                    val (y, m) = SakuDateUtils.shiftMonth(selectedYear, selectedMonth, -1)
                                    selectedYear = y
                                    selectedMonth = m
                                }
                                2 -> {
                                    selectedYear -= 1
                                }
                            }
                        },
                        onStepNext = {
                            when (periodTab) {
                                0 -> {
                                    val (y, m, w) = SakuDateUtils.shiftWeekAcrossMonths(
                                        year = selectedYear,
                                        month1To12 = selectedMonth,
                                        weekIndex = clampedWeekIndex,
                                        deltaWeeks = 1,
                                        isEn = isEn
                                    )
                                    selectedYear = y
                                    selectedMonth = m
                                    selectedWeekIndex = w
                                }
                                1 -> {
                                    val (y, m) = SakuDateUtils.shiftMonth(selectedYear, selectedMonth, 1)
                                    selectedYear = y
                                    selectedMonth = m
                                }
                                2 -> {
                                    selectedYear += 1
                                }
                            }
                        },
                        onOpenPicker = { showPeriodPicker = true },
                        onJumpToCurrent = {
                            selectedYear = currentYear
                            selectedMonth = currentMonth
                            val currentWeeks = SakuDateUtils.weeksInMonth(currentYear, currentMonth, isEn)
                            selectedWeekIndex = SakuDateUtils.defaultWeekIndexForMonth(currentWeeks)
                            if (periodTab == 3) {
                                val (s, e) = SakuDateUtils.monthDateBoundsMillis(currentYear, currentMonth)
                                customStartMillis = s
                                customEndMillis = e
                            }
                        }
                    )
                }
            }

            // ==========================================
            // 3 & 4. TREND BAR CHART + CATEGORY BREAKDOWN (2 columns on expanded screens)
            // ==========================================
            if (adaptive.isExpanded) {
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            TotalExpenseTrendCard(
                                periodTab = periodTab,
                                totalExpense = totalExpense,
                                totalIncome = totalIncome,
                                dailyAverage = dailyAverage,
                                dailyAverageLabel = strings.dailyAverageLabel,
                                incomeLabel = strings.income,
                                allTransactions = allTransactions,
                                selectedYear = selectedYear,
                                selectedMonth = selectedMonth,
                                weekWindow = activeWeekWindow,
                                customStartMillis = customStartMillis,
                                customEndMillis = customEndMillis,
                                isEn = isEn,
                                modifier = Modifier.weight(1f)
                            )
                            CategoryBreakdownCard(
                                title = strings.expenseByCategoryTitle,
                                categories = categories,
                                totalExpense = totalExpense,
                                isEn = isEn,
                                sortCategoriesDesc = sortCategoriesDesc,
                                selectedCategoryName = selectedCategoryName,
                                onToggleSort = { sortCategoriesDesc = !sortCategoriesDesc },
                                onSelectCategory = { tappedName ->
                                    selectedCategoryName = if (selectedCategoryName == tappedName) null else tappedName
                                },
                                onViewDetail = { showCategoryDetailSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        TotalExpenseTrendCard(
                            periodTab = periodTab,
                            totalExpense = totalExpense,
                            totalIncome = totalIncome,
                            dailyAverage = dailyAverage,
                            dailyAverageLabel = strings.dailyAverageLabel,
                            incomeLabel = strings.income,
                            allTransactions = allTransactions,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            weekWindow = activeWeekWindow,
                            customStartMillis = customStartMillis,
                            customEndMillis = customEndMillis,
                            isEn = isEn
                        )
                    }
                }

                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        CategoryBreakdownCard(
                            title = strings.expenseByCategoryTitle,
                            categories = categories,
                            totalExpense = totalExpense,
                            isEn = isEn,
                            sortCategoriesDesc = sortCategoriesDesc,
                            selectedCategoryName = selectedCategoryName,
                            onToggleSort = { sortCategoriesDesc = !sortCategoriesDesc },
                            onSelectCategory = { tappedName ->
                                selectedCategoryName = if (selectedCategoryName == tappedName) null else tappedName
                            },
                            onViewDetail = { showCategoryDetailSheet = true }
                        )
                    }
                }
            }

            // ==========================================
            // 5. RINCIAN TRANSAKSI & FILTERED LIST
            // ==========================================
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.transactionDetailTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${filteredTransactions.size} ${if (isEn) "Transactions" else "Transaksi"}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = sakuColors.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Standard Filter Pills with Vector Icons
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val yellowFilter = Color(0xFFEAB308)
                        val brightGreenFilter = Color(0xFF22C55E)
                        val filterOptions = listOf(
                            TxFilterOption(strings.filterAll, Icons.AutoMirrored.Outlined.FormatListBulleted, yellowFilter, Color(0xFF142921)),
                            TxFilterOption(strings.filterExpense, Icons.Outlined.NorthEast, SakuExpenseRed, Color.White),
                            TxFilterOption(strings.filterIncome, Icons.Outlined.SouthWest, brightGreenFilter, Color.White)
                        )

                        filterOptions.forEachIndexed { index, option ->
                            val label = option.label
                            val icon = option.icon
                            val activeBg = option.activeBg
                            val activeContent = option.activeContent
                            val isSelected = selectedTxFilter == index

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) activeBg else sakuColors.surface)
                                    .border(
                                        1.dp,
                                        if (isSelected) activeBg else activeBg.copy(alpha = 0.5f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedTxFilter = index }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) activeContent else activeBg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) activeContent else sakuColors.chipInactiveText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedCategoryName != null) {
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(sakuColors.pillBg)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (isEn) "Category filter" else "Filter kategori"}: $selectedCategoryName",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.pillText,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEn) "Reset" else "Reset",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.title,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedCategoryName = null }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Grouped Transactions Container
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        if (filteredTransactions.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isEn) "No transactions found in this period" else "Belum ada transaksi di periode ini",
                                    fontSize = 13.sp,
                                    color = sakuColors.textSecondary
                                )
                            }
                        } else {
                            // Group by date text (e.g. "22 Nov 2026", "20 Nov 2026", etc.)
                            val grouped = filteredTransactions.groupBy { tx ->
                                tx.dateText.substringBefore(",")
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                grouped.forEach { (dateHeader, txsInDate) ->
                                    Column {
                                        // Date Header Badge
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(sakuColors.trackBg)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = dateHeader,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sakuColors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Items for this date
                                        txsInDate.forEachIndexed { idx, tx ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onTransactionClick(tx.toDetail()) }
                                                    .padding(vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    val (bgColor, iconColor) = when (tx.categoryType) {
                                                        CategoryType.FOOD -> Pair(SakuAmberBg, SakuAmber)
                                                        CategoryType.TRANSPORT -> Pair(SakuBlueBg, SakuBlue)
                                                        CategoryType.INCOME -> Pair(SakuMint, SakuEmerald)
                                                        else -> Pair(sakuColors.trackBg, sakuColors.primary)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .background(bgColor, RoundedCornerShape(10.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = SakuIcons.forCategoryType(tx.categoryType)),
                                                            contentDescription = null,
                                                            tint = iconColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column {
                                                        Text(
                                                            text = strings.localizeTransactionTitle(tx.title),
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = sakuColors.title,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            // Pocket / Source Tag chip
                                                            val sourceTagText = when {
                                                                tx.pocketName.isNotBlank() -> strings.localizePocketName(tx.pocketName)
                                                                tx.isDirectAssetExpense -> if (isEn) "Direct Asset" else "Langsung Aset"
                                                                else -> if (isEn) "Asset Account" else "Akun Aset"
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(4.dp))
                                                                    .background(sakuColors.trackBg)
                                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                                            ) {
                                                                Text(
                                                                    text = sourceTagText,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = sakuColors.textSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            val timePart = tx.dateText.substringAfter(",", "").trim()
                                                            if (timePart.isNotBlank()) {
                                                                Text(
                                                                    text = timePart,
                                                                    fontSize = 11.sp,
                                                                    color = sakuColors.textSecondary,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.width(10.dp))

                                                Text(
                                                    text = if (tx.isExpense) "-${formatRupiah(Math.abs(tx.amount))}" else "+${formatRupiah(tx.amount)}",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (tx.isExpense) SakuExpenseRed else SakuIncomeGreen,
                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }

                                            if (idx < txsInDate.lastIndex) {
                                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(sakuColors.border))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // ==========================================
    // 6. CATEGORY DETAIL MODAL BOTTOM SHEET
    // ==========================================
    if (showCategoryDetailSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategoryDetailSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sakuColors.surface
        ) {
            CategoryDetailSheet(
                title = strings.expenseByCategoryTitle,
                periodLabel = periodLabel,
                categories = categories,
                totalExpense = totalExpense,
                isEn = isEn,
                primaryColor = sakuColors.primary,
                trackColor = sakuColors.trackBg,
                titleColor = sakuColors.title,
                textDark = sakuColors.textDark,
                textSecondary = sakuColors.textSecondary,
                borderColor = sakuColors.border,
                onClose = { showCategoryDetailSheet = false }
            )
        }
    }

    // ==========================================
    // 7. CONTEXTUAL PERIOD PICKER MODAL BOTTOM SHEET
    // ==========================================
    if (showPeriodPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPeriodPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sakuColors.surface
        ) {
            PeriodPickerSheet(
                periodTab = periodTab,
                initialYear = selectedYear,
                initialMonth = selectedMonth,
                initialWeekIndex = clampedWeekIndex,
                customStartMillis = customStartMillis,
                customEndMillis = customEndMillis,
                allTransactions = allTransactions,
                isEn = isEn,
                onApplyWeek = { year, month, weekIdx ->
                    selectedYear = year
                    selectedMonth = month
                    selectedWeekIndex = weekIdx
                    showPeriodPicker = false
                    val chosen = SakuDateUtils.weeksInMonth(year, month, isEn).getOrNull(weekIdx)?.label.orEmpty()
                    if (chosen.isNotBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isEn) "Report filtered to $chosen" else "Laporan disaring ke $chosen"
                            )
                        }
                    }
                },
                onApplyMonth = { year, month ->
                    selectedYear = year
                    selectedMonth = month
                    val weeks = SakuDateUtils.weeksInMonth(year, month, isEn)
                    selectedWeekIndex = SakuDateUtils.defaultWeekIndexForMonth(weeks)
                    showPeriodPicker = false
                    scope.launch {
                        val mName = if (isEn) monthFullNamesEn[month - 1] else monthFullNamesId[month - 1]
                        snackbarHostState.showSnackbar(
                            if (isEn) "Report filtered to $mName $year" else "Laporan disaring ke $mName $year"
                        )
                    }
                },
                onApplyYear = { year ->
                    selectedYear = year
                    showPeriodPicker = false
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isEn) "Report filtered to year $year" else "Laporan disaring ke tahun $year"
                        )
                    }
                },
                onApplyCustomRange = { startMs, endMs ->
                    customStartMillis = startMs
                    customEndMillis = endMs
                    showPeriodPicker = false
                    val rangeLabel = SakuDateUtils.formatDateRangeShort(startMs, endMs, isEn)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (isEn) "Report filtered to $rangeLabel" else "Laporan disaring ke $rangeLabel"
                        )
                    }
                },
                onOpenCalendarRange = {
                    showPeriodPicker = false
                    showCustomDateDialog = true
                },
                onCancel = { showPeriodPicker = false }
            )
        }
    }

    // ==========================================
    // 8. MATERIAL 3 CUSTOM DATE RANGE DIALOG
    // ==========================================
    if (showCustomDateDialog) {
        CustomDateRangePickerDialog(
            initialStartMillis = customStartMillis,
            initialEndMillis = customEndMillis,
            isEn = isEn,
            onDismiss = { showCustomDateDialog = false },
            onConfirm = { startMs, endMs ->
                customStartMillis = startMs
                customEndMillis = endMs
                showCustomDateDialog = false
                val rangeLabel = SakuDateUtils.formatDateRangeShort(startMs, endMs, isEn)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Report filtered to $rangeLabel" else "Laporan disaring ke $rangeLabel"
                    )
                }
            }
        )
    }

    // ==========================================
    // 9. EXPORT REPORT (.XLSX / .CSV) BOTTOM SHEET
    // ==========================================
    if (showExportSheet) {
        val exportList = if (exportScopeFiltered && hasActiveSubFilter) filteredTransactions else periodTransactions
        val scopeText = if (exportScopeFiltered && hasActiveSubFilter) activeSubFilterSummary else strings.reportsUi.exportScopeAllInPeriod
        ModalBottomSheet(
            onDismissRequest = { if (!isExporting) showExportSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sakuColors.surface
        ) {
            ExportReportSheet(
                periodLabel = periodLabel,
                dateRangeSubLabel = dateRangeSubLabel,
                periodTxCount = periodTransactions.size,
                filteredTxCount = filteredTransactions.size,
                hasActiveSubFilter = hasActiveSubFilter,
                activeSubFilterSummary = activeSubFilterSummary,
                exportScopeFiltered = exportScopeFiltered,
                selectedFormat = selectedExportFormat,
                isExporting = isExporting,
                isEn = isEn,
                onSelectScopeFiltered = { exportScopeFiltered = it },
                onSelectFormat = { selectedExportFormat = it },
                onShareExport = {
                    if (exportList.isEmpty() || isExporting) return@ExportReportSheet
                    val metadata = SakuExcelExporter.ExportMetadata(
                        periodLabel = periodLabel,
                        dateRangeText = dateRangeSubLabel,
                        scopeLabel = scopeText,
                        daysInPeriod = daysInPeriod,
                        isEn = isEn
                    )
                    scope.launch {
                        isExporting = true
                        val uri = withContext(Dispatchers.IO) {
                            when (selectedExportFormat) {
                                ExportFormat.XLSX -> resolvedRepository.exportTransactionsExcel(context, exportList, metadata)
                                ExportFormat.CSV -> resolvedRepository.exportTransactionsCsvWithMeta(context, exportList, metadata)
                            }
                        }
                        isExporting = false
                        if (uri != null) {
                            val mime = if (selectedExportFormat == ExportFormat.XLSX) {
                                SakuExcelExporter.MIME_XLSX
                            } else {
                                SakuExcelExporter.MIME_CSV
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = mime
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(
                                    Intent.EXTRA_SUBJECT,
                                    if (isEn) "SAKU Financial Report ($periodLabel)" else "Laporan Keuangan SAKU ($periodLabel)"
                                )
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            showExportSheet = false
                            context.startActivity(
                                Intent.createChooser(
                                    shareIntent,
                                    if (isEn) "Open or Share Report" else "Buka atau Bagikan Laporan"
                                )
                            )
                            snackbarHostState.showSnackbar(
                                if (isEn) "Report ($periodLabel) is ready." else "Laporan ($periodLabel) berhasil disiapkan."
                            )
                        } else {
                            snackbarHostState.showSnackbar(
                                if (isEn) "Failed to export report." else "Gagal mengekspor laporan."
                            )
                        }
                    }
                },
                onSaveToDevice = {
                    if (exportList.isEmpty() || isExporting) return@ExportReportSheet
                    val ext = if (selectedExportFormat == ExportFormat.XLSX) "xlsx" else "csv"
                    val suggestedName = SakuExcelExporter.buildExportFileName(periodLabel, ext)
                    if (selectedExportFormat == ExportFormat.XLSX) {
                        saveXlsxLauncher.launch(suggestedName)
                    } else {
                        saveCsvLauncher.launch(suggestedName)
                    }
                },
                onClose = { if (!isExporting) showExportSheet = false }
            )
        }
    }
}

// ==========================================
// DATA CLASS & AGGREGATION HELPERS
// ==========================================

internal fun filterTransactionsForPeriod(
    allTransactions: List<TransactionItem>,
    periodTab: Int,
    selectedYear: Int,
    selectedMonth: Int,
    weekWindow: SakuDateUtils.WeekWindow,
    customStartMillis: Long = 0L,
    customEndMillis: Long = Long.MAX_VALUE
): List<TransactionItem> {
    val safeStart = minOf(customStartMillis, customEndMillis)
    val safeEnd = maxOf(customStartMillis, customEndMillis)
    return allTransactions.filter { tx ->
        when (periodTab) {
            0 -> tx.timestampMillis in weekWindow.startMillis..weekWindow.endMillis
            2 -> SakuDateUtils.isInYear(tx.timestampMillis, selectedYear)
            3 -> tx.timestampMillis in safeStart..safeEnd
            else -> SakuDateUtils.isInYearMonth(tx.timestampMillis, selectedYear, selectedMonth)
        }
    }
}

internal fun buildWeeklyChartBars(
    allTransactions: List<TransactionItem>,
    weekWindow: SakuDateUtils.WeekWindow,
    isEn: Boolean
): List<Triple<String, String, Long>> {
    val shortDays = if (isEn) listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    else listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val fullDays = if (isEn) listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    else listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    val totals = LongArray(7)
    allTransactions.forEach { tx ->
        if (tx.isExpense && tx.timestampMillis in weekWindow.startMillis..weekWindow.endMillis) {
            val idx = SakuDateUtils.dayOfWeekMonToSunIndex(tx.timestampMillis)
            totals[idx] += abs(tx.amount)
        }
    }
    return (0..6).map { idx ->
        Triple(shortDays[idx], fullDays[idx], totals[idx])
    }
}

internal fun buildMonthlyChartBars(
    allTransactions: List<TransactionItem>,
    selectedYear: Int,
    selectedMonth: Int,
    isEn: Boolean
): List<Triple<String, String, Long>> {
    val shortMonths = if (isEn) monthShortNamesEn else monthShortNamesId
    val fullMonths = if (isEn) monthFullNamesEn else monthFullNamesId
    val months = SakuDateUtils.recentSixMonthsEndingAt(selectedYear, selectedMonth)
    return months.map { (year, month) ->
        val total = allTransactions
            .filter { it.isExpense && SakuDateUtils.isInYearMonth(it.timestampMillis, year, month) }
            .sumOf { abs(it.amount) }
        val shortLabel = shortMonths[(month - 1).coerceIn(0, 11)]
        val fullLabel = "${fullMonths[(month - 1).coerceIn(0, 11)]} $year"
        Triple(shortLabel, fullLabel, total)
    }
}

internal fun buildYearlyChartBars(
    allTransactions: List<TransactionItem>,
    selectedYear: Int,
    isEn: Boolean
): List<Triple<String, String, Long>> {
    val quarterTitles = if (isEn) {
        listOf(
            "Quarter 1 (Jan–Mar)",
            "Quarter 2 (Apr–Jun)",
            "Quarter 3 (Jul–Sep)",
            "Quarter 4 (Oct–Dec)"
        )
    } else {
        listOf(
            "Kuartal 1 (Jan–Mar)",
            "Kuartal 2 (Apr–Jun)",
            "Kuartal 3 (Jul–Sep)",
            "Kuartal 4 (Okt–Des)"
        )
    }
    val totals = LongArray(4)
    allTransactions.forEach { tx ->
        if (tx.isExpense && SakuDateUtils.isInYear(tx.timestampMillis, selectedYear)) {
            val qIdx = (SakuDateUtils.quarterOf(tx.timestampMillis) - 1).coerceIn(0, 3)
            totals[qIdx] += abs(tx.amount)
        }
    }
    return (0..3).map { idx ->
        Triple("Q${idx + 1}", "${quarterTitles[idx]} $selectedYear", totals[idx])
    }
}

internal fun buildCustomChartBars(
    allTransactions: List<TransactionItem>,
    startMillis: Long,
    endMillis: Long,
    isEn: Boolean
): List<Triple<String, String, Long>> {
    val safeStart = minOf(startMillis, endMillis)
    val safeEnd = maxOf(startMillis, endMillis)
    val totalDays = SakuDateUtils.daysBetweenInclusive(safeStart, safeEnd)
    val bucketCount = if (totalDays <= 7) totalDays else 6
    val spanMillis = (safeEnd - safeStart).coerceAtLeast(1L)
    val bucketSize = (spanMillis + bucketCount) / bucketCount

    return (0 until bucketCount).map { idx ->
        val bStart = safeStart + idx * bucketSize
        val bEnd = if (idx == bucketCount - 1) safeEnd else (safeStart + (idx + 1) * bucketSize - 1L).coerceAtMost(safeEnd)
        val total = allTransactions
            .filter { it.isExpense && it.timestampMillis in bStart..bEnd }
            .sumOf { abs(it.amount) }
        val shortLabel = SakuDateUtils.formatShortDayMonth(bStart, isEn)
        val fullLabel = SakuDateUtils.formatDateRangeShort(bStart, bEnd, isEn)
        Triple(shortLabel, fullLabel, total)
    }
}

data class CategoryBreakdownData(
    val name: String,
    val amount: Long,
    val percent: Int,
    val color: Color
)

@Composable
private fun TotalExpenseTrendCard(
    periodTab: Int,
    totalExpense: Long,
    totalIncome: Long,
    dailyAverage: Long,
    dailyAverageLabel: String,
    incomeLabel: String,
    allTransactions: List<TransactionItem>,
    selectedYear: Int,
    selectedMonth: Int,
    weekWindow: SakuDateUtils.WeekWindow,
    customStartMillis: Long,
    customEndMillis: Long,
    isEn: Boolean,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Column {
            Text(
                text = when (periodTab) {
                    0 -> if (isEn) "Total Weekly Expenses" else "Total Pengeluaran Mingguan"
                    2 -> if (isEn) "Total Yearly Expenses" else "Total Pengeluaran Tahunan"
                    3 -> if (isEn) "Total Custom Range Expenses" else "Total Pengeluaran Rentang Kustom"
                    else -> if (isEn) "Total Monthly Expenses" else "Total Pengeluaran Bulanan"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            AutoFitSingleLineText(
                text = formatRupiah(totalExpense),
                color = sakuColors.title,
                maxFontSize = 26.sp,
                minFontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(sakuColors.trackBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = incomeLabel,
                        fontSize = 10.sp,
                        color = sakuColors.textSecondary
                    )
                    AutoFitSingleLineText(
                        text = "+${formatRupiah(totalIncome)}",
                        color = SakuIncomeGreen,
                        maxFontSize = 13.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(sakuColors.border)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = dailyAverageLabel,
                        fontSize = 10.sp,
                        color = sakuColors.textSecondary
                    )
                    AutoFitSingleLineText(
                        text = formatRupiah(dailyAverage),
                        color = sakuColors.textDark,
                        maxFontSize = 13.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExpenseCoordinateBarChart(
                periodTab = periodTab,
                allTransactions = allTransactions,
                selectedYear = selectedYear,
                selectedMonth = selectedMonth,
                weekWindow = weekWindow,
                customStartMillis = customStartMillis,
                customEndMillis = customEndMillis,
                isEn = isEn,
                primaryColor = sakuColors.primary,
                trackColor = sakuColors.trackBg,
                borderColor = sakuColors.border,
                titleColor = sakuColors.title,
                textSecondary = sakuColors.textSecondary
            )
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    title: String,
    categories: List<CategoryBreakdownData>,
    totalExpense: Long,
    isEn: Boolean,
    sortCategoriesDesc: Boolean,
    selectedCategoryName: String?,
    onToggleSort: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onViewDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val selectedCategory = categories.firstOrNull { it.name == selectedCategoryName }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        ConstraintLayout(modifier = Modifier.fillMaxWidth()) {
            val (catTitleRef, sortBtnRef, donutChartRef, breakdownRef, detailInfoRef, viewDetailBtnRef) = createRefs()
            val headerBarrier = createBottomBarrier(catTitleRef, sortBtnRef)
            val chartBarrier = createBottomBarrier(donutChartRef, breakdownRef)

            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.constrainAs(catTitleRef) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                    end.linkTo(sortBtnRef.start, margin = 8.dp)
                    width = Dimension.fillToConstraints
                }
            )

            Row(
                modifier = Modifier
                    .constrainAs(sortBtnRef) {
                        top.linkTo(catTitleRef.top)
                        bottom.linkTo(catTitleRef.bottom)
                        end.linkTo(parent.end)
                        width = Dimension.preferredWrapContent
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleSort)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Urutkan",
                    tint = sakuColors.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (sortCategoriesDesc) "Terbesar" else "Terkecil",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.primary
                )
            }

            SegmentedDonutChart(
                categories = categories,
                totalExpense = totalExpense,
                trackColor = sakuColors.trackBg,
                titleColor = sakuColors.title,
                textSecondary = sakuColors.textSecondary,
                selectedCategoryName = selectedCategoryName,
                onCategorySelected = onSelectCategory,
                modifier = Modifier
                    .size(96.dp)
                    .constrainAs(donutChartRef) {
                        top.linkTo(headerBarrier, margin = 14.dp)
                        start.linkTo(parent.start)
                        bottom.linkTo(chartBarrier)
                        verticalBias = 0.5f
                    }
            )

            Column(
                modifier = Modifier.constrainAs(breakdownRef) {
                    top.linkTo(headerBarrier, margin = 14.dp)
                    start.linkTo(donutChartRef.end, margin = 16.dp)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelectedCat = selectedCategoryName == cat.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelectedCat) cat.color.copy(alpha = 0.1f) else Color.Transparent
                            )
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (cat.amount > 0) cat.color else sakuColors.border, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cat.name,
                            fontSize = 12.sp,
                            fontWeight = if (isSelectedCat) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelectedCat) cat.color else sakuColors.textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (selectedCategory != null) {
                Row(
                    modifier = Modifier
                        .constrainAs(detailInfoRef) {
                            top.linkTo(chartBarrier, margin = 12.dp)
                            start.linkTo(parent.start)
                            end.linkTo(parent.end)
                            width = Dimension.fillToConstraints
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(selectedCategory.color.copy(alpha = 0.12f))
                        .border(1.dp, selectedCategory.color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(selectedCategory.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedCategory.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${selectedCategory.percent}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = selectedCategory.color,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatRupiah(selectedCategory.amount),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                Text(
                    text = if (isEn) "Tap the pie chart to see percentage & amount" else "Ketuk pie chart untuk melihat persentase & nominal",
                    fontSize = 11.sp,
                    color = sakuColors.textSecondary,
                    modifier = Modifier.constrainAs(detailInfoRef) {
                        top.linkTo(chartBarrier, margin = 10.dp)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    }
                )
            }

            Box(
                modifier = Modifier
                    .constrainAs(viewDetailBtnRef) {
                        top.linkTo(detailInfoRef.bottom, margin = 12.dp)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                        bottom.linkTo(parent.bottom)
                        width = Dimension.fillToConstraints
                    }
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sakuColors.trackBg)
                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onViewDetail)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEn) "View Details" else "Lihat Detail",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.primary
                )
            }
        }
    }
}

/**
 * Coordinate Bar Chart with Sumbu X (Baseline) & Sumbu Y (Guidelines & Values)
 */
@Composable
fun ExpenseCoordinateBarChart(
    periodTab: Int,
    allTransactions: List<TransactionItem>,
    selectedYear: Int,
    selectedMonth: Int,
    weekWindow: SakuDateUtils.WeekWindow,
    customStartMillis: Long = 0L,
    customEndMillis: Long = Long.MAX_VALUE,
    isEn: Boolean = false,
    primaryColor: Color,
    trackColor: Color,
    borderColor: Color,
    titleColor: Color = Color.Unspecified,
    textSecondary: Color
) {
    var selectedBarIndex by remember(periodTab, selectedYear, selectedMonth, weekWindow, customStartMillis, customEndMillis) {
        mutableIntStateOf(-1)
    }

    // Generate bars dynamically from allTransactions
    val barsData: List<Triple<String, String, Long>> = remember(
        periodTab,
        allTransactions,
        selectedYear,
        selectedMonth,
        weekWindow,
        customStartMillis,
        customEndMillis,
        isEn
    ) {
        when (periodTab) {
            0 -> buildWeeklyChartBars(allTransactions, weekWindow, isEn)
            2 -> buildYearlyChartBars(allTransactions, selectedYear, isEn)
            3 -> buildCustomChartBars(allTransactions, customStartMillis, customEndMillis, isEn)
            else -> buildMonthlyChartBars(allTransactions, selectedYear, selectedMonth, isEn)
        }
    }

    val maxBarValue = barsData.maxOfOrNull { it.third } ?: 0L
    val maxAmount = maxBarValue.coerceAtLeast(100000L)
    val midAmount = maxAmount / 2
    val selectedBar = barsData.getOrNull(selectedBarIndex)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Green Detail Card when a bar is tapped; subtle hint when none is selected
        if (selectedBar != null) {
            val isHighest = selectedBar.third > 0L && selectedBar.third == maxBarValue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(primaryColor.copy(alpha = 0.12f))
                    .border(1.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(primaryColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = selectedBar.second,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (titleColor != Color.Unspecified) titleColor else primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                selectedBar.third == 0L -> if (isEn) "No expenses recorded" else "Belum ada pengeluaran"
                                isHighest -> if (isEn) "Highest expense in period" else "Pengeluaran tertinggi periode ini"
                                else -> if (isEn) "Total expenses this period" else "Total pengeluaran periode ini"
                            },
                            fontSize = 10.sp,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRupiah(selectedBar.third),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
        } else {
            Text(
                text = if (isEn) "Tap a bar to see expense details" else "Ketuk salah satu batang untuk melihat detail",
                fontSize = 11.sp,
                color = textSecondary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        val chartHeight = 148.dp
        val barMaxHeight = chartHeight - 38.dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            // Sumbu Y: Labels on the Left
            Column(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatShortRupiah(maxAmount),
                    fontSize = 10.sp,
                    color = textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = formatShortRupiah(midAmount),
                    fontSize = 10.sp,
                    color = textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Rp 0",
                    fontSize = 10.sp,
                    color = textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Chart Canvas + Adaptive Columns Area
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val slotWidth = maxWidth / barsData.size.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.44f).coerceIn(14.dp, 32.dp)

                // Dashed horizontal gridlines across the chart
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    // Line Max (Top)
                    drawLine(
                        color = borderColor.copy(alpha = 0.5f),
                        start = Offset(0f, 6f),
                        end = Offset(w, 6f),
                        strokeWidth = 1f,
                        pathEffect = dashEffect
                    )

                    // Line Mid (Middle)
                    drawLine(
                        color = borderColor.copy(alpha = 0.5f),
                        start = Offset(0f, h / 2f),
                        end = Offset(w, h / 2f),
                        strokeWidth = 1f,
                        pathEffect = dashEffect
                    )

                    // Sumbu X: Baseline Solid Line (Bottom)
                    drawLine(
                        color = borderColor,
                        start = Offset(0f, h - 2f),
                        end = Offset(w, h - 2f),
                        strokeWidth = 1.5f
                    )
                }

                // Vertical Bar Columns
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    barsData.forEachIndexed { index, (_, _, amount) ->
                        val isSelected = selectedBarIndex == index
                        val barHeightFactor = (amount.toFloat() / maxAmount.toFloat()).coerceIn(0.05f, 1f)
                        val barHeightDp = barMaxHeight * barHeightFactor

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    selectedBarIndex = if (selectedBarIndex == index) -1 else index
                                }
                                .padding(bottom = 2.dp)
                        ) {
                            // Subtle nominal above every bar (no green pill badge)
                            Text(
                                text = if (amount > 0L) formatShortRupiah(amount) else "-",
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryColor else textSecondary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))

                            // Pillar Bar (neutral outline/track when unselected, green when tapped)
                            Box(
                                modifier = Modifier
                                    .width(barWidth)
                                    .height(barHeightDp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(if (isSelected) primaryColor else trackColor)
                                    .then(
                                        if (!isSelected) {
                                            Modifier.border(
                                                1.dp,
                                                borderColor,
                                                RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Sumbu X: Month/Day Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 68.dp, end = 4.dp, top = 6.dp)
        ) {
            barsData.forEachIndexed { index, (label, _, _) ->
                val isSelected = selectedBarIndex == index
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) primaryColor else textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            selectedBarIndex = if (selectedBarIndex == index) -1 else index
                        }
                )
            }
        }
    }
}

/**
 * Segmented Donut Chart using Jetpack Compose Canvas drawArc
 */
@Composable
fun SegmentedDonutChart(
    categories: List<CategoryBreakdownData>,
    totalExpense: Long,
    trackColor: Color,
    titleColor: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier,
    selectedCategoryName: String? = null,
    onCategorySelected: ((String?) -> Unit)? = null
) {
    val activeCategories = remember(categories) { categories.filter { it.amount > 0 } }
    val selectedCategory = remember(categories, selectedCategoryName) {
        categories.firstOrNull { it.name == selectedCategoryName }
    }

    val tapModifier = if (onCategorySelected != null) {
        Modifier.pointerInput(activeCategories, totalExpense, selectedCategoryName) {
            detectTapGestures { offset ->
                if (totalExpense <= 0L || activeCategories.isEmpty()) {
                    onCategorySelected(null)
                    return@detectTapGestures
                }
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val dx = offset.x - centerX
                val dy = offset.y - centerY
                val dist = hypot(dx, dy)
                val innerRadius = (minOf(size.width, size.height) / 2f) * 0.45f

                if (dist < innerRadius) {
                    // Tapping the center toggles between cleared and the top category
                    val nextName = if (selectedCategoryName != null) null else activeCategories.first().name
                    onCategorySelected(nextName)
                    return@detectTapGestures
                }

                // Convert tap angle to degrees starting at 12 o'clock (-90 deg), clockwise [0, 360)
                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                if (angle < 0f) angle += 360f

                var startDeg = 0f
                var tappedName: String? = null
                for (cat in activeCategories) {
                    val sweep = (cat.amount.toFloat() / totalExpense.toFloat()) * 360f
                    if (angle >= startDeg && angle <= startDeg + sweep) {
                        tappedName = cat.name
                        break
                    }
                    startDeg += sweep
                }
                onCategorySelected(tappedName)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier.then(tapModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseStrokeWidth = 10.dp.toPx()
            val maxStrokeWidth = 13.dp.toPx()
            val diameter = size.minDimension - maxStrokeWidth
            val arcSize = Size(diameter, diameter)
            val topLeft = Offset(maxStrokeWidth / 2f, maxStrokeWidth / 2f)

            if (totalExpense <= 0L) {
                // Empty Track
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = baseStrokeWidth)
                )
            } else {
                var currentAngle = -90f // Start from 12 o'clock

                activeCategories.forEach { cat ->
                    val sweep = (cat.amount.toFloat() / totalExpense.toFloat()) * 360f
                    val visibleSweep = if (activeCategories.size > 1) (sweep - 3f).coerceAtLeast(1f) else sweep
                    val isSelected = selectedCategoryName == null || selectedCategoryName == cat.name
                    val stroke = if (selectedCategoryName == cat.name) maxStrokeWidth else baseStrokeWidth

                    drawArc(
                        color = if (isSelected) cat.color else cat.color.copy(alpha = 0.3f),
                        startAngle = currentAngle,
                        sweepAngle = visibleSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    currentAngle += sweep
                }
            }
        }

        // Center Content
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (selectedCategory != null) {
                Text(
                    text = "${selectedCategory.percent}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = selectedCategory.color
                )
                Text(
                    text = formatShortRupiah(selectedCategory.amount),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
            } else {
                Text(
                    text = "Total",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    color = textSecondary
                )
                Text(
                    text = if (totalExpense > 0L) "100%" else "0%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            }
        }
    }
}

/**
 * Bottom Sheet showing centered Pie Chart at the top and complete Category Detail list below
 */
@Composable
fun CategoryDetailSheet(
    title: String,
    periodLabel: String,
    categories: List<CategoryBreakdownData>,
    totalExpense: Long,
    isEn: Boolean,
    primaryColor: Color,
    trackColor: Color,
    titleColor: Color,
    textDark: Color,
    textSecondary: Color,
    borderColor: Color,
    onClose: () -> Unit
) {
    var sheetSelectedCategory by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$periodLabel • ${formatRupiah(totalExpense)}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = textSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Pie chart di tengah
        SegmentedDonutChart(
            categories = categories,
            totalExpense = totalExpense,
            trackColor = trackColor,
            titleColor = titleColor,
            textSecondary = textSecondary,
            selectedCategoryName = sheetSelectedCategory,
            onCategorySelected = { tapped ->
                sheetSelectedCategory = if (sheetSelectedCategory == tapped) null else tapped
            },
            modifier = Modifier.size(156.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Penjelasan detail di bawah pie chart
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor.copy(alpha = 0.55f))
                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            categories.forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(if (cat.amount > 0) cat.color else borderColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = cat.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${cat.percent}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cat.amount > 0) cat.color else textSecondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatRupiah(cat.amount),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryColor,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (isEn) "Close" else "Tutup",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
    }
}

@Composable
private fun UnifiedPeriodFilterCard(
    periodTab: Int,
    periodLabel: String,
    dateRangeSubLabel: String,
    txCount: Int,
    isCurrentPeriod: Boolean,
    customStartMillis: Long,
    customEndMillis: Long,
    isEn: Boolean,
    onSelectPeriodTab: (Int) -> Unit,
    onStepPrevious: () -> Unit,
    onStepNext: () -> Unit,
    onOpenPicker: () -> Unit,
    onJumpToCurrent: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val tabs = listOf(
        strings.periodWeekly,
        strings.periodMonthly,
        strings.periodYearly,
        strings.reportsUi.periodCustom
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: 4-Mode Segmented Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sakuColors.trackBg, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = periodTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) sakuColors.chipActiveBg else Color.Transparent)
                        .clickable { onSelectPeriodTab(index) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AutoFitSingleLineText(
                        text = label,
                        color = if (isSelected) sakuColors.chipActiveText else sakuColors.chipInactiveText,
                        maxFontSize = 12.sp,
                        minFontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Row 2: Period Navigator (< [Calendar + Label] >) or Custom Start -> End Pills
        if (periodTab == 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomDateChip(
                    label = if (isEn) "From" else "Dari",
                    value = SakuDateUtils.formatShortDateWithYear(customStartMillis, isEn),
                    onClick = onOpenPicker,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = sakuColors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                CustomDateChip(
                    label = if (isEn) "To" else "Sampai",
                    value = SakuDateUtils.formatShortDateWithYear(customEndMillis, isEn),
                    onClick = onOpenPicker,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.trackBg)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onStepPrevious),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.ChevronLeft),
                        contentDescription = if (isEn) "Previous period" else "Periode sebelumnya",
                        tint = sakuColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.trackBg)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenPicker)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = sakuColors.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = periodLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.title,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = if (isEn) "Select period" else "Pilih periode",
                        tint = sakuColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.trackBg)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onStepNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.ChevronRight),
                        contentDescription = if (isEn) "Next period" else "Periode berikutnya",
                        tint = sakuColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Row 3: Context Summary Strip + Quick Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$dateRangeSubLabel • $txCount ${if (isEn) "Transactions" else "Transaksi"}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isCurrentPeriod) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(sakuColors.pillBg)
                        .clickable(onClick = onJumpToCurrent)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = strings.reportsUi.jumpToTodayBtn,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomDateChip(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(sakuColors.trackBg)
            .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = sakuColors.textSecondary,
            maxLines = 1
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = sakuColors.primary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            AutoFitSingleLineText(
                text = value,
                color = sakuColors.title,
                maxFontSize = 12.sp,
                minFontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Contextual Bottom Sheet for picking Week, Month, Year, or Custom Date Presets
 */
@Composable
private fun PeriodPickerSheet(
    periodTab: Int,
    initialYear: Int,
    initialMonth: Int,
    initialWeekIndex: Int,
    customStartMillis: Long,
    customEndMillis: Long,
    allTransactions: List<TransactionItem>,
    isEn: Boolean,
    onApplyWeek: (year: Int, month: Int, weekIndex: Int) -> Unit,
    onApplyMonth: (year: Int, month: Int) -> Unit,
    onApplyYear: (year: Int) -> Unit,
    onApplyCustomRange: (startMillis: Long, endMillis: Long) -> Unit,
    onOpenCalendarRange: () -> Unit,
    onCancel: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val nowCal = remember { Calendar.getInstance() }
    val currentYear = remember(nowCal) { nowCal.get(Calendar.YEAR) }
    val currentMonth = remember(nowCal) { nowCal.get(Calendar.MONTH) + 1 }
    val nowMillis = remember { System.currentTimeMillis() }

    var tempYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    var tempMonth by remember(initialMonth) { mutableIntStateOf(initialMonth) }
    var tempWeekIdx by remember(initialWeekIndex) { mutableIntStateOf(initialWeekIndex) }
    var decadeStartYear by remember(initialYear) { mutableIntStateOf((initialYear / 9) * 9) }

    val months = if (isEn) monthShortNamesEn else monthShortNamesId
    val fullMonths = if (isEn) monthFullNamesEn else monthFullNamesId

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when (periodTab) {
                    0 -> if (isEn) "Select Report Week" else "Pilih Minggu Laporan"
                    2 -> if (isEn) "Select Report Year" else "Pilih Tahun Laporan"
                    3 -> if (isEn) "Select Date Range" else "Pilih Rentang Tanggal"
                    else -> if (isEn) "Select Report Month" else "Pilih Bulan Laporan"
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (periodTab) {
                0 -> {
                    // Weekly Mode: Year/Month Stepper + Week List
                    val weeks = remember(tempYear, tempMonth, isEn) {
                        SakuDateUtils.weeksInMonth(tempYear, tempMonth, isEn)
                    }
                    val safeWeekIdx = tempWeekIdx.coerceIn(0, (weeks.size - 1).coerceAtLeast(0))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sakuColors.trackBg, RoundedCornerShape(12.dp))
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val (ny, nm) = SakuDateUtils.shiftMonth(tempYear, tempMonth, -1)
                            tempYear = ny
                            tempMonth = nm
                            tempWeekIdx = 0
                        }) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronLeft),
                                contentDescription = if (isEn) "Previous month" else "Bulan sebelumnya",
                                tint = sakuColors.primary
                            )
                        }
                        Text(
                            text = "${fullMonths[tempMonth - 1]} $tempYear",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title
                        )
                        IconButton(onClick = {
                            val (ny, nm) = SakuDateUtils.shiftMonth(tempYear, tempMonth, 1)
                            tempYear = ny
                            tempMonth = nm
                            tempWeekIdx = 0
                        }) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronRight),
                                contentDescription = if (isEn) "Next month" else "Bulan berikutnya",
                                tint = sakuColors.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        weeks.forEachIndexed { idx, week ->
                            val isSelected = safeWeekIdx == idx
                            val isThisWeek = nowMillis in week.startMillis..week.endMillis
                            val countInWeek = remember(allTransactions, week) {
                                allTransactions.count { it.timestampMillis in week.startMillis..week.endMillis }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) sakuColors.primary.copy(alpha = 0.12f) else sakuColors.trackBg)
                                    .border(
                                        1.dp,
                                        if (isSelected) sakuColors.primary else sakuColors.border,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { tempWeekIdx = idx }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${if (isEn) "Week" else "Minggu"} ${idx + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) sakuColors.primary else sakuColors.textSecondary
                                        )
                                        if (isThisWeek) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(sakuColors.pillBg)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (isEn) "This week" else "Minggu ini",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = sakuColors.primary
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = week.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.title,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                Text(
                                    text = "$countInWeek tx",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onCancel,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.trackBg,
                                contentColor = sakuColors.title
                            )
                        ) {
                            Text(text = if (isEn) "Cancel" else "Batal", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onApplyWeek(tempYear, tempMonth, safeWeekIdx) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Text(text = if (isEn) "Apply" else "Terapkan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                2 -> {
                    // Yearly Mode: 3x3 Year Grid with decade stepper
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sakuColors.trackBg, RoundedCornerShape(12.dp))
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { decadeStartYear -= 9 }) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronLeft),
                                contentDescription = if (isEn) "Previous years" else "Rentang tahun sebelumnya",
                                tint = sakuColors.primary
                            )
                        }
                        Text(
                            text = "$decadeStartYear – ${decadeStartYear + 8}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        IconButton(onClick = { decadeStartYear += 9 }) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronRight),
                                contentDescription = if (isEn) "Next years" else "Rentang tahun berikutnya",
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
                                for (col in 0 until 3) {
                                    val yr = decadeStartYear + row * 3 + col
                                    val isSelected = tempYear == yr
                                    val hasTx = remember(allTransactions, yr) {
                                        allTransactions.any { SakuDateUtils.isInYear(it.timestampMillis, yr) }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) sakuColors.primary else sakuColors.trackBg)
                                            .border(
                                                1.dp,
                                                if (isSelected) sakuColors.primary else sakuColors.border,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { tempYear = yr }
                                            .padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = yr.toString(),
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else sakuColors.title,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        if (hasTx) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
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
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.trackBg,
                                contentColor = sakuColors.title
                            )
                        ) {
                            Text(text = if (isEn) "Cancel" else "Batal", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onApplyYear(tempYear) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Text(text = if (isEn) "Apply" else "Terapkan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                3 -> {
                    // Custom Range Mode: Quick Presets + Open Full Calendar Range Picker
                    val currentRangeLabel = SakuDateUtils.formatDateRangeShort(customStartMillis, customEndMillis, isEn)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(sakuColors.trackBg)
                            .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isEn) "Active Range" else "Rentang Aktif",
                                fontSize = 11.sp,
                                color = sakuColors.textSecondary
                            )
                            Text(
                                text = currentRangeLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.title,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val presets = remember(nowMillis, currentYear, currentMonth, isEn) {
                        val todayEnd = Calendar.getInstance().apply {
                            timeInMillis = nowMillis
                            set(Calendar.HOUR_OF_DAY, 23)
                            set(Calendar.MINUTE, 59)
                            set(Calendar.SECOND, 59)
                            set(Calendar.MILLISECOND, 999)
                        }.timeInMillis
                        val last7Start = Calendar.getInstance().apply {
                            timeInMillis = todayEnd
                            add(Calendar.DAY_OF_MONTH, -6)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        val last30Start = Calendar.getInstance().apply {
                            timeInMillis = todayEnd
                            add(Calendar.DAY_OF_MONTH, -29)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        val thisMonthBounds = SakuDateUtils.monthDateBoundsMillis(currentYear, currentMonth)
                        val (prevY, prevM) = SakuDateUtils.shiftMonth(currentYear, currentMonth, -1)
                        val prevMonthBounds = SakuDateUtils.monthDateBoundsMillis(prevY, prevM)
                        val ytdStart = SakuDateUtils.yearDateBoundsMillis(currentYear).first

                        listOf(
                            Triple(if (isEn) "Last 7 Days" else "7 Hari Terakhir", last7Start, todayEnd),
                            Triple(if (isEn) "Last 30 Days" else "30 Hari Terakhir", last30Start, todayEnd),
                            Triple(if (isEn) "This Month" else "Bulan Ini", thisMonthBounds.first, thisMonthBounds.second),
                            Triple(if (isEn) "Last Month" else "Bulan Lalu", prevMonthBounds.first, prevMonthBounds.second),
                            Triple(if (isEn) "Year to Date ($currentYear)" else "Tahun Berjalan ($currentYear)", ytdStart, todayEnd)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (title, sMs, eMs) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(sakuColors.trackBg)
                                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                    .clickable { onApplyCustomRange(sMs, eMs) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.title
                                )
                                Text(
                                    text = SakuDateUtils.formatDateRangeShort(sMs, eMs, isEn),
                                    fontSize = 11.sp,
                                    color = sakuColors.textSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = onOpenCalendarRange,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sakuColors.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Pick Dates on Calendar" else "Pilih Tanggal di Kalender",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                else -> {
                    // Monthly Mode: Quick Presets + Year Stepper + 4x3 Month Grid with tx dot indicators
                    val (prevY, prevM) = remember(currentYear, currentMonth) {
                        SakuDateUtils.shiftMonth(currentYear, currentMonth, -1)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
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
                                .heightIn(min = 40.dp)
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
                            style = TextStyle(fontFeatureSettings = "tnum")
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
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.trackBg,
                                contentColor = sakuColors.title
                            )
                        ) {
                            Text(text = if (isEn) "Cancel" else "Batal", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onApplyMonth(tempYear, tempMonth) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sakuColors.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Text(text = if (isEn) "Apply" else "Terapkan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateRangePickerDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (startMillis: Long, endMillis: Long) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val initialStartUtc = remember(initialStartMillis) {
        SakuDateUtils.localMillisToUtcPickerMillis(initialStartMillis)
    }
    val initialEndUtc = remember(initialEndMillis) {
        SakuDateUtils.localMillisToUtcPickerMillis(initialEndMillis)
    }
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartUtc,
        initialSelectedEndDateMillis = initialEndUtc
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = sakuColors.surface),
        confirmButton = {
            TextButton(
                onClick = {
                    val sUtc = pickerState.selectedStartDateMillis ?: return@TextButton
                    val eUtc = pickerState.selectedEndDateMillis ?: sUtc
                    onConfirm(
                        SakuDateUtils.localDayStartFromUtcPicker(minOf(sUtc, eUtc)),
                        SakuDateUtils.localDayEndFromUtcPicker(maxOf(sUtc, eUtc))
                    )
                },
                enabled = pickerState.selectedStartDateMillis != null
            ) {
                Text(
                    text = if (isEn) "Apply" else "Terapkan",
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isEn) "Cancel" else "Batal",
                    color = sakuColors.textSecondary
                )
            }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            colors = DatePickerDefaults.colors(containerColor = sakuColors.surface),
            title = {
                Text(
                    text = if (isEn) "Select Date Range" else "Pilih Rentang Tanggal",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.title,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                )
            },
            headline = {
                val startText = pickerState.selectedStartDateMillis?.let {
                    SakuDateUtils.formatShortDateWithYear(SakuDateUtils.localDayStartFromUtcPicker(it), isEn)
                } ?: if (isEn) "Start date" else "Tanggal mulai"
                val endText = pickerState.selectedEndDateMillis?.let {
                    SakuDateUtils.formatShortDateWithYear(SakuDateUtils.localDayEndFromUtcPicker(it), isEn)
                } ?: if (isEn) "End date" else "Tanggal akhir"
                Text(
                    text = "$startText – $endText",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                )
            },
            showModeToggle = true,
            modifier = Modifier.heightIn(max = 460.dp)
        )
    }
}

@Composable
private fun ExportReportSheet(
    periodLabel: String,
    dateRangeSubLabel: String,
    periodTxCount: Int,
    filteredTxCount: Int,
    hasActiveSubFilter: Boolean,
    activeSubFilterSummary: String,
    exportScopeFiltered: Boolean,
    selectedFormat: ExportFormat,
    isExporting: Boolean,
    isEn: Boolean,
    onSelectScopeFiltered: (Boolean) -> Unit,
    onSelectFormat: (ExportFormat) -> Unit,
    onShareExport: () -> Unit,
    onSaveToDevice: () -> Unit,
    onClose: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val reportsStrings = strings.reportsUi
    val effectiveCount = if (exportScopeFiltered && hasActiveSubFilter) filteredTxCount else periodTxCount
    val canExport = effectiveCount > 0 && !isExporting

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = reportsStrings.exportSheetTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = "$periodLabel ($dateRangeSubLabel)",
                    fontSize = 12.sp,
                    color = sakuColors.textSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            // Data Scope Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = reportsStrings.exportScopeLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
                ExportOptionCard(
                    title = reportsStrings.exportScopeAllInPeriod,
                    subtitle = "$periodTxCount ${if (isEn) "transactions" else "transaksi"}",
                    selected = !exportScopeFiltered || !hasActiveSubFilter,
                    onClick = { onSelectScopeFiltered(false) }
                )
                if (hasActiveSubFilter) {
                    ExportOptionCard(
                        title = reportsStrings.exportScopeFiltered,
                        subtitle = "$activeSubFilterSummary • $filteredTxCount ${if (isEn) "transactions" else "transaksi"}",
                        selected = exportScopeFiltered,
                        onClick = { onSelectScopeFiltered(true) }
                    )
                }
            }

            // File Format Selector (.XLSX vs .CSV)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = reportsStrings.exportFormatLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FormatChipCard(
                        title = ".XLSX",
                        badge = "Excel",
                        selected = selectedFormat == ExportFormat.XLSX,
                        onClick = { onSelectFormat(ExportFormat.XLSX) },
                        modifier = Modifier.weight(1f)
                    )
                    FormatChipCard(
                        title = ".CSV",
                        badge = "UTF-8",
                        selected = selectedFormat == ExportFormat.CSV,
                        onClick = { onSelectFormat(ExportFormat.CSV) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (selectedFormat == ExportFormat.XLSX) {
                        reportsStrings.exportFormatXlsxHint
                    } else {
                        reportsStrings.exportFormatCsvHint
                    },
                    fontSize = 11.sp,
                    color = sakuColors.textSecondary
                )
            }

            if (effectiveCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SakuAmberBg)
                        .border(1.dp, SakuAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = reportsStrings.exportEmptyWarning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SakuAmber
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveToDevice,
                    enabled = canExport,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (canExport) sakuColors.primary else sakuColors.border)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        tint = if (canExport) sakuColors.primary else sakuColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoFitSingleLineText(
                        text = reportsStrings.exportSaveDeviceBtn,
                        color = if (canExport) sakuColors.primary else sakuColors.textMuted,
                        maxFontSize = 12.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Button(
                    onClick = onShareExport,
                    enabled = canExport,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sakuColors.primary,
                        contentColor = Color.White,
                        disabledContainerColor = sakuColors.trackBg,
                        disabledContentColor = sakuColors.textMuted
                    )
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = SakuIcons.Share),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoFitSingleLineText(
                        text = reportsStrings.exportShareBtn,
                        color = if (canExport) Color.White else sakuColors.textMuted,
                        maxFontSize = 12.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            TextButton(
                onClick = onClose,
                enabled = !isExporting,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 44.dp)
            ) {
                Text(
                    text = if (isEn) "Close" else "Tutup",
                    color = sakuColors.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) sakuColors.primary.copy(alpha = 0.1f) else sakuColors.trackBg)
            .border(
                1.dp,
                if (selected) sakuColors.primary else sakuColors.border,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.title
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = sakuColors.textSecondary,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = sakuColors.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FormatChipCard(
    title: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) sakuColors.primary.copy(alpha = 0.12f) else sakuColors.trackBg)
            .border(
                1.dp,
                if (selected) sakuColors.primary else sakuColors.border,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) sakuColors.primary else sakuColors.title
            )
            Text(
                text = badge,
                fontSize = 11.sp,
                color = sakuColors.textSecondary
            )
        }
        if (selected) {
            Icon(
                painter = painterResource(id = SakuIcons.Check),
                contentDescription = null,
                tint = sakuColors.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Helper to format short rupiah numbers (e.g. 500rb, 1.2jt)
 */
private fun formatShortRupiah(amount: Long): String {
    return when {
        amount >= 1000000L -> {
            val millions = amount / 1000000.0
            if (millions % 1.0 == 0.0) "Rp ${millions.toInt()} Jt" else "Rp ${String.format(Locale.US, "%.1f", millions)} Jt"
        }
        amount >= 1000L -> "Rp ${amount / 1000} Rb"
        amount > 0 -> "Rp $amount"
        else -> "Rp 0"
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

@Preview(name = "Reports Screen", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun ReportsScreenPreview() {
    SAKUTheme {
        ReportsScreen()
    }
}

@Preview(name = "Reports Screen - Tablet", showBackground = true, device = Devices.PIXEL_TABLET)
@Composable
fun ReportsScreenTabletPreview() {
    SAKUTheme {
        ReportsScreen()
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
        ReportsScreen()
    }
}
