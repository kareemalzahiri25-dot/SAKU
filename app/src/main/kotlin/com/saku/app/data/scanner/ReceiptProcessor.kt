package com.saku.app.data.scanner

import android.net.Uri
import com.saku.app.data.scanner.mock.MockReceiptSamples
import kotlinx.coroutines.delay

/**
 * Abstraction for receipt processing strategies (Local OCR vs Gemini AI).
 * During the UI prototype phase, implementations return isolated mock fixtures
 * without invoking ML Kit OCR or Gemini REST endpoints.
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

class GeminiReceiptProcessor : ReceiptProcessor {
    override val mode: ScannerMode = ScannerMode.GEMINI_AI

    override fun processingSteps(isEn: Boolean): List<String> = if (isEn) {
        listOf(
            "Analyzing receipt image...",
            "Identifying item details...",
            "Categorizing transaction...",
            "Checking amount consistency..."
        )
    } else {
        listOf(
            "Menganalisis gambar struk...",
            "Mengidentifikasi rincian barang...",
            "Mengkategorikan transaksi...",
            "Memeriksa konsistensi nominal..."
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
            delay(360L)
        }
        return MockReceiptSamples.createGeminiSmartSample(
            imageUri = imageUri?.toString(),
            isEn = isEn
        )
    }
}
