package com.saku.app.data.scanner

import com.saku.app.data.CategoryType
import com.saku.app.data.scanner.mock.MockReceiptSamples
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptModelsTest {

    @Test
    fun localOcrSample_focusesOnCoreFieldsWithoutItemsOrForcedPaymentMethod() {
        val sample = MockReceiptSamples.createLocalOcrSample(imageUri = null, isEn = false)

        assertEquals(ScannerMode.LOCAL_OCR, sample.metadata.source)
        assertEquals(FieldExtractionStatus.READ_SUCCESS, sample.metadata.overallStatus)
        assertEquals("Indomaret", sample.storeInfo.storeName)
        assertEquals("01/12/2026", sample.transactionInfo.dateText)
        assertEquals("", sample.transactionInfo.timeText)
        assertNull(sample.transactionInfo.categoryType)
        assertEquals(125_000L, sample.paymentBreakdown.totalAmount)
        assertNull(sample.paymentBreakdown.paymentMethod)
        assertTrue(sample.items.isEmpty())
        assertNull(sample.paymentBreakdown.subtotal)
        assertTrue(sample.metadata.isMockData)
    }

    @Test
    fun geminiSample_includesStructuredItemsAndPaymentBreakdownWithoutForcingPaymentMethod() {
        val sample = MockReceiptSamples.createGeminiSmartSample(imageUri = null, isEn = false)

        assertEquals(ScannerMode.GEMINI_AI, sample.metadata.source)
        assertEquals(FieldExtractionStatus.READ_SUCCESS, sample.metadata.overallStatus)
        assertEquals(3, sample.items.size)
        assertEquals(17_500L, sample.items.first().subtotal)
        assertEquals(117_000L, sample.paymentBreakdown.subtotal)
        assertEquals(2_000L, sample.paymentBreakdown.discount)
        assertEquals(10_000L, sample.paymentBreakdown.tax)
        assertEquals(125_000L, sample.paymentBreakdown.totalAmount)
        assertNull(sample.paymentBreakdown.paymentMethod)
        assertEquals(ValidationStatus.CONSISTENT, sample.validation.status)
    }

    @Test
    fun recomputeValidation_detectsDiscrepancyWhenTotalOrItemsChange() {
        val sample = MockReceiptSamples.createGeminiSmartSample(imageUri = null, isEn = false)
        val updated = sample.copy(
            paymentBreakdown = sample.paymentBreakdown.copy(totalAmount = 130_000L)
        ).recomputeValidation()

        assertEquals(ValidationStatus.NEEDS_REVIEW, updated.validation.status)
        assertEquals(5_000L, updated.validation.discrepancyAmount)
        assertEquals(125_000L, updated.validation.calculatedTotal)
    }

    @Test
    fun toTransactionSubmission_mapsBothModesThroughSingleContract() {
        val localSubmission = MockReceiptSamples.createLocalOcrSample(null, isEn = false)
            .toTransactionSubmission(
                pocketName = "Kebutuhan Pokok",
                assetId = "asset_1",
                additionalNotes = "",
                isEn = false
            )
        assertEquals("Indomaret", localSubmission.title)
        assertEquals(CategoryType.GENERAL, localSubmission.categoryType)
        assertEquals("Belum dipilih", localSubmission.paymentMethod)
        assertTrue(localSubmission.isMockPrototype)

        val geminiWithMethod = MockReceiptSamples.createGeminiSmartSample(null, isEn = false).let {
            it.copy(paymentBreakdown = it.paymentBreakdown.copy(paymentMethod = PaymentMethodOption.QRIS))
        }
        val geminiSubmission = geminiWithMethod.toTransactionSubmission(
            pocketName = "Kebutuhan Pokok",
            assetId = "asset_1",
            additionalNotes = "Belanja mingguan",
            isEn = false
        )
        assertEquals("Belanja Bulanan", geminiSubmission.title)
        assertEquals(CategoryType.FOOD, geminiSubmission.categoryType)
        assertEquals("QRIS", geminiSubmission.paymentMethod)
        assertEquals("01/12/2026, 18:45", geminiSubmission.dateText)
        assertTrue(geminiSubmission.notes.contains("Indomie Goreng"))
        assertTrue(geminiSubmission.notes.contains("Belanja mingguan"))
    }

    @Test
    fun processors_emitExpectedModeSpecificSteps() = runTest {
        val localStepsSeen = mutableListOf<Int>()
        val localProcessor = LocalOCRProcessor()
        assertEquals(2, localProcessor.processingSteps(isEn = false).size)
        val localResult = localProcessor.processReceipt(null, emptyList(), isEn = false) {
            localStepsSeen += it
        }
        assertEquals(listOf(0, 1), localStepsSeen)
        assertEquals(ScannerMode.LOCAL_OCR, localResult.metadata.source)

        val geminiStepsSeen = mutableListOf<Int>()
        val geminiProcessor = GeminiReceiptProcessor()
        assertEquals(4, geminiProcessor.processingSteps(isEn = false).size)
        val geminiResult = geminiProcessor.processReceipt(null, emptyList(), isEn = false) {
            geminiStepsSeen += it
        }
        assertEquals(listOf(0, 1, 2, 3), geminiStepsSeen)
        assertEquals(ScannerMode.GEMINI_AI, geminiResult.metadata.source)
    }
}
