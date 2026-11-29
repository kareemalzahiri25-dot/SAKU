package com.saku.app.ui.transaction

import androidx.compose.ui.text.AnnotatedString
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuEmerald
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddTransactionLogicTest {

    @Test
    fun parseSafeAmount_handlesEmptyFormattedAndLargeInputsWithoutZeroReset() {
        assertEquals(0L, parseSafeAmount("", 50000L))
        assertEquals(0L, parseSafeAmount("abc", 50000L))
        assertEquals(50000L, parseSafeAmount("50.000", 0L))
        assertEquals(999_999_999_999L, parseSafeAmount("999999999999999999999", 50000L))
    }

    @Test
    fun resolveManualCategoryType_mapsDefaultAndCustomPocketsAccurately() {
        val repoPockets = DefaultDataRepository().pocketsData.value.pockets + PocketDetailItem(
            id = "custom_1",
            name = "Jajan Kopi",
            category = PocketCategory.KEINGINAN,
            spent = 0L,
            limit = 300_000L,
            remaining = 300_000L,
            statusText = "Aman (0%)",
            statusColor = SakuEmerald,
            statusBg = SakuAmberBg,
            accentColor = SakuAmber,
            bgColor = SakuAmberBg,
            categoryType = CategoryType.FOOD
        )

        assertEquals(CategoryType.FOOD, resolveManualCategoryType(true, "Kebutuhan Pokok", repoPockets))
        assertEquals(CategoryType.TRANSPORT, resolveManualCategoryType(true, "Transportasi", repoPockets))
        assertEquals(CategoryType.ENTERTAINMENT, resolveManualCategoryType(true, "Keinginan & Hiburan", repoPockets))
        assertEquals(CategoryType.FOOD, resolveManualCategoryType(true, "Jajan Kopi", repoPockets))
        assertEquals(CategoryType.INCOME, resolveManualCategoryType(false, "Kas Likuid", repoPockets))
    }

    @Test
    fun rupiahDigitsVisualTransformation_formatsThousandsAndPreservesMonotonicOffsets() {
        val transformation = RupiahDigitsVisualTransformation()

        assertEquals("", transformation.filter(AnnotatedString("")).text.text)

        val cases = listOf(
            "5" to "5",
            "500" to "500",
            "5000" to "5.000",
            "50000" to "50.000",
            "1250000" to "1.250.000"
        )

        cases.forEach { (raw, expected) ->
            val result = transformation.filter(AnnotatedString(raw))
            assertEquals(expected, result.text.text)

            var prevTrans = 0
            for (i in 0..raw.length) {
                val mapped = result.offsetMapping.originalToTransformed(i)
                assertTrue("origToTrans out of bounds for $raw at $i: $mapped", mapped in 0..expected.length)
                assertTrue("origToTrans not monotonic for $raw at $i", mapped >= prevTrans)
                prevTrans = mapped
            }

            var prevOrig = 0
            for (j in 0..expected.length) {
                val mapped = result.offsetMapping.transformedToOriginal(j)
                assertTrue("transToOrig out of bounds for $raw at $j: $mapped", mapped in 0..raw.length)
                assertTrue("transToOrig not monotonic for $raw at $j", mapped >= prevOrig)
                prevOrig = mapped
            }
        }
    }
}
