package com.saku.app.util

import com.saku.app.data.CategoryType
import com.saku.app.data.TransactionItem
import com.saku.app.data.localization.SakuTextLocalization
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

/**
 * Generates standard Office Open XML (.xlsx) workbooks and RFC-4180 (.csv) exports
 * for SAKU financial reports without heavy third-party spreadsheet dependencies.
 */
object SakuExcelExporter {

    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_CSV = "text/csv"

    data class ExportMetadata(
        val periodLabel: String,
        val dateRangeText: String,
        val scopeLabel: String,
        val daysInPeriod: Int = 30,
        val isEn: Boolean = false,
        val exportedAtMillis: Long = System.currentTimeMillis()
    )

    fun buildExportFileName(
        periodLabel: String,
        extension: String,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val sanitizedPeriod = periodLabel
            .replace(Regex("""[^A-Za-z0-9]+"""), "_")
            .trim('_')
            .ifBlank { "Laporan" }
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(exportedAtMillis)
        val cleanExt = extension.trimStart('.').lowercase(Locale.ROOT)
        return "Laporan_SAKU_${sanitizedPeriod}_$dateStamp.$cleanExt"
    }

    fun writeXlsx(
        outputStream: OutputStream,
        transactions: List<TransactionItem>,
        metadata: ExportMetadata
    ) {
        val isEn = metadata.isEn

        val sheetSummaryName = if (isEn) "Summary" else "Ringkasan"
        val sheetTxName = if (isEn) "Transactions" else "Transaksi"
        val sheetCategoryName = if (isEn) "By Category" else "Per Kategori"

        val sortedTxs = transactions.sortedByDescending { it.timestampMillis }
        val rows = sortedTxs.mapIndexed { idx, tx ->
            val signedAmount = if (tx.isExpense) -abs(tx.amount) else abs(tx.amount)
            ExportRow(
                no = idx + 1,
                serialDate = millisToExcelSerialDate(tx.timestampMillis),
                isoDate = formatIsoDate(tx.timestampMillis),
                timeText = formatTimeText(tx.timestampMillis, tx.dateText),
                title = SakuTextLocalization.localizeTransactionTitle(tx.title, isEn),
                category = categoryLabelForReport(tx.categoryType, tx.isExpense, isEn),
                pocket = when {
                    tx.pocketName.isNotBlank() -> SakuTextLocalization.localizePocketName(tx.pocketName, isEn)
                    tx.isDirectAssetExpense -> if (isEn) "Direct from Asset" else "Langsung dari Aset"
                    else -> if (isEn) "Asset Account" else "Akun Aset"
                },
                type = if (tx.isExpense) {
                    if (isEn) "Expense" else "Pengeluaran"
                } else {
                    if (isEn) "Income" else "Pemasukan"
                },
                signedAmount = signedAmount,
                method = tx.method.ifBlank { "Manual" },
                notes = tx.notes
            )
        }

        val totalIncome = rows.filter { it.signedAmount > 0L }.sumOf { it.signedAmount }
        val totalExpense = rows.filter { it.signedAmount < 0L }.sumOf { abs(it.signedAmount) }
        val netBalance = totalIncome - totalExpense
        val safeDays = metadata.daysInPeriod.coerceAtLeast(1)
        val dailyAverage = if (rows.any { it.signedAmount < 0L }) totalExpense / safeDays else 0L

        val summarySheetXml = buildSummarySheetXml(
            metadata = metadata,
            txSheetName = sheetTxName,
            txCount = rows.size,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netBalance = netBalance,
            dailyAverage = dailyAverage
        )
        val txSheetXml = buildTransactionsSheetXml(
            rows = rows,
            netBalance = netBalance,
            isEn = isEn
        )
        val categorySheetXml = buildCategorySheetXml(
            rows = rows,
            txSheetName = sheetTxName,
            totalExpense = totalExpense,
            isEn = isEn
        )

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml(sheetSummaryName, sheetTxName, sheetCategoryName))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", summarySheetXml)
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", txSheetXml)
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", categorySheetXml)
        }
    }

    fun writeCsv(
        outputStream: OutputStream,
        transactions: List<TransactionItem>,
        metadata: ExportMetadata
    ) {
        val isEn = metadata.isEn
        val sortedTxs = transactions.sortedByDescending { it.timestampMillis }

        OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
            // UTF-8 BOM for clean Unicode rendering in Excel
            writer.write("\uFEFF")
            if (isEn) {
                writer.write("No,Date,Time,Transaction Title,Category,Pocket,Type,Amount (IDR),Method,Notes,Period,Range,Scope\n")
            } else {
                writer.write("No,Tanggal,Waktu,Judul Transaksi,Kategori,Pos Kantong,Tipe,Nominal (Rp),Metode,Catatan,Periode,Rentang,Cakupan\n")
            }

            sortedTxs.forEachIndexed { idx, tx ->
                val signedAmount = if (tx.isExpense) -abs(tx.amount) else abs(tx.amount)
                val typeLabel = if (tx.isExpense) {
                    if (isEn) "Expense" else "Pengeluaran"
                } else {
                    if (isEn) "Income" else "Pemasukan"
                }
                val fields = listOf(
                    (idx + 1).toString(),
                    formatIsoDate(tx.timestampMillis),
                    formatTimeText(tx.timestampMillis, tx.dateText),
                    csvCell(SakuTextLocalization.localizeTransactionTitle(tx.title, isEn)),
                    csvCell(categoryLabelForReport(tx.categoryType, tx.isExpense, isEn)),
                    csvCell(SakuTextLocalization.localizePocketName(tx.pocketName, isEn)),
                    csvCell(typeLabel),
                    signedAmount.toString(),
                    csvCell(tx.method.ifBlank { "Manual" }),
                    csvCell(tx.notes),
                    csvCell(metadata.periodLabel),
                    csvCell(metadata.dateRangeText),
                    csvCell(metadata.scopeLabel)
                )
                writer.write(fields.joinToString(","))
                writer.write("\n")
            }
            writer.flush()
        }
    }

    private data class ExportRow(
        val no: Int,
        val serialDate: Int,
        val isoDate: String,
        val timeText: String,
        val title: String,
        val category: String,
        val pocket: String,
        val type: String,
        val signedAmount: Long,
        val method: String,
        val notes: String
    )

    private fun buildSummarySheetXml(
        metadata: ExportMetadata,
        txSheetName: String,
        txCount: Int,
        totalIncome: Long,
        totalExpense: Long,
        netBalance: Long,
        dailyAverage: Long
    ): String {
        val isEn = metadata.isEn
        val lastTxRow = (txCount + 1).coerceAtLeast(2)
        val quotedTxSheet = quoteSheetName(txSheetName)
        val incomeLabel = if (isEn) "Income" else "Pemasukan"
        val expenseLabel = if (isEn) "Expense" else "Pengeluaran"
        val exportedAtText = SakuDateUtils.formatTimestamp(metadata.exportedAtMillis, isEn = isEn)

        val sb = StringBuilder(4096)
        sb.append(XML_HEADER)
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="32" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="28" customWidth="1"/>""")
        sb.append("""</cols>""")
        sb.append("""<sheetData>""")

        // Title
        sb.append("""<row r="1" ht="26" customHeight="1">""")
        sb.append(inlineStringCell("A1", STYLE_TITLE, if (isEn) "SAKU FINANCIAL REPORT" else "LAPORAN KEUANGAN SAKU"))
        sb.append("""</row>""")

        // Metadata block
        sb.append("""<row r="3">""")
        sb.append(inlineStringCell("A3", STYLE_META_LABEL, if (isEn) "Report Period" else "Periode Laporan"))
        sb.append(inlineStringCell("B3", STYLE_META_VALUE, metadata.periodLabel))
        sb.append("""</row>""")

        sb.append("""<row r="4">""")
        sb.append(inlineStringCell("A4", STYLE_META_LABEL, if (isEn) "Date Range" else "Rentang Tanggal"))
        sb.append(inlineStringCell("B4", STYLE_META_VALUE, metadata.dateRangeText))
        sb.append("""</row>""")

        sb.append("""<row r="5">""")
        sb.append(inlineStringCell("A5", STYLE_META_LABEL, if (isEn) "Data Scope" else "Cakupan Data"))
        sb.append(inlineStringCell("B5", STYLE_META_VALUE, metadata.scopeLabel))
        sb.append("""</row>""")

        sb.append("""<row r="6">""")
        sb.append(inlineStringCell("A6", STYLE_META_LABEL, if (isEn) "Exported At" else "Waktu Ekspor"))
        sb.append(inlineStringCell("B6", STYLE_META_VALUE, exportedAtText))
        sb.append("""</row>""")

        // KPI Table Header
        sb.append("""<row r="8" ht="22" customHeight="1">""")
        sb.append(inlineStringCell("A8", STYLE_HEADER, if (isEn) "Financial Metric" else "Ringkasan Keuangan"))
        sb.append(inlineStringCell("B8", STYLE_HEADER, if (isEn) "Value" else "Nilai"))
        sb.append("""</row>""")

        val incomeFormula = if (txCount > 0) {
            """SUMIF($quotedTxSheet!G2:G$lastTxRow,"$incomeLabel",$quotedTxSheet!H2:H$lastTxRow)"""
        } else {
            "0"
        }
        val expenseFormula = if (txCount > 0) {
            """-SUMIF($quotedTxSheet!G2:G$lastTxRow,"$expenseLabel",$quotedTxSheet!H2:H$lastTxRow)"""
        } else {
            "0"
        }
        val countFormula = if (txCount > 0) """COUNTA($quotedTxSheet!A2:A$lastTxRow)""" else "0"

        sb.append("""<row r="9">""")
        sb.append(inlineStringCell("A9", STYLE_CELL_TEXT, if (isEn) "Total Income" else "Total Pemasukan"))
        sb.append(formulaCell("B9", STYLE_RUPIAH_INCOME, incomeFormula, totalIncome.toString()))
        sb.append("""</row>""")

        sb.append("""<row r="10">""")
        sb.append(inlineStringCell("A10", STYLE_CELL_TEXT, if (isEn) "Total Expenses" else "Total Pengeluaran"))
        sb.append(formulaCell("B10", STYLE_RUPIAH_EXPENSE, expenseFormula, totalExpense.toString()))
        sb.append("""</row>""")

        sb.append("""<row r="11">""")
        sb.append(inlineStringCell("A11", STYLE_TOTAL_LABEL, if (isEn) "Net Cashflow" else "Arus Kas Bersih"))
        sb.append(formulaCell("B11", STYLE_TOTAL_RUPIAH, "B9-B10", netBalance.toString()))
        sb.append("""</row>""")

        sb.append("""<row r="12">""")
        sb.append(inlineStringCell("A12", STYLE_CELL_TEXT, if (isEn) "Daily Average Expense" else "Rata-rata Pengeluaran Harian"))
        sb.append(numberCell("B12", STYLE_RUPIAH, dailyAverage.toString()))
        sb.append("""</row>""")

        sb.append("""<row r="13">""")
        sb.append(inlineStringCell("A13", STYLE_CELL_TEXT, if (isEn) "Total Transactions" else "Jumlah Transaksi"))
        sb.append(formulaCell("B13", STYLE_INT, countFormula, txCount.toString()))
        sb.append("""</row>""")

        sb.append("""</sheetData>""")
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    private fun buildTransactionsSheetXml(
        rows: List<ExportRow>,
        netBalance: Long,
        isEn: Boolean
    ): String {
        val maxTitleLen = rows.maxOfOrNull { it.title.length } ?: 16
        val maxCatLen = rows.maxOfOrNull { it.category.length } ?: 16
        val maxPocketLen = rows.maxOfOrNull { it.pocket.length } ?: 16
        val maxMethodLen = rows.maxOfOrNull { it.method.length } ?: 12
        val maxNotesLen = rows.maxOfOrNull { it.notes.length } ?: 18

        val sb = StringBuilder(8192)
        sb.append(XML_HEADER)
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView tabSelected="1" workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="6" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="13" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="9" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="${(maxTitleLen + 4).coerceIn(22, 42)}" customWidth="1"/>""")
        sb.append("""<col min="5" max="5" width="${(maxCatLen + 4).coerceIn(18, 28)}" customWidth="1"/>""")
        sb.append("""<col min="6" max="6" width="${(maxPocketLen + 4).coerceIn(18, 28)}" customWidth="1"/>""")
        sb.append("""<col min="7" max="7" width="14" customWidth="1"/>""")
        sb.append("""<col min="8" max="8" width="19" customWidth="1"/>""")
        sb.append("""<col min="9" max="9" width="${(maxMethodLen + 4).coerceIn(14, 24)}" customWidth="1"/>""")
        sb.append("""<col min="10" max="10" width="${(maxNotesLen + 4).coerceIn(18, 45)}" customWidth="1"/>""")
        sb.append("""</cols>""")
        sb.append("""<sheetData>""")

        // Row 1: Pure table headers (ready for Excel Filter & Sort)
        val headers = if (isEn) {
            listOf("No", "Date", "Time", "Transaction Title", "Category", "Pocket", "Type", "Amount (IDR)", "Method", "Notes")
        } else {
            listOf("No", "Tanggal", "Waktu", "Judul Transaksi", "Kategori", "Pos Kantong", "Tipe", "Nominal (Rp)", "Metode", "Catatan")
        }
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        headers.forEachIndexed { colIdx, title ->
            sb.append(inlineStringCell("${colLetter(colIdx)}1", STYLE_HEADER, title))
        }
        sb.append("""</row>""")

        rows.forEachIndexed { idx, row ->
            val r = idx + 2
            val amountStyle = if (row.signedAmount >= 0L) STYLE_RUPIAH_INCOME else STYLE_RUPIAH_EXPENSE
            sb.append("""<row r="$r">""")
            sb.append(numberCell("A$r", STYLE_CELL_CENTER, row.no.toString()))
            sb.append(numberCell("B$r", STYLE_DATE, row.serialDate.toString()))
            sb.append(inlineStringCell("C$r", STYLE_CELL_CENTER, row.timeText))
            sb.append(inlineStringCell("D$r", STYLE_CELL_TEXT, row.title))
            sb.append(inlineStringCell("E$r", STYLE_CELL_TEXT, row.category))
            sb.append(inlineStringCell("F$r", STYLE_CELL_TEXT, row.pocket))
            sb.append(inlineStringCell("G$r", STYLE_CELL_CENTER, row.type))
            sb.append(numberCell("H$r", amountStyle, row.signedAmount.toString()))
            sb.append(inlineStringCell("I$r", STYLE_CELL_CENTER, row.method))
            sb.append(inlineStringCell("J$r", STYLE_CELL_TEXT, row.notes))
            sb.append("""</row>""")
        }

        val lastDataRow = rows.size + 1
        val totalRow = lastDataRow + 1
        val sumFormula = if (rows.isNotEmpty()) "SUM(H2:H$lastDataRow)" else "0"
        sb.append("""<row r="$totalRow" ht="22" customHeight="1">""")
        sb.append(inlineStringCell("A$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(inlineStringCell("B$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(inlineStringCell("C$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(inlineStringCell("D$totalRow", STYLE_TOTAL_LABEL, if (isEn) "NET TOTAL" else "TOTAL BERSIH"))
        sb.append(inlineStringCell("E$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(inlineStringCell("F$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(inlineStringCell("G$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(formulaCell("H$totalRow", STYLE_TOTAL_RUPIAH, sumFormula, netBalance.toString()))
        sb.append(inlineStringCell("I$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append(inlineStringCell("J$totalRow", STYLE_TOTAL_LABEL, ""))
        sb.append("""</row>""")

        sb.append("""</sheetData>""")
        if (rows.isNotEmpty()) {
            sb.append("""<autoFilter ref="A1:J$lastDataRow"/>""")
        }
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    private fun buildCategorySheetXml(
        rows: List<ExportRow>,
        txSheetName: String,
        totalExpense: Long,
        isEn: Boolean
    ): String {
        val expenseCategories = listOf(
            categoryLabelForReport(CategoryType.FOOD, isExpense = true, isEn = isEn),
            categoryLabelForReport(CategoryType.TRANSPORT, isExpense = true, isEn = isEn),
            categoryLabelForReport(CategoryType.ENTERTAINMENT, isExpense = true, isEn = isEn),
            categoryLabelForReport(CategoryType.GENERAL, isExpense = true, isEn = isEn)
        )
        val expenseLabel = if (isEn) "Expense" else "Pengeluaran"
        val expenseRows = rows.filter { it.signedAmount < 0L }
        val lastTxRow = (rows.size + 1).coerceAtLeast(2)
        val quotedTxSheet = quoteSheetName(txSheetName)

        val sb = StringBuilder(4096)
        sb.append(XML_HEADER)
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="24" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="18" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="22" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="14" customWidth="1"/>""")
        sb.append("""</cols>""")
        sb.append("""<sheetData>""")

        sb.append("""<row r="1" ht="24" customHeight="1">""")
        sb.append(inlineStringCell("A1", STYLE_TITLE, if (isEn) "EXPENSE BREAKDOWN BY CATEGORY" else "RINCIAN PENGELUARAN PER KATEGORI"))
        sb.append("""</row>""")

        sb.append("""<row r="3" ht="22" customHeight="1">""")
        sb.append(inlineStringCell("A3", STYLE_HEADER, if (isEn) "Category" else "Kategori"))
        sb.append(inlineStringCell("B3", STYLE_HEADER, if (isEn) "Transactions" else "Jumlah Transaksi"))
        sb.append(inlineStringCell("C3", STYLE_HEADER, if (isEn) "Total Expense (IDR)" else "Total Pengeluaran (Rp)"))
        sb.append(inlineStringCell("D3", STYLE_HEADER, if (isEn) "Share" else "Persentase"))
        sb.append("""</row>""")

        val startRow = 4
        val totalRow = startRow + expenseCategories.size

        expenseCategories.forEachIndexed { idx, catName ->
            val r = startRow + idx
            val matching = expenseRows.filter { it.category == catName }
            val catCount = matching.size
            val catTotal = matching.sumOf { abs(it.signedAmount) }
            val catShare = if (totalExpense > 0L) catTotal.toDouble() / totalExpense.toDouble() else 0.0

            val countFormula = if (rows.isNotEmpty()) {
                """COUNTIFS($quotedTxSheet!E2:E$lastTxRow,A$r,$quotedTxSheet!G2:G$lastTxRow,"$expenseLabel")"""
            } else {
                "0"
            }
            val sumFormula = if (rows.isNotEmpty()) {
                """-SUMIFS($quotedTxSheet!H2:H$lastTxRow,$quotedTxSheet!E2:E$lastTxRow,A$r,$quotedTxSheet!G2:G$lastTxRow,"$expenseLabel")"""
            } else {
                "0"
            }
            val pctFormula = """IF(${'$'}C${'$'}$totalRow>0,C$r/${'$'}C${'$'}$totalRow,0)"""

            sb.append("""<row r="$r">""")
            sb.append(inlineStringCell("A$r", STYLE_CELL_TEXT, catName))
            sb.append(formulaCell("B$r", STYLE_INT, countFormula, catCount.toString()))
            sb.append(formulaCell("C$r", STYLE_RUPIAH, sumFormula, catTotal.toString()))
            sb.append(formulaCell("D$r", STYLE_PERCENT, pctFormula, String.format(Locale.ROOT, "%.4f", catShare)))
            sb.append("""</row>""")
        }

        val endDataRow = totalRow - 1
        val totalShare = if (totalExpense > 0L) "1" else "0"
        sb.append("""<row r="$totalRow" ht="22" customHeight="1">""")
        sb.append(inlineStringCell("A$totalRow", STYLE_TOTAL_LABEL, if (isEn) "Total" else "Total"))
        sb.append(formulaCell("B$totalRow", STYLE_TOTAL_INT, "SUM(B$startRow:B$endDataRow)", expenseRows.size.toString()))
        sb.append(formulaCell("C$totalRow", STYLE_TOTAL_RUPIAH, "SUM(C$startRow:C$endDataRow)", totalExpense.toString()))
        sb.append(formulaCell("D$totalRow", STYLE_TOTAL_PERCENT, "SUM(D$startRow:D$endDataRow)", totalShare))
        sb.append("""</row>""")

        sb.append("""</sheetData>""")
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    internal fun categoryLabelForReport(
        categoryType: CategoryType,
        isExpense: Boolean,
        isEn: Boolean
    ): String {
        if (!isExpense && categoryType == CategoryType.INCOME) {
            return if (isEn) "Income" else "Pemasukan"
        }
        return when (categoryType) {
            CategoryType.FOOD -> if (isEn) "Food & Beverage" else "Makan & Minum"
            CategoryType.TRANSPORT -> if (isEn) "Transportation" else "Transportasi"
            CategoryType.ENTERTAINMENT -> if (isEn) "Entertainment" else "Keinginan & Hiburan"
            CategoryType.INCOME -> if (isEn) "Income" else "Pemasukan"
            CategoryType.GENERAL -> if (isEn) "Bills & Utilities" else "Tagihan & Lainnya"
        }
    }

    internal fun millisToExcelSerialDate(millis: Long): Int {
        val localCal = Calendar.getInstance().apply { timeInMillis = millis }
        val targetUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        val epochUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
        }
        val diffMillis = targetUtc.timeInMillis - epochUtc.timeInMillis
        return (diffMillis / 86_400_000L).toInt()
    }

    private fun formatIsoDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.ROOT,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun formatTimeText(millis: Long, dateText: String): String {
        val fromDateText = dateText.substringAfter(",", "").trim()
        if (Regex("""^\d{1,2}:\d{2}$""").matches(fromDateText)) {
            return fromDateText.padStart(5, '0')
        }
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.ROOT,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    private fun csvCell(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw.first() in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val escaped = neutralized.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
        return "\"$escaped\""
    }

    private fun inlineStringCell(ref: String, styleId: Int, text: String): String {
        val sanitized = escapeXml(stripInvalidXmlChars(text))
        return """<c r="$ref" s="$styleId" t="inlineStr"><is><t xml:space="preserve">$sanitized</t></is></c>"""
    }

    private fun numberCell(ref: String, styleId: Int, numericValue: String): String {
        return """<c r="$ref" s="$styleId"><v>$numericValue</v></c>"""
    }

    private fun formulaCell(ref: String, styleId: Int, formula: String, cachedValue: String): String {
        val escapedFormula = escapeXml(formula)
        return """<c r="$ref" s="$styleId"><f>$escapedFormula</f><v>$cachedValue</v></c>"""
    }

    private fun quoteSheetName(name: String): String {
        val safe = name.replace("'", "''")
        return "'$safe'"
    }

    private fun colLetter(index: Int): String {
        return ('A'.code + index).toChar().toString()
    }

    private fun stripInvalidXmlChars(text: String): String {
        return buildString(text.length) {
            for (ch in text) {
                val code = ch.code
                if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                    append(ch)
                }
            }
        }
    }

    private fun escapeXml(text: String): String {
        return buildString(text.length) {
            for (ch in text) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(): String = """
        $XML_HEADER
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        $XML_HEADER
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(sheet1: String, sheet2: String, sheet3: String): String = """
        $XML_HEADER
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="${escapeXml(sheet1)}" sheetId="1" r:id="rId1"/>
            <sheet name="${escapeXml(sheet2)}" sheetId="2" r:id="rId2"/>
            <sheet name="${escapeXml(sheet3)}" sheetId="3" r:id="rId3"/>
          </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelsXml(): String = """
        $XML_HEADER
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
          <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun stylesXml(): String = """
        $XML_HEADER
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <numFmts count="4">
            <numFmt numFmtId="164" formatCode="#,##0"/>
            <numFmt numFmtId="165" formatCode="&quot;Rp &quot;#,##0;[Red]-&quot;Rp &quot;#,##0;&quot;Rp &quot;0"/>
            <numFmt numFmtId="166" formatCode="dd/mm/yyyy"/>
            <numFmt numFmtId="167" formatCode="0.0%"/>
          </numFmts>
          <fonts count="7">
            <font><sz val="11"/><color rgb="FF142921"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FF142921"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
            <font><b/><sz val="14"/><color rgb="FF114232"/><name val="Calibri"/></font>
            <font><sz val="10"/><color rgb="FF52605B"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FF10B981"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FFDC2626"/><name val="Calibri"/></font>
          </fonts>
          <fills count="5">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF114232"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFEAF3EF"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFF7F5EE"/></patternFill></fill>
          </fills>
          <borders count="2">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border>
              <left style="thin"><color rgb="FFD1CDBF"/></left>
              <right style="thin"><color rgb="FFD1CDBF"/></right>
              <top style="thin"><color rgb="FFD1CDBF"/></top>
              <bottom style="thin"><color rgb="FFD1CDBF"/></bottom>
              <diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="17">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/>
            <xf numFmtId="0" fontId="4" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
            <xf numFmtId="166" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
            <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="165" fontId="5" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="165" fontId="6" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="0" fontId="1" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
            <xf numFmtId="165" fontId="1" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="164" fontId="1" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="167" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
            <xf numFmtId="167" fontId="1" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
          </cellXfs>
          <cellStyles count="1">
            <cellStyle name="Normal" xfId="0" builtinId="0"/>
          </cellStyles>
        </styleSheet>
    """.trimIndent()

    private const val XML_HEADER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""

    private const val STYLE_TITLE = 1
    private const val STYLE_META_LABEL = 2
    private const val STYLE_META_VALUE = 3
    private const val STYLE_HEADER = 4
    private const val STYLE_CELL_TEXT = 5
    private const val STYLE_CELL_CENTER = 6
    private const val STYLE_DATE = 7
    private const val STYLE_INT = 8
    private const val STYLE_RUPIAH = 9
    private const val STYLE_RUPIAH_INCOME = 10
    private const val STYLE_RUPIAH_EXPENSE = 11
    private const val STYLE_TOTAL_LABEL = 12
    private const val STYLE_TOTAL_RUPIAH = 13
    private const val STYLE_TOTAL_INT = 14
    private const val STYLE_PERCENT = 15
    private const val STYLE_TOTAL_PERCENT = 16
}
