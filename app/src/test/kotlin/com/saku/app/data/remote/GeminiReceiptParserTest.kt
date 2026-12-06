package com.saku.app.data.remote

import com.saku.app.data.CategoryType
import com.saku.app.data.scanner.PaymentMethodOption
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiReceiptParserTest {

    @Test
    fun parseScanResponse_normalizesIsoDateAndMatchesPocket() {
        val jsonPayload = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"merchant\":\"Alfamart\",\"amount\":75500,\"isoDate\":\"2026-11-29 15:10\",\"date\":\"29/11/2026\",\"notes\":\"Air mineral & roti\",\"category\":\"FOOD\",\"pocket\":\"Kebutuhan Pokok\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiReceiptService.parseScanResponse(
            responseBody = jsonPayload,
            availablePockets = listOf("Kebutuhan Pokok", "Transportasi"),
            isEn = false
        )

        assertNotNull(parsed)
        assertTrue(parsed!!.isReceipt)
        assertEquals("Alfamart", parsed.merchant)
        assertEquals(75_500L, parsed.amount)
        assertEquals(CategoryType.FOOD, parsed.categoryType)
        assertEquals("Kebutuhan Pokok", parsed.suggestedPocket)
        val (year, month) = SakuDateUtils.yearMonthOf(parsed.timestampMillis)
        assertEquals(2026, year)
        assertEquals(11, month)
    }

    @Test
    fun parseScanResponse_parsesItemsBreakdownAndNonReceiptFlag() {
        val itemizedPayload = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"isReceipt\":true,\"merchant\":\"Kopi Kenangan\",\"isExpense\":true,\"amount\":42000,\"subtotal\":40000,\"discount\":2000,\"tax\":4000,\"paymentMethod\":\"QRIS\",\"isoDate\":\"2026-12-03 10:15\",\"category\":\"FOOD\",\"pocket\":\"Jajan\",\"items\":[{\"name\":\"Kopi Susu\",\"quantity\":2,\"unitPrice\":20000,\"itemCategory\":\"Minuman\"}]}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiReceiptService.parseScanResponse(
            responseBody = itemizedPayload,
            availablePockets = listOf("Jajan", "Transportasi"),
            isEn = false
        )

        assertNotNull(parsed)
        assertTrue(parsed!!.isReceipt)
        assertEquals(40_000L, parsed.subtotal)
        assertEquals(2_000L, parsed.discount)
        assertEquals(4_000L, parsed.tax)
        assertEquals(PaymentMethodOption.QRIS, parsed.paymentMethod)
        assertEquals(1, parsed.items.size)
        assertEquals("Kopi Susu", parsed.items.first().name)
        assertEquals(2, parsed.items.first().quantity)

        val nonReceiptPayload = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"isReceipt\":false,\"merchant\":\"\",\"amount\":0,\"category\":\"GENERAL\",\"pocket\":\"\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val nonReceipt = GeminiReceiptService.parseScanResponse(
            responseBody = nonReceiptPayload,
            availablePockets = listOf("Jajan"),
            isEn = false
        )
        assertNotNull(nonReceipt)
        assertFalse(nonReceipt!!.isReceipt)
    }
}
