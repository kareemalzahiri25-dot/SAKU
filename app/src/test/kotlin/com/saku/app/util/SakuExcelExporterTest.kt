package com.saku.app.util

import com.saku.app.data.CategoryType
import com.saku.app.data.TransactionItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class SakuExcelExporterTest {

    private fun sampleTransactions(): List<TransactionItem> {
        val nov22 = SakuDateUtils.parseDateTextToMillis("22 Nov 2026, 11:20")
        val nov15 = SakuDateUtils.parseDateTextToMillis("15 Nov 2026, 09:05")
        val nov05 = SakuDateUtils.parseDateTextToMillis("05 Nov 2026, 18:45")
        return listOf(
            TransactionItem(
                id = "tx_1",
                title = "Gaji & Bonus <November>",
                subtitle = "",
                amount = 8_500_000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "Gaji Bulanan",
                dateText = "05 Nov 2026, 18:45",
                method = "Transfer",
                notes = "=SUM(A1:A2) catatan & \"kutip\"",
                timestampMillis = nov05
            ),
            TransactionItem(
                id = "tx_2",
                title = "Belanja Harian",
                subtitle = "",
                amount = -350_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                dateText = "22 Nov 2026, 11:20",
                method = "Scan Struk OCR",
                notes = "Sayur & buah",
                timestampMillis = nov22
            ),
            TransactionItem(
                id = "tx_3",
                title = "Isi Bensin",
                subtitle = "",
                amount = -150_000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                dateText = "15 Nov 2026, 09:05",
                method = "Manual",
                notes = "Pertamax",
                timestampMillis = nov15
            )
        )
    }

    @Test
    fun writeXlsx_generatesValidMultiSheetWorkbookWithFormulasAndXmlEscaping() {
        val out = ByteArrayOutputStream()
        val metadata = SakuExcelExporter.ExportMetadata(
            periodLabel = "November 2026",
            dateRangeText = "1 - 30 Nov 2026",
            scopeLabel = "Semua transaksi periode ini",
            daysInPeriod = 30,
            isEn = false,
            exportedAtMillis = SakuDateUtils.parseDateTextToMillis("25 Nov 2026, 10:00")
        )

        SakuExcelExporter.writeXlsx(out, sampleTransactions(), metadata)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val expectedParts = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
            "xl/worksheets/sheet3.xml"
        )
        expectedParts.forEach { part ->
            assertTrue("Missing OOXML part: $part", entries.containsKey(part))
        }

        // Verify every XML entry parses cleanly with strict DOM parser
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.forEach { (name, xml) ->
            dbf.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(StandardCharsets.UTF_8)))
            assertTrue("Empty XML part: $name", xml.isNotBlank())
        }

        val workbook = entries.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("Ringkasan"))
        assertTrue(workbook.contains("Transaksi"))
        assertTrue(workbook.contains("Per Kategori"))

        val sheet1 = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet1.contains("SUMIF"))
        assertTrue(sheet1.contains("<v>8500000</v>"))
        assertTrue(sheet1.contains("<v>500000</v>"))
        assertTrue(sheet1.contains("<v>8000000</v>"))

        val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
        assertTrue(sheet2.contains("""state="frozen""""))
        assertTrue(sheet2.contains("""<autoFilter ref="A1:J4"/>"""))
        assertTrue(sheet2.contains("Gaji &amp; Bonus &lt;November&gt;"))
        assertTrue(sheet2.contains("Makan &amp; Minum"))
        assertTrue(sheet2.contains("<v>-350000</v>"))
        assertTrue(sheet2.contains("SUM(H2:H4)"))

        val sheet3 = entries.getValue("xl/worksheets/sheet3.xml")
        assertTrue(sheet3.contains("COUNTIFS"))
        assertTrue(sheet3.contains("SUMIFS"))
    }

    @Test
    fun writeCsv_usesStandardCommaFormatAndFormulaInjectionProtection() {
        val out = ByteArrayOutputStream()
        val metadata = SakuExcelExporter.ExportMetadata(
            periodLabel = "November 2026",
            dateRangeText = "1 - 30 Nov 2026",
            scopeLabel = "Semua transaksi periode ini",
            daysInPeriod = 30,
            isEn = false
        )

        SakuExcelExporter.writeCsv(out, sampleTransactions(), metadata)
        val csvText = out.toByteArray().toString(StandardCharsets.UTF_8)

        assertTrue(csvText.startsWith("\uFEFFNo,Tanggal,Waktu,Judul Transaksi"))
        assertTrue(csvText.contains("\"'=SUM(A1:A2) catatan & \"\"kutip\"\"\""))
        assertTrue(csvText.contains(",-350000,"))
        assertTrue(csvText.contains(",8500000,"))
    }

    @Test
    fun buildExportFileName_sanitizesPeriodAndFormatsDate() {
        val fixedMillis = SakuDateUtils.parseDateTextToMillis("01 Des 2026, 08:00")
        val fileName = SakuExcelExporter.buildExportFileName("16 - 22 Nov 2026", "xlsx", fixedMillis)
        assertEquals("Laporan_SAKU_16_22_Nov_2026_20261201.xlsx", fileName)
    }
}
