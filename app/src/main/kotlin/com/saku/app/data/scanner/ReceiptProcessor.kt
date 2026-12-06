package com.saku.app.data.scanner

import android.content.Context
import android.net.Uri
import com.saku.app.data.remote.GeminiReceiptResult
import com.saku.app.data.remote.GeminiReceiptService
import com.saku.app.data.remote.GeminiResult
import com.saku.app.data.scanner.mock.MockReceiptSamples
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.delay

/**
 * Abstraction for receipt processing strategies (Local OCR vs Gemini AI).
 */
interface ReceiptProcessor {
    val mode: ScannerMode
    fun processingSteps(isEn: Boolean): List<String>
    suspend fun processReceipt(
        imageUri: Uri?,
        availablePockets: List<String>,
        isEn: Boolean,
        onStepChanged: (Int) -> Unit
    ): ReceiptData
}

class LocalOCRProcessor : ReceiptProcessor {
    override val mode: ScannerMode = ScannerMode.LOCAL_OCR

    override fun processingSteps(isEn: Boolean): List<String> = if (isEn) {
        listOf(
            "Reading receipt text...",
            "Extracting transaction details..."
        )
    } else {
        listOf(
            "Membaca teks struk...",
            "Mengekstrak informasi transaksi..."
        )
    }

    override suspend fun processReceipt(
        imageUri: Uri?,
        availablePockets: List<String>,
        isEn: Boolean,
        onStepChanged: (Int) -> Unit
    ): ReceiptData {
        val steps = processingSteps(isEn)
        steps.indices.forEach { index ->
            onStepChanged(index)
            delay(380L)
        }
        return MockReceiptSamples.createLocalOcrSample(
            imageUri = imageUri?.toString(),
            isEn = isEn
        )
    }
}

class GeminiReceiptProcessor(
    private val context: Context? = null,
    private val apiKeyProvider: () -> String = { "" }
) : ReceiptProcessor {
    override val mode: ScannerMode = ScannerMode.GEMINI_AI

    override fun processingSteps(isEn: Boolean): List<String> = if (isEn) {
        listOf(
            "Preparing receipt image...",
            "Sending to Gemini Vision AI...",
            "Extracting items & category...",
            "Checking amount consistency..."
        )
    } else {
        listOf(
            "Menyiapkan gambar struk...",
            "Mengirim ke Gemini Vision AI...",
            "Mengekstrak rincian & kategori...",
            "Memeriksa konsistensi nominal..."
        )
    }

    override suspend fun processReceipt(
        imageUri: Uri?,
        availablePockets: List<String>,
        isEn: Boolean,
        onStepChanged: (Int) -> Unit
    ): ReceiptData {
        if (context == null || imageUri == null) {
            throw IllegalStateException(
                if (isEn) "No receipt image selected." else "Tidak ada foto struk yang dipilih."
            )
        }
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                if (isEn) "Gemini API Key is not set in Profile."
                else "Gemini API Key belum diatur di halaman Profil."
            )
        }

        onStepChanged(0)
        delay(150L)
        onStepChanged(1)

        val result = GeminiReceiptService.scanReceipt(
            context = context,
            imageUri = imageUri,
            apiKey = apiKey,
            availablePockets = availablePockets,
            isEn = isEn
        )

        val parsed = when (result) {
            is GeminiResult.Success -> result.data
            is GeminiResult.Error -> throw IllegalStateException(result.message)
        }

        onStepChanged(2)
        delay(120L)
        onStepChanged(3)

        return mapGeminiResultToReceiptData(
            result = parsed,
            imageUri = imageUri.toString(),
            isEn = isEn
        )
    }

    private fun mapGeminiResultToReceiptData(
        result: GeminiReceiptResult,
        imageUri: String,
        isEn: Boolean
    ): ReceiptData {
        val dateText = SakuDateUtils.formatShortDateWithYear(result.timestampMillis, isEn)
        val mappedItems = result.items.mapIndexed { index, item ->
            ReceiptItem(
                id = "gemini_item_${index + 1}",
                name = item.name,
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                itemCategory = item.itemCategory,
                origin = FieldValueOrigin.AI_INTERPRETED,
                status = if (item.unitPrice > 0L) FieldExtractionStatus.READ_SUCCESS else FieldExtractionStatus.NEEDS_REVIEW
            )
        }

        val amountStatus = if (result.amount > 0L) FieldExtractionStatus.READ_SUCCESS else FieldExtractionStatus.UNREAD
        val storeStatus = if (result.merchant.isNotBlank()) FieldExtractionStatus.READ_SUCCESS else FieldExtractionStatus.NEEDS_REVIEW
        val overallStatus = if (amountStatus == FieldExtractionStatus.READ_SUCCESS) {
            FieldExtractionStatus.READ_SUCCESS
        } else {
            FieldExtractionStatus.NEEDS_REVIEW
        }

        return ReceiptData(
            storeInfo = StoreInfo(
                storeName = result.merchant
            ),
            transactionInfo = TransactionInfo(
                title = result.merchant,
                isExpense = result.isExpense,
                dateText = dateText,
                timeText = result.timeText,
                timestampMillis = result.timestampMillis,
                categoryType = result.categoryType
            ),
            items = mappedItems,
            paymentBreakdown = PaymentBreakdown(
                subtotal = result.subtotal,
                discount = result.discount,
                tax = result.tax,
                additionalFee = result.additionalFee,
                totalAmount = result.amount,
                paymentMethod = result.paymentMethod
            ),
            metadata = ExtractionMetadata(
                source = ScannerMode.GEMINI_AI,
                overallStatus = overallStatus,
                fieldStatuses = mapOf(
                    ReceiptField.STORE_NAME to storeStatus,
                    ReceiptField.TRANSACTION_TITLE to storeStatus,
                    ReceiptField.TOTAL_AMOUNT to amountStatus,
                    ReceiptField.CATEGORY to FieldExtractionStatus.READ_SUCCESS,
                    ReceiptField.DATE to FieldExtractionStatus.READ_SUCCESS
                ),
                fieldOrigins = mapOf(
                    ReceiptField.STORE_NAME to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.TRANSACTION_TITLE to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.TOTAL_AMOUNT to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.CATEGORY to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.DATE to FieldValueOrigin.AI_INTERPRETED,
                    ReceiptField.PAYMENT_METHOD to if (result.paymentMethod != null) {
                        FieldValueOrigin.AI_INTERPRETED
                    } else {
                        FieldValueOrigin.NONE
                    }
                ),
                receiptImageUri = imageUri,
                isMockData = false,
                suggestedPocket = result.suggestedPocket
            )
        ).recomputeValidation()
    }
}
