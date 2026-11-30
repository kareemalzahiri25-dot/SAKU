package com.saku.app.data.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.saku.app.data.CategoryType
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class LocalReceiptResult(
    val merchant: String,
    val amount: Long,
    val date: String,
    val timestampMillis: Long,
    val notes: String,
    val suggestedPocket: String?,
    val categoryType: CategoryType,
    val rawText: String
)

sealed interface LocalOcrResult<out T> {
    data class Success<T>(val data: T) : LocalOcrResult<T>
    data class Error(val message: String) : LocalOcrResult<Nothing>
}

/**
 * Layanan OCR lokal (on-device / offline) menggunakan Google ML Kit Text Recognition
 * disertai parser heuristik untuk struk belanja berbahasa Indonesia & Inggris.
 */
object LocalReceiptOcrService {

    suspend fun scanReceipt(
        context: Context,
        imageUri: Uri,
        availablePockets: List<String>,
        isEn: Boolean
    ): LocalOcrResult<LocalReceiptResult> = withContext(Dispatchers.IO) {
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            val rawText = suspendCancellableCoroutine { continuation ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (continuation.isActive) {
                            continuation.resume(visionText.text.orEmpty())
                        }
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) {
                            continuation.resume("")
                        }
                        error.printStackTrace()
                    }
            }

            if (rawText.isBlank()) {
                return@withContext LocalOcrResult.Error(
                    if (isEn) "No readable text found on this receipt image."
                    else "Tidak ada teks yang terbaca pada foto struk ini."
                )
            }

            val parsed = parseReceiptText(
                rawText = rawText,
                availablePockets = availablePockets,
                isEn = isEn
            )
            LocalOcrResult.Success(parsed)
        } catch (e: Exception) {
            e.printStackTrace()
            LocalOcrResult.Error(
                if (isEn) "Local OCR failed: ${e.localizedMessage ?: "Unable to process image"}"
                else "OCR Lokal gagal memproses gambar: ${e.localizedMessage ?: "Terjadi kesalahan"}"
            )
        }
    }

    internal fun parseReceiptText(
        rawText: String,
        availablePockets: List<String>,
        isEn: Boolean,
        fallbackMillis: Long = System.currentTimeMillis()
    ): LocalReceiptResult {
        val lines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()

        val merchant = extractMerchant(lines, isEn)
        val amount = extractTotalAmount(lines)
        val timestampMillis = extractDateMillis(lines, fallbackMillis)
        val formattedDate = SakuDateUtils.formatTimestamp(timestampMillis, isEn)
        val categoryType = inferCategoryType(rawText)
        val suggestedPocket = suggestPocket(rawText, categoryType, availablePockets)
        val notes = buildNotesSummary(lines, merchant, isEn)

        return LocalReceiptResult(
            merchant = merchant,
            amount = amount,
            date = formattedDate,
            timestampMillis = timestampMillis,
            notes = notes,
            suggestedPocket = suggestedPocket,
            categoryType = categoryType,
            rawText = rawText
        )
    }

    private fun extractMerchant(lines: List<String>, isEn: Boolean): String {
        val ignoredKeywords = listOf(
            "struk", "receipt", "nota", "invoice", "bill", "kasir", "cashier",
            "tanggal", "date", "waktu", "time", "jl.", "jl ", "jalan", "telp",
            "npwp", "pt.", "cv.", "terima kasih", "thank you", "selamat datang"
        )
        val candidate = lines.take(6).firstOrNull { line ->
            val lower = line.lowercase(Locale.ROOT)
            val hasLetters = line.any { it.isLetter() }
            val digitRatio = line.count { it.isDigit() }.toFloat() / line.length.coerceAtLeast(1)
            hasLetters &&
                line.length >= 3 &&
                digitRatio < 0.5f &&
                ignoredKeywords.none { lower.contains(it) }
        }
        return candidate?.take(42)?.trim()?.ifBlank { null }
            ?: if (isEn) "Scanned Receipt" else "Struk Belanja"
    }

    private fun extractTotalAmount(lines: List<String>): Long {
        val highPriorityKeywords = listOf(
            "grand total", "total bayar", "total belanja", "total tagihan",
            "jumlah bayar", "amount due", "net total", "total pembayaran"
        )
        val mediumPriorityKeywords = listOf("total")
        val paymentKeywords = listOf(
            "bayar", "tunai", "qris", "debit", "kredit", "cash", "paid", "subtotal", "sub total"
        )

        fun scanForKeywords(keywords: List<String>, excluded: List<String> = emptyList()): Long? {
            for (i in lines.indices.reversed()) {
                val line = lines[i]
                val lower = line.lowercase(Locale.ROOT)
                if (keywords.any { lower.contains(it) } && excluded.none { lower.contains(it) }) {
                    val onSameLine = extractCurrencyValues(line).maxOrNull()
                    if (onSameLine != null && onSameLine >= 500L) return onSameLine
                    // Sometimes the amount is printed on the very next line after the label
                    if (i + 1 < lines.size) {
                        val onNextLine = extractCurrencyValues(lines[i + 1]).maxOrNull()
                        if (onNextLine != null && onNextLine >= 500L) return onNextLine
                    }
                }
            }
            return null
        }

        scanForKeywords(highPriorityKeywords)?.let { return it }
        scanForKeywords(
            keywords = mediumPriorityKeywords,
            excluded = listOf("subtotal", "sub total", "total item", "total qty", "total barang", "total hemat", "total diskon")
        )?.let { return it }
        scanForKeywords(paymentKeywords)?.let { return it }

        // Fallback: largest plausible Rupiah amount across all lines
        return lines.flatMap { extractCurrencyValues(it) }
            .filter { it >= 500L && it <= 999_999_999_999L }
            .maxOrNull()
            ?: 0L
    }

    internal fun extractCurrencyValues(line: String): List<Long> {
        // Ignore date/time fragments before scanning numbers
        val cleaned = line
            .replace(Regex("""\b\d{1,2}[-/]\d{1,2}[-/]\d{2,4}\b"""), " ")
            .replace(Regex("""\b\d{4}[-/]\d{1,2}[-/]\d{1,2}\b"""), " ")
            .replace(Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b"""), " ")

        val results = mutableListOf<Long>()
        // Match Rp/IDR prefixed or grouped thousand numbers (e.g. 450.000, 1,250,000, 450.000,00)
        val currencyRegex = Regex("""(?i)(?:rp\.?\s*|idr\s*)?(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d{4,9})""")
        currencyRegex.findAll(cleaned).forEach { match ->
            val fullToken = match.value
            var numToken = match.groupValues[1]
            // Strip decimal cents like ,00 or .00 if preceded by grouped digits
            numToken = numToken.replace(Regex("""([.,]\d{2})$"""), "")
            val digits = numToken.filter { it.isDigit() }
            val value = digits.toLongOrNull() ?: return@forEach
            val hasCurrencyMarker = fullToken.contains("rp", ignoreCase = true) ||
                fullToken.contains("idr", ignoreCase = true) ||
                numToken.contains('.') ||
                numToken.contains(',')
            // Avoid mistaking plain 4-digit years (1990..2099) without currency markers as money
            if (!hasCurrencyMarker && value in 1900L..2099L) return@forEach
            if (value > 0L) results.add(value)
        }
        return results
    }

    private fun extractDateMillis(lines: List<String>, fallbackMillis: Long): Long {
        val datePatterns = listOf(
            Regex("""\b\d{4}[-/]\d{1,2}[-/]\d{1,2}(?:[T,\s]+\d{1,2}:\d{2})?"""),
            Regex("""\b\d{1,2}[-/]\d{1,2}[-/]\d{2,4}(?:[,\s]+\d{1,2}[:.]\d{2})?"""),
            Regex("""(?i)\b\d{1,2}\s+[A-Za-z]{3,9}\s+\d{2,4}(?:[,\s]+\d{1,2}[:.]\d{2})?""")
        )
        for (line in lines) {
            for (pattern in datePatterns) {
                val match = pattern.find(line) ?: continue
                val parsed = SakuDateUtils.parseDateTextToMillis(match.value, -1L)
                if (parsed > 0L) return parsed
            }
        }
        return fallbackMillis
    }

    private fun inferCategoryType(rawText: String): CategoryType {
        val lower = rawText.lowercase(Locale.ROOT)
        val foodKeywords = listOf(
            "superindo", "alfamart", "indomaret", "alfamidi", "hypermart", "lotte", "carrefour",
            "transmart", "kopi", "coffee", "starbucks", "kenangan", "janji jiwa", "resto", "warung",
            "makan", "minum", "bakery", "roti", "nasi", "ayam", "bakso", "mie", "cafe", "mart",
            "grocery", "supermarket", "food", "beverage"
        )
        val transportKeywords = listOf(
            "pertamina", "spbu", "pertamax", "pertalite", "solar", "bensin", "bbm", "shell", "bp ",
            "tol ", "jasa marga", "parkir", "secure parking", "gojek", "grab", "blue bird", "taxi",
            "kereta", "kai ", "mrt", "lrt", "transjakarta", "bengkel", "ahass", "servis", "oli"
        )
        val entertainmentKeywords = listOf(
            "cinema", "xxi", "cgv", "cinepolis", "bioskop", "popcorn", "netflix", "spotify",
            "playstation", "steam", "game", "karaoke", "wisata", "tiket masuk", "hiburan"
        )
        return when {
            transportKeywords.any { lower.contains(it) } -> CategoryType.TRANSPORT
            entertainmentKeywords.any { lower.contains(it) } -> CategoryType.ENTERTAINMENT
            foodKeywords.any { lower.contains(it) } -> CategoryType.FOOD
            else -> CategoryType.GENERAL
        }
    }

    private fun suggestPocket(
        rawText: String,
        categoryType: CategoryType,
        availablePockets: List<String>
    ): String? {
        if (availablePockets.isEmpty()) return null
        val lower = rawText.lowercase(Locale.ROOT)
        if (listOf("apotek", "kimia farma", "klinik", "rumah sakit", "dokter", "rs ").any { lower.contains(it) }) {
            availablePockets.firstOrNull { it.contains("darurat", ignoreCase = true) || it.contains("emergency", ignoreCase = true) }
                ?.let { return it }
        }
        return when (categoryType) {
            CategoryType.FOOD -> availablePockets.firstOrNull {
                it.contains("pokok", ignoreCase = true) ||
                    it.contains("makan", ignoreCase = true) ||
                    it.contains("essential", ignoreCase = true) ||
                    it.contains("food", ignoreCase = true)
            }
            CategoryType.TRANSPORT -> availablePockets.firstOrNull {
                it.contains("transport", ignoreCase = true)
            }
            CategoryType.ENTERTAINMENT -> availablePockets.firstOrNull {
                it.contains("hiburan", ignoreCase = true) ||
                    it.contains("keinginan", ignoreCase = true) ||
                    it.contains("wants", ignoreCase = true) ||
                    it.contains("entertainment", ignoreCase = true)
            }
            else -> availablePockets.firstOrNull {
                it.contains("pokok", ignoreCase = true) || it.contains("essential", ignoreCase = true)
            }
        } ?: availablePockets.firstOrNull()
    }

    private fun buildNotesSummary(lines: List<String>, merchant: String, isEn: Boolean): String {
        val prefix = if (isEn) "Local OCR: $merchant" else "OCR Lokal: $merchant"
        val itemHint = lines
            .drop(1)
            .firstOrNull { line ->
                line != merchant &&
                    line.any { it.isLetter() } &&
                    line.length in 4..40 &&
                    !line.lowercase(Locale.ROOT).contains("terima kasih") &&
                    !line.lowercase(Locale.ROOT).contains("thank you")
            }
        return if (itemHint != null) {
            "$prefix • $itemHint".take(80)
        } else {
            prefix.take(80)
        }
    }
}
