package com.saku.app.data.scanner.mock

import com.saku.app.data.CategoryType
import com.saku.app.data.scanner.ExtractionMetadata
import com.saku.app.data.scanner.FieldExtractionStatus
import com.saku.app.data.scanner.FieldValueOrigin
import com.saku.app.data.scanner.PaymentBreakdown
import com.saku.app.data.scanner.ReceiptData
import com.saku.app.data.scanner.ReceiptField
import com.saku.app.data.scanner.ReceiptItem
import com.saku.app.data.scanner.ScannerMode
import com.saku.app.data.scanner.StoreInfo
import com.saku.app.data.scanner.TransactionInfo

/**
 * Isolated mock data strictly for UI prototype navigation and state demonstration.
 * Never written to production repositories or Room databases.
 */
object MockReceiptSamples {

    fun createLocalOcrSample(
        imageUri: String?,
        isEn: Boolean
    ): ReceiptData {
        return ReceiptData(
            storeInfo = StoreInfo(
                storeName = "Indomaret",
                rawHeaderText = "PT INDOMARCO PRISMATAMA"
            ),
            transactionInfo = TransactionInfo(
                title = "Indomaret",
                isExpense = true,
                dateText = "01/12/2026",
                timeText = "", // Left blank intentionally when unreadable
                timestampMillis = 1_796_122_000_000L,
                categoryType = null // User chooses category when not read
            ),
            items = emptyList(), // Local OCR focuses on core receipt metadata only
            paymentBreakdown = PaymentBreakdown(
                subtotal = null,
                discount = null,
                tax = null,
                additionalFee = null,
                totalAmount = 125_000L,
                paymentMethod = null // Never forced if not detected on receipt
            ),
            metadata = ExtractionMetadata(
                source = ScannerMode.LOCAL_OCR,
                overallStatus = FieldExtractionStatus.READ_SUCCESS,
                fieldStatuses = mapOf(
                    ReceiptField.STORE_NAME to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.TRANSACTION_TITLE to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.DATE to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.TIME to FieldExtractionStatus.UNREAD,
                    ReceiptField.CATEGORY to FieldExtractionStatus.UNREAD,
                    ReceiptField.TOTAL_AMOUNT to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.PAYMENT_METHOD to FieldExtractionStatus.UNREAD
                ),
                fieldOrigins = mapOf(
                    ReceiptField.STORE_NAME to FieldValueOrigin.DIRECT_OCR,
                    ReceiptField.TRANSACTION_TITLE to FieldValueOrigin.DIRECT_OCR,
                    ReceiptField.DATE to FieldValueOrigin.DIRECT_OCR,
                    ReceiptField.TOTAL_AMOUNT to FieldValueOrigin.DIRECT_OCR
                ),
                receiptImageUri = imageUri,
                isMockData = true
            )
        ).recomputeValidation()
    }

    fun createGeminiSmartSample(
        imageUri: String?,
        isEn: Boolean
    ): ReceiptData {
        val sampleItems = listOf(
            ReceiptItem(
                id = "mock_item_1",
                name = "Indomie Goreng",
                rawReceiptText = "INDM GRG 85G",
                quantity = 5,
                unitPrice = 3_500L,
                itemCategory = if (isEn) "Food" else "Makanan",
                origin = FieldValueOrigin.AI_INTERPRETED,
                status = FieldExtractionStatus.READ_SUCCESS
            ),
            ReceiptItem(
                id = "mock_item_2",
                name = if (isEn) "Cooking Oil 2L" else "Minyak Goreng 2L",
                rawReceiptText = "MYK GRG 2L",
                quantity = 1,
                unitPrice = 25_000L,
                itemCategory = if (isEn) "Groceries" else "Kebutuhan Dapur",
                origin = FieldValueOrigin.AI_INTERPRETED,
                status = FieldExtractionStatus.READ_SUCCESS
            ),
            ReceiptItem(
                id = "mock_item_3",
                name = if (isEn) "Other Household Items" else "Barang Lainnya",
                rawReceiptText = "LAINNYA",
                quantity = 1,
                unitPrice = 74_500L,
                itemCategory = if (isEn) "General" else "Umum",
                origin = FieldValueOrigin.DIRECT_OCR,
                status = FieldExtractionStatus.READ_SUCCESS
            )
        )

        return ReceiptData(
            storeInfo = StoreInfo(
                storeName = "Indomaret",
                rawHeaderText = "INDOMARET MARGONDA"
            ),
            transactionInfo = TransactionInfo(
                title = if (isEn) "Monthly Groceries" else "Belanja Bulanan",
                isExpense = true,
                dateText = "01/12/2026",
                timeText = "18:45",
                timestampMillis = 1_796_125_500_000L,
                categoryType = CategoryType.FOOD
            ),
            items = sampleItems,
            paymentBreakdown = PaymentBreakdown(
                subtotal = 117_000L,
                discount = 2_000L,
                tax = 10_000L,
                additionalFee = 0L,
                totalAmount = 125_000L,
                paymentMethod = null // Let user select if not clearly printed on receipt
            ),
            metadata = ExtractionMetadata(
                source = ScannerMode.GEMINI_AI,
                overallStatus = FieldExtractionStatus.READ_SUCCESS,
                fieldStatuses = mapOf(
                    ReceiptField.STORE_NAME to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.TRANSACTION_TITLE to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.DATE to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.TIME to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.CATEGORY to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.TOTAL_AMOUNT to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.ITEMS to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.PAYMENT_METHOD to FieldExtractionStatus.UNREAD
                ),
                fieldOrigins = mapOf(
                    ReceiptField.STORE_NAME to FieldValueOrigin.DIRECT_OCR,
                    ReceiptField.TRANSACTION_TITLE to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.DATE to FieldValueOrigin.DIRECT_OCR,
                    ReceiptField.TIME to FieldValueOrigin.DIRECT_OCR,
                    ReceiptField.CATEGORY to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.TOTAL_AMOUNT to FieldValueOrigin.DIRECT_OCR
                ),
                receiptImageUri = imageUri,
                isMockData = true
            )
        ).recomputeValidation()
    }
}
