package com.saku.app.data.seed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/**
 * Menghasilkan gambar struk belanja sintetis untuk lampiran transaksi demo OCR
 * agar pratinjau struk di halaman Detail Transaksi dapat langsung diuji.
 */
object DummyReceiptImageGenerator {

    private const val RECEIPTS_DIR = "receipts"
    private const val FILE_SUPERMARKET = "dummy_receipt_supermarket.jpg"
    private const val FILE_CAFE = "dummy_receipt_cafe.jpg"

    data class DemoReceiptPaths(
        val supermarketReceiptPath: String?,
        val cafeReceiptPath: String?
    )

    data class ReceiptLineItem(
        val name: String,
        val qtyAndPrice: String,
        val total: String
    )

    /**
     * Membuat atau memperbarui 2 berkas struk demo pada penyimpanan internal aplikasi.
     */
    fun generateDemoReceipts(
        context: Context,
        supermarketDateText: String,
        cafeDateText: String
    ): DemoReceiptPaths {
        val dir = File(context.filesDir, RECEIPTS_DIR).apply {
            if (!exists()) mkdirs()
        }

        val supermarketFile = File(dir, FILE_SUPERMARKET)
        val cafeFile = File(dir, FILE_CAFE)

        val supermarketSaved = renderReceiptJpg(
            targetFile = supermarketFile,
            storeName = "GRAND FRESH MARKET",
            storeAddress = "Jl. Kemang Raya No. 48, Jakarta",
            dateText = supermarketDateText,
            items = listOf(
                ReceiptLineItem("BERAS PANDAN WANGI 5KG", "1 x 89.000", "89.000"),
                ReceiptLineItem("MINYAK GORENG 2L", "2 x 38.500", "77.000"),
                ReceiptLineItem("DADA AYAM FILLET 1KG", "2 x 58.000", "116.000"),
                ReceiptLineItem("SUSU UHT FULL CREAM", "6 x 19.500", "117.000"),
                ReceiptLineItem("BUAH & SAYUR SEGAR", "1 x 168.000", "168.000"),
                ReceiptLineItem("DETERJEN & SABUN MANDI", "1 x 118.000", "118.000")
            ),
            subtotal = "Rp 617.117",
            taxLabel = "PPN (11%)",
            taxAmount = "Rp 67.883",
            totalAmount = "Rp 685.000",
            paymentMethod = "QRIS / BCA DEBIT"
        )

        val cafeSaved = renderReceiptJpg(
            targetFile = cafeFile,
            storeName = "KEDAI KOPI NUSANTARA",
            storeAddress = "Jl. Senopati No. 19, Jakarta",
            dateText = cafeDateText,
            items = listOf(
                ReceiptLineItem("NASI AYAM BAKAR MADU", "1 x 48.000", "48.000"),
                ReceiptLineItem("SOTO BETAWI KOMPLIT", "1 x 42.000", "42.000"),
                ReceiptLineItem("ES KOPI SUSU GULA AREN", "2 x 27.500", "55.000")
            ),
            subtotal = "Rp 131.818",
            taxLabel = "PB1 (10%)",
            taxAmount = "Rp 13.182",
            totalAmount = "Rp 145.000",
            paymentMethod = "GOPAY QRIS"
        )

        return DemoReceiptPaths(
            supermarketReceiptPath = if (supermarketSaved) supermarketFile.absolutePath else null,
            cafeReceiptPath = if (cafeSaved) cafeFile.absolutePath else null
        )
    }

    /**
     * Menghapus berkas struk demo sintetis dari penyimpanan internal aplikasi.
     */
    fun cleanupDemoReceipts(context: Context) {
        val dir = File(context.filesDir, RECEIPTS_DIR)
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("dummy_receipt_")) {
                runCatching { file.delete() }
            }
        }
    }

    private fun renderReceiptJpg(
        targetFile: File,
        storeName: String,
        storeAddress: String,
        dateText: String,
        items: List<ReceiptLineItem>,
        subtotal: String,
        taxLabel: String,
        taxAmount: String,
        totalAmount: String,
        paymentMethod: String
    ): Boolean {
        val width = 720
        val height = 780 + (items.size * 84)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            // Warm thermal paper backdrop
            canvas.drawColor(Color.parseColor("#FAF9F5"))

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#142921")
                textSize = 32f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#52605B")
                textSize = 20f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937")
                textSize = 22f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.LEFT
            }
            val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937")
                textSize = 22f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.RIGHT
            }
            val boldLeftPaint = Paint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 28f
                color = Color.parseColor("#114232")
            }
            val boldRightPaint = Paint(rightPaint).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 28f
                color = Color.parseColor("#114232")
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 2f
            }

            var y = 84f
            canvas.drawText(storeName, width / 2f, y, headerPaint)
            y += 34f
            canvas.drawText(storeAddress, width / 2f, y, subPaint)
            y += 32f
            canvas.drawText("TGL: $dateText", width / 2f, y, subPaint)
            y += 38f
            canvas.drawLine(48f, y, width - 48f, y, linePaint)
            y += 46f

            items.forEach { item ->
                canvas.drawText(item.name, 48f, y, bodyPaint)
                y += 30f
                canvas.drawText("  ${item.qtyAndPrice}", 48f, y, subPaint.apply { textAlign = Paint.Align.LEFT })
                canvas.drawText(item.total, width - 48f, y, rightPaint)
                y += 48f
            }

            subPaint.textAlign = Paint.Align.CENTER
            canvas.drawLine(48f, y, width - 48f, y, linePaint)
            y += 42f

            canvas.drawText("Subtotal", 48f, y, bodyPaint)
            canvas.drawText(subtotal, width - 48f, y, rightPaint)
            y += 36f

            canvas.drawText(taxLabel, 48f, y, bodyPaint)
            canvas.drawText(taxAmount, width - 48f, y, rightPaint)
            y += 28f
            canvas.drawLine(48f, y, width - 48f, y, linePaint)
            y += 48f

            canvas.drawText("TOTAL BAYAR", 48f, y, boldLeftPaint)
            canvas.drawText(totalAmount, width - 48f, y, boldRightPaint)
            y += 42f

            canvas.drawText("Metode Bayar", 48f, y, bodyPaint)
            canvas.drawText(paymentMethod, width - 48f, y, rightPaint)
            y += 56f

            canvas.drawLine(48f, y, width - 48f, y, linePaint)
            y += 48f
            canvas.drawText("TERIMA KASIH TELAH BERBELANJA", width / 2f, y, subPaint)
            y += 30f
            canvas.drawText("SIMPAN STRUK INI SEBAGAI BUKTI SAH", width / 2f, y, subPaint)

            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }
            targetFile.exists() && targetFile.length() > 0L
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }
}
