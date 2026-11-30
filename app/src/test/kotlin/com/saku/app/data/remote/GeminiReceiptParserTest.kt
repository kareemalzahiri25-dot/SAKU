package com.saku.app.data.remote

import com.saku.app.data.CategoryType
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
        assertEquals("Alfamart", parsed!!.merchant)
        assertEquals(75_500L, parsed.amount)
        assertEquals(CategoryType.FOOD, parsed.categoryType)
        assertEquals("Kebutuhan Pokok", parsed.suggestedPocket)
        val (year, month) = SakuDateUtils.yearMonthOf(parsed.timestampMillis)
        assertEquals(2026, year)
        assertEquals(11, month)
    }
}
