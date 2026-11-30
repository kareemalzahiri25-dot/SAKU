package com.saku.app.data.ocr

import com.saku.app.data.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LocalReceiptOcrServiceTest {

    private val defaultPockets = listOf(
        "Kebutuhan Pokok",
        "Transportasi",
        "Dana Darurat",
        "Tabungan Masa Depan",
        "Keinginan & Hiburan"
    )

    @Test
    fun parseReceiptText_extractsSupermarketTotalMerchantDateAndPocket() {
        val receipt = """
            SUPERINDO KELAPA GADING
            Jl. Boulevard Raya No. 12
            Tanggal: 29/11/2026 14:35
            Beras Pandan Wangi 5kg   75.000
            Minyak Goreng 2L         38.500
            SUBTOTAL                113.500
            DISKON                    5.000
            GRAND TOTAL            Rp 108.500
            QRIS BCA                108.500
            Terima Kasih
        """.trimIndent()

        val result = LocalReceiptOcrService.parseReceiptText(
            rawText = receipt,
            availablePockets = defaultPockets,
            isEn = false
        )

        assertEquals("SUPERINDO KELAPA GADING", result.merchant)
        assertEquals(108_500L, result.amount)
        assertEquals(CategoryType.FOOD, result.categoryType)
        assertEquals("Kebutuhan Pokok", result.suggestedPocket)
        val cal = Calendar.getInstance().apply { timeInMillis = result.timestampMillis }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, cal.get(Calendar.MONTH))
        assertEquals(29, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun parseReceiptText_extractsFuelReceiptAndSuggestsTransport() {
        val receipt = """
            SPBU PERTAMINA 34.12901
            2026-11-28 08:20
            PERTAMAX 10 LITER
            TOTAL BAYAR : Rp 135.000,00
            TUNAI       : Rp 150.000,00
            KEMBALI     : Rp 15.000,00
        """.trimIndent()

        val result = LocalReceiptOcrService.parseReceiptText(
            rawText = receipt,
            availablePockets = defaultPockets,
            isEn = false
        )

        assertEquals("SPBU PERTAMINA 34.12901", result.merchant)
        assertEquals(135_000L, result.amount)
        assertEquals(CategoryType.TRANSPORT, result.categoryType)
        assertEquals("Transportasi", result.suggestedPocket)
    }

    @Test
    fun extractCurrencyValues_ignoresYearsAndDates() {
        val values = LocalReceiptOcrService.extractCurrencyValues("Tanggal 29/11/2026 14:30 Total Rp 250.000")
        assertTrue(values.contains(250_000L))
        assertTrue(values.none { it == 2026L })
    }
}
