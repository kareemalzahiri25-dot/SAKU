package com.saku.app.data.scanner

import com.saku.app.data.CategoryType
import kotlin.math.abs

enum class ScannerMode {
    LOCAL_OCR,
    GEMINI_AI
}

enum class FieldExtractionStatus {
    READ_SUCCESS,
    NEEDS_REVIEW,
    UNREAD
}

enum class FieldValueOrigin {
    DIRECT_OCR,
    AI_INTERPRETED,
    USER_EDITED,
    NONE
}

enum class ValidationStatus {
    CONSISTENT,
    NEEDS_REVIEW,
    INCOMPLETE
}

enum class PaymentMethodOption(val label: String) {
    CASH("Cash"),
    TRANSFER("Transfer"),
    QRIS("QRIS"),
    DEBIT("Debit"),
    CREDIT("Kredit")
}

enum class ReceiptField {
    STORE_NAME,
    TRANSACTION_TITLE,
    CATEGORY,
    DATE,
    TIME,
    TOTAL_AMOUNT,
    PAYMENT_METHOD,
    ITEMS,
    SUBTOTAL,
    DISCOUNT,
    TAX,
    ADDITIONAL_FEE
}

data class StoreInfo(
    val storeName: String = "",
    val rawHeaderText: String = ""
)

data class TransactionInfo(
    val title: String = "",
    val isExpense: Boolean = true,
    val dateText: String = "",
    val timeText: String = "",
    val timestampMillis: Long = 0L,
    val categoryType: CategoryType? = null
)

data class ReceiptItem(
    val id: String,
    val name: String,
    val rawReceiptText: String = "",
    val quantity: Int = 1,
    val unitPrice: Long = 0L,
    val itemCategory: String = "",
    val origin: FieldValueOrigin = FieldValueOrigin.DIRECT_OCR,
    val status: FieldExtractionStatus = FieldExtractionStatus.READ_SUCCESS
) {
    val subtotal: Long
        get() = quantity.coerceAtLeast(1) * unitPrice.coerceAtLeast(0L)
}

data class PaymentBreakdown(
    val subtotal: Long? = null,
    val discount: Long? = null,
    val tax: Long? = null,
    val additionalFee: Long? = null,
    val totalAmount: Long = 0L,
    val paymentMethod: PaymentMethodOption? = null
)

data class ExtractionMetadata(
    val source: ScannerMode,
    val overallStatus: FieldExtractionStatus = FieldExtractionStatus.READ_SUCCESS,
    val fieldStatuses: Map<ReceiptField, FieldExtractionStatus> = emptyMap(),
    val fieldOrigins: Map<ReceiptField, FieldValueOrigin> = emptyMap(),
    val receiptImageUri: String? = null,
    val isMockData: Boolean = true,
    val suggestedPocket: String? = null
)

data class ValidationResult(
    val status: ValidationStatus = ValidationStatus.CONSISTENT,
    val itemsSum: Long = 0L,
    val calculatedTotal: Long = 0L,
    val discrepancyAmount: Long = 0L
)

data class ReceiptData(
    val storeInfo: StoreInfo = StoreInfo(),
    val transactionInfo: TransactionInfo = TransactionInfo(),
    val items: List<ReceiptItem> = emptyList(),
    val paymentBreakdown: PaymentBreakdown = PaymentBreakdown(),
    val metadata: ExtractionMetadata,
    val validation: ValidationResult = ValidationResult()
) {
    fun recomputeValidation(): ReceiptData {
        val itemsTotal = items.sumOf { it.subtotal }
        val baseSubtotal = paymentBreakdown.subtotal ?: itemsTotal
        val discount = paymentBreakdown.discount ?: 0L
        val tax = paymentBreakdown.tax ?: 0L
        val fee = paymentBreakdown.additionalFee ?: 0L
        val expectedTotal = if (items.isEmpty() && paymentBreakdown.subtotal == null) {
            paymentBreakdown.totalAmount
        } else {
            (baseSubtotal - discount + tax + fee).coerceAtLeast(0L)
        }
        val diff = abs(paymentBreakdown.totalAmount - expectedTotal)
        val status = when {
            paymentBreakdown.totalAmount <= 0L -> ValidationStatus.INCOMPLETE
            items.isNotEmpty() && diff > 0L -> ValidationStatus.NEEDS_REVIEW
            else -> ValidationStatus.CONSISTENT
        }
        return copy(
            validation = ValidationResult(
                status = status,
                itemsSum = itemsTotal,
                calculatedTotal = expectedTotal,
                discrepancyAmount = diff
            )
        )
    }
}

