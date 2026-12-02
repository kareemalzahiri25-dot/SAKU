package com.saku.app.ui.reports

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.DataRepository
import com.saku.app.data.ExportFormat
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.reportsUi
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.SakuDateUtils
import com.saku.app.util.SakuExcelExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/** Self-contained Excel/CSV export bottom sheet launched from Beranda's Rekap Excel action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickExcelExportModal(
    allTransactions: List<TransactionItem>,
    repository: DataRepository,
    onDismiss: () -> Unit,
    onResultMessage: (String) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val nowCal = remember { Calendar.getInstance() }
    val year = remember(nowCal) { nowCal.get(Calendar.YEAR) }
    val month = remember(nowCal) { nowCal.get(Calendar.MONTH) + 1 }
    val monthName = SakuDateUtils.monthFullNames(isEn)[month - 1]
    val monthBounds = remember(year, month) { SakuDateUtils.monthDateBoundsMillis(year, month) }
    val daysInMonth = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val monthTransactions = remember(allTransactions, year, month) {
        allTransactions.filter { SakuDateUtils.isInYearMonth(it.timestampMillis, year, month) }
    }
    val periodLabel = "$monthName $year"
    val dateRangeSubLabel = SakuDateUtils.formatDateRangeShort(monthBounds.first, monthBounds.second, isEn)

    var exportScopeAllHistory by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.XLSX) }
    var isExporting by remember { mutableStateOf(false) }

    val exportList = if (exportScopeAllHistory || monthTransactions.isEmpty()) {
        allTransactions
    } else {
        monthTransactions
    }
    val activePeriodLabel = if (exportScopeAllHistory || monthTransactions.isEmpty()) {
        if (isEn) "All History" else "Semua Riwayat"
    } else {
        periodLabel
    }
    val activeDateRange = if (exportScopeAllHistory || monthTransactions.isEmpty()) {
        val firstTs = allTransactions.minOfOrNull { it.timestampMillis } ?: monthBounds.first
        val lastTs = allTransactions.maxOfOrNull { it.timestampMillis } ?: monthBounds.second
        SakuDateUtils.formatDateRangeShort(firstTs, lastTs, isEn)
    } else {
        dateRangeSubLabel
    }

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(SakuExcelExporter.MIME_XLSX)
    ) { targetUri ->
        if (targetUri != null) {
            val metadata = SakuExcelExporter.ExportMetadata(
                periodLabel = activePeriodLabel,
                dateRangeText = activeDateRange,
                scopeLabel = strings.reportsUi.exportScopeAllInPeriod,
                daysInPeriod = daysInMonth,
                isEn = isEn
            )
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    repository.writeTransactionsExportToUri(
                        context = context,
                        targetUri = targetUri,
                        format = ExportFormat.XLSX,
                        transactions = exportList,
                        metadata = metadata
                    )
                }
                isExporting = false
                if (ok) {
                    onDismiss()
                    onResultMessage(
                        if (isEn) "Excel (.xlsx) report saved successfully."
                        else "Laporan Excel (.xlsx) berhasil disimpan."
                    )
                } else {
                    onResultMessage(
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
            val metadata = SakuExcelExporter.ExportMetadata(
                periodLabel = activePeriodLabel,
                dateRangeText = activeDateRange,
                scopeLabel = strings.reportsUi.exportScopeAllInPeriod,
                daysInPeriod = daysInMonth,
                isEn = isEn
            )
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    repository.writeTransactionsExportToUri(
                        context = context,
                        targetUri = targetUri,
                        format = ExportFormat.CSV,
                        transactions = exportList,
                        metadata = metadata
                    )
                }
                isExporting = false
                if (ok) {
                    onDismiss()
                    onResultMessage(
                        if (isEn) "CSV report saved successfully."
                        else "Laporan CSV berhasil disimpan."
                    )
                } else {
                    onResultMessage(
                        if (isEn) "Failed to save CSV report."
                        else "Gagal menyimpan laporan CSV."
                    )
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isExporting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sakuColors.surface
    ) {
        ExportReportSheet(
            periodLabel = periodLabel,
            dateRangeSubLabel = dateRangeSubLabel,
            monthTxCount = monthTransactions.size,
            allTxCount = allTransactions.size,
            exportAllHistory = exportScopeAllHistory,
            selectedFormat = selectedFormat,
            isExporting = isExporting,
            isEn = isEn,
            onSelectExportAllHistory = { exportScopeAllHistory = it },
            onSelectFormat = { selectedFormat = it },
            onShareExport = {
                if (exportList.isEmpty() || isExporting) return@ExportReportSheet
                val metadata = SakuExcelExporter.ExportMetadata(
                    periodLabel = activePeriodLabel,
                    dateRangeText = activeDateRange,
                    scopeLabel = strings.reportsUi.exportScopeAllInPeriod,
                    daysInPeriod = daysInMonth,
                    isEn = isEn
                )
                scope.launch {
                    isExporting = true
                    val uri = withContext(Dispatchers.IO) {
                        when (selectedFormat) {
                            ExportFormat.XLSX -> repository.exportTransactionsExcel(context, exportList, metadata)
                            ExportFormat.CSV -> repository.exportTransactionsCsvWithMeta(context, exportList, metadata)
                        }
                    }
                    isExporting = false
                    if (uri != null) {
                        val mime = if (selectedFormat == ExportFormat.XLSX) {
                            SakuExcelExporter.MIME_XLSX
                        } else {
                            SakuExcelExporter.MIME_CSV
                        }
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = mime
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(
                                Intent.EXTRA_SUBJECT,
                                if (isEn) "SAKU Financial Report ($activePeriodLabel)" else "Laporan Keuangan SAKU ($activePeriodLabel)"
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        onDismiss()
                        context.startActivity(
                            Intent.createChooser(
                                shareIntent,
                                if (isEn) "Open or Share Report" else "Buka atau Bagikan Laporan"
                            )
                        )
                        onResultMessage(
                            if (isEn) "Report ($activePeriodLabel) is ready." else "Laporan ($activePeriodLabel) berhasil disiapkan."
                        )
                    } else {
                        onResultMessage(
                            if (isEn) "Failed to export report." else "Gagal mengekspor laporan."
                        )
                    }
                }
            },
            onSaveToDevice = {
                if (exportList.isEmpty() || isExporting) return@ExportReportSheet
                val ext = if (selectedFormat == ExportFormat.XLSX) "xlsx" else "csv"
                val suggestedName = SakuExcelExporter.buildExportFileName(activePeriodLabel, ext)
                if (selectedFormat == ExportFormat.XLSX) {
                    saveXlsxLauncher.launch(suggestedName)
                } else {
                    saveCsvLauncher.launch(suggestedName)
                }
            },
            onClose = { if (!isExporting) onDismiss() }
        )
    }
}

@Composable
private fun ExportReportSheet(
    periodLabel: String,
    dateRangeSubLabel: String,
    monthTxCount: Int,
    allTxCount: Int,
    exportAllHistory: Boolean,
    selectedFormat: ExportFormat,
    isExporting: Boolean,
    isEn: Boolean,
    onSelectExportAllHistory: (Boolean) -> Unit,
    onSelectFormat: (ExportFormat) -> Unit,
    onShareExport: () -> Unit,
    onSaveToDevice: () -> Unit,
    onClose: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val reportsStrings = strings.reportsUi
    val effectiveCount = if (exportAllHistory || monthTxCount == 0) allTxCount else monthTxCount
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = reportsStrings.exportScopeLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
                ExportOptionCard(
                    title = if (isEn) "This Month ($periodLabel)" else "Bulan Ini ($periodLabel)",
                    subtitle = "$monthTxCount ${if (isEn) "transactions" else "transaksi"}",
                    selected = !exportAllHistory && monthTxCount > 0,
                    onClick = { if (monthTxCount > 0) onSelectExportAllHistory(false) }
                )
                ExportOptionCard(
                    title = if (isEn) "All Transaction History" else "Semua Riwayat Transaksi",
                    subtitle = "$allTxCount ${if (isEn) "transactions" else "transaksi"}",
                    selected = exportAllHistory || monthTxCount == 0,
                    onClick = { onSelectExportAllHistory(true) }
                )
            }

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
                    border = BorderStroke(1.dp, if (canExport) sakuColors.primary else sakuColors.border)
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
