package com.saku.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong

object ImageUtils {
    private val assetIconSequence = AtomicLong(0L)

    /**
     * Menyalin foto dari URI yang dipilih dari Photo Picker / Galeri
     * ke direktori berkas internal aplikasi agar permanen dan tidak kedaluwarsa.
     */
    fun saveProfileAvatarFromUri(context: Context, uri: Uri): String? {
        return try {
            val avatarDir = File(context.filesDir, "avatars").apply {
                if (!exists()) mkdirs()
            }

            // Bersihkan avatar lama agar hemat ruang penyimpanan
            avatarDir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.startsWith("avatar_")) {
                    file.delete()
                }
            }

            val destinationFile = File(avatarDir, "avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(destinationFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            destinationFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menyalin foto dari URI Galeri ke folder draft internal sementara tanpa menghapus
     * foto profil yang sedang tersimpan, sehingga perubahan dapat dibatalkan sebelum disimpan
     * sekaligus aman dari pembersihan cache oleh sistem operasi.
     */
    fun saveDraftProfileAvatarFromUri(context: Context, uri: Uri): String? {
        return try {
            val draftDir = File(context.filesDir, "avatar_drafts").apply {
                if (!exists()) mkdirs()
            }
            clearAllDraftAvatars(context)

            val destinationFile = File(draftDir, "draft_avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(destinationFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            if (destinationFile.exists() && destinationFile.length() > 0L) {
                destinationFile.absolutePath
            } else {
                destinationFile.delete()
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Memfinalisasi perubahan foto profil saat pengguna menekan Simpan Perubahan.
     */
    fun commitProfileAvatar(
        context: Context,
        draftPath: String?,
        previousSavedPath: String?
    ): String? {
        if (draftPath == previousSavedPath) return previousSavedPath

        val avatarDir = File(context.filesDir, "avatars").apply {
            if (!exists()) mkdirs()
        }

        if (draftPath.isNullOrBlank()) {
            deleteProfileAvatar(previousSavedPath)
            clearFilesWithPrefix(avatarDir, "avatar_")
            clearAllDraftAvatars(context)
            return null
        }

        return try {
            val sourceFile = File(draftPath)
            if (!sourceFile.exists() || sourceFile.length() <= 0L) {
                return previousSavedPath
            }
            val destinationFile = File(avatarDir, "avatar_${System.currentTimeMillis()}.jpg")
            sourceFile.inputStream().use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destinationFile.exists() && destinationFile.length() > 0L) {
                avatarDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.startsWith("avatar_") && file.absolutePath != destinationFile.absolutePath) {
                        file.delete()
                    }
                }
                if (previousSavedPath != null && previousSavedPath != destinationFile.absolutePath) {
                    deleteProfileAvatar(previousSavedPath)
                }
                clearAllDraftAvatars(context)
                destinationFile.absolutePath
            } else {
                destinationFile.delete()
                previousSavedPath
            }
        } catch (e: Exception) {
            e.printStackTrace()
            previousSavedPath
        }
    }

    /**
     * Membersihkan berkas foto draft sementara jika pengguna membatalkan edit profil.
     */
    fun discardDraftProfileAvatar(context: Context, draftPath: String?, savedPath: String?) {
        if (!draftPath.isNullOrBlank() &&
            draftPath != savedPath &&
            File(draftPath).name.startsWith("draft_avatar_")
        ) {
            deleteProfileAvatar(draftPath)
        }
        clearAllDraftAvatars(context)
    }

    private fun clearAllDraftAvatars(context: Context) {
        val filesDraftDir = File(context.filesDir, "avatar_drafts")
        if (filesDraftDir.exists()) {
            clearFilesWithPrefix(filesDraftDir, "draft_avatar_")
        }
        val cacheDraftDir = File(context.cacheDir, "avatar_drafts")
        if (cacheDraftDir.exists()) {
            clearFilesWithPrefix(cacheDraftDir, "draft_avatar_")
        }
    }

    private fun clearFilesWithPrefix(directory: File, prefix: String) {
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(prefix)) {
                file.delete()
            }
        }
    }

    /**
     * Menghapus berkas foto profil jika pengguna ingin kembali ke monogram inisial.
     */
    fun deleteProfileAvatar(path: String?) {
        if (!path.isNullOrBlank()) {
            try {
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Membuat file sementara di cacheDir dan mengembalikan content:// URI melalui FileProvider
     * untuk digunakan oleh aplikasi kamera bawaan (ActivityResultContracts.TakePicture).
     */
    fun createTempReceiptUri(context: Context): Uri {
        val receiptDir = File(context.cacheDir, "receipts").apply {
            if (!exists()) mkdirs()
        }
        val photoFile = File(receiptDir, "receipt_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    /**
     * Memuat ImageBitmap dari content:// URI dengan downsampling agar aman dari OutOfMemoryError
     * saat menampilkan foto beresolusi tinggi dari kamera bawaan atau galeri.
     */
    @Composable
    fun rememberUriBitmap(uri: Uri?, maxDimension: Int = 1024): ImageBitmap? {
        val context = LocalContext.current
        return remember(uri) {
            if (uri == null) return@remember null
            try {
                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                var sampleSize = 1
                val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
                if (maxSide > maxDimension) {
                    while (maxSide / sampleSize > maxDimension) {
                        sampleSize *= 2
                    }
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)?.asImageBitmap()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    /**
     * Menyalin foto struk dari URI kamera/galeri ke direktori internal aplikasi (`filesDir/receipts`)
     * agar permanen dan tetap dapat dibuka dari riwayat & rincian transaksi.
     */
    fun saveReceiptImageFromUri(context: Context, uri: Uri): String? {
        return try {
            val receiptDir = File(context.filesDir, "receipts").apply {
                if (!exists()) mkdirs()
            }
            val destinationFile = File(receiptDir, "receipt_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(destinationFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            if (destinationFile.exists() && destinationFile.length() > 0L) {
                destinationFile.absolutePath
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Helper Composable untuk memuat ImageBitmap dari path lokal secara reaktif & efisien
     * dengan downsampling agar aman dari OutOfMemoryError.
     */
    @Composable
    fun rememberFileBitmap(path: String?, maxDimension: Int = 1280): ImageBitmap? {
        return remember(path, maxDimension) {
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists() && file.length() > 0) {
                    try {
                        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
                        var sampleSize = 1
                        val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
                        if (maxSide > maxDimension) {
                            while (maxSide / sampleSize > maxDimension) {
                                sampleSize *= 2
                            }
                        }
                        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
                        decoded?.let { applyExifOrientation(file.absolutePath, it).asImageBitmap() }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        null
                    }
                } else null
            } else null
        }
    }

    private fun applyExifOrientation(filePath: String, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(filePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) {
                bitmap.recycle()
            }
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }

    /**
     * Helper Composable untuk memuat ImageBitmap dari path lokal secara reaktif & efisien.
     */
    @Composable
    fun rememberProfileBitmap(path: String?): ImageBitmap? = rememberFileBitmap(path, maxDimension = 512)

    /**
     * Helper Composable resolusi tinggi untuk pratinjau penuh foto profil.
     */
    @Composable
    fun rememberProfilePreviewBitmap(path: String?): ImageBitmap? = rememberFileBitmap(path, maxDimension = 1440)

    /**
     * Menyalin dan mengoptimalkan logo/ikon aset (PNG/JPG) ke penyimpanan internal aplikasi
     * (`filesDir/asset_icons`) dengan transparansi terjaga untuk digunakan berulang kali.
     */
    fun saveAssetIconFromUri(context: Context, uri: Uri, maxDimension: Int = 512): String? {
        return try {
            val iconDir = File(context.filesDir, "asset_icons").apply {
                if (!exists()) mkdirs()
            }
            val tempFile = File(context.cacheDir, "tmp_asset_icon_${System.currentTimeMillis()}.img")
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    FileOutputStream(tempFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: return null

                if (!tempFile.exists() || tempFile.length() <= 0L) return null

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tempFile.absolutePath, boundsOptions)
                if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

                var sampleSize = 1
                val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
                if (maxSide > maxDimension) {
                    while (maxSide / sampleSize > maxDimension) {
                        sampleSize *= 2
                    }
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOptions) ?: return null
                val oriented = applyExifOrientation(tempFile.absolutePath, decoded)

                val destinationFile = File(
                    iconDir,
                    "asset_icon_${System.currentTimeMillis()}_${assetIconSequence.incrementAndGet()}.png"
                )
                FileOutputStream(destinationFile).use { output ->
                    oriented.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                if (!oriented.isRecycled) {
                    oriented.recycle()
                }
                if (destinationFile.exists() && destinationFile.length() > 0L) {
                    destinationFile.absolutePath
                } else {
                    destinationFile.delete()
                    null
                }
            } finally {
                if (tempFile.exists()) {
                    tempFile.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menghapus berkas logo aset internal saat pengguna menghapus ikon dari koleksi.
     */
    fun deleteAssetIcon(path: String?) {
        if (!path.isNullOrBlank()) {
            try {
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Helper Composable untuk memuat bitmap ikon/logo aset berukuran ringan.
     */
    @Composable
    fun rememberAssetIconBitmap(path: String?): ImageBitmap? = rememberFileBitmap(path, maxDimension = 512)
}