/**
 * Single unified submission contract used by both Scan Cepat and AI Smart Scan
 * so transaction saving uses one shared pipeline.
 */
data class ReceiptTransactionSubmission(
    val title: String,
    val amount: Long,
    val isExpense: Boolean,
    val categoryType: CategoryType,
    val pocketName: String,
    val dateText: String,
    val timestampMillis: Long,
    val paymentMethod: String,
    val notes: String,
    val assetId: String,
    val receiptImageUri: String?,
    val items: List<ReceiptItem>,
    val isMockPrototype: Boolean,
    val isDirectAssetExpense: Boolean = false
)

fun ReceiptData.toTransactionSubmission(
    pocketName: String,
    assetId: String,
    additionalNotes: String,
    isEn: Boolean,
    isDirectAssetExpense: Boolean = false
): ReceiptTransactionSubmission {
    val resolvedTitle = transactionInfo.title.trim()
        .ifBlank { storeInfo.storeName.trim() }
        .ifBlank {
            if (transactionInfo.isExpense) {
                if (isEn) "Scanned Receipt" else "Transaksi Struk"
            } else {
                if (isEn) "Scanned Income" else "Pemasukan Struk"
            }
        }
    val resolvedCategory = if (!transactionInfo.isExpense) {
        CategoryType.INCOME
    } else {
        transactionInfo.categoryType ?: CategoryType.GENERAL
    }
    val combinedDate = listOf(transactionInfo.dateText.trim(), transactionInfo.timeText.trim())
        .filter { it.isNotBlank() }
        .joinToString(", ")
    val resolvedMethod = paymentBreakdown.paymentMethod?.label ?: if (isEn) "Not specified" else "Belum dipilih"

    val formattedNotes = buildString {
        val store = storeInfo.storeName.trim()
        if (store.isNotBlank() && !store.equals(resolvedTitle, ignoreCase = true)) {
            append(if (isEn) "Store: $store" else "Toko: $store")
        }
        if (items.isNotEmpty()) {
            if (isNotEmpty()) append("\n")
            append(if (isEn) "Items:" else "Rincian Barang:")
            items.forEach { item ->
                append("\n- ${item.name} (${item.quantity}x @ ${item.unitPrice} = ${item.subtotal})")
            }
        }
        val extra = additionalNotes.trim()
        if (extra.isNotBlank()) {
            if (isNotEmpty()) append("\n")
            append(extra)
        }
    }

    val effectiveDirectAsset = transactionInfo.isExpense && isDirectAssetExpense
    val effectivePocket = if (!transactionInfo.isExpense || effectiveDirectAsset) "" else pocketName

    return ReceiptTransactionSubmission(
        title = resolvedTitle,
        amount = paymentBreakdown.totalAmount,
        isExpense = transactionInfo.isExpense,
        categoryType = resolvedCategory,
        pocketName = effectivePocket,
        dateText = combinedDate,
        timestampMillis = transactionInfo.timestampMillis,
        paymentMethod = resolvedMethod,
        notes = formattedNotes,
        assetId = assetId,
        receiptImageUri = metadata.receiptImageUri,
        items = items,
        isMockPrototype = metadata.isMockData,
        isDirectAssetExpense = effectiveDirectAsset
    )
}
