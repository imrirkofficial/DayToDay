package com.robin.daytoday.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Local receipt photo storage. Picked images are EXIF-rotated, scaled down to a
 * sensible maximum edge and compressed to JPEG inside `filesDir/receipts/`.
 * Only the file name is stored in the database so backups stay portable.
 */
object ReceiptStore {

    private const val DIR_NAME = "receipts"
    private const val MAX_DIM = 1600

    fun directory(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun file(context: Context, name: String): File =
        File(directory(context), File(name).name)

    fun exists(context: Context, name: String): Boolean =
        name.isNotBlank() && file(context, name).isFile

    fun decode(context: Context, name: String): Bitmap? {
        if (name.isBlank()) return null
        val f = file(context, name)
        if (!f.isFile) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    suspend fun import(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            var temp: File? = null
            try {
                val appContext = context.applicationContext
                val resolver = appContext.contentResolver
                // Picker URIs may only be opened reliably once, so copy to a
                // private temp file and decode from there.
                val tempFile = File.createTempFile("receipt-import", ".img", appContext.cacheDir)
                temp = tempFile
                val opened = resolver.openInputStream(uri)
                if (opened == null) {
                    error("Could not open the selected photo")
                }
                opened.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                }
                val orientation = runCatching {
                    ExifInterface(tempFile.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    error("The selected file is not a valid image")
                }

                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DIM) {
                    sample *= 2
                }
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, options)
                    ?: error("Could not read the selected photo")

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
                }
                val rotated = if (!matrix.isIdentity) {
                    Bitmap.createBitmap(
                        decoded, 0, 0, decoded.width, decoded.height, matrix, true
                    )
                } else {
                    decoded
                }
                val longest = maxOf(rotated.width, rotated.height)
                val scaled = if (longest > MAX_DIM) {
                    val ratio = MAX_DIM.toFloat() / longest
                    Bitmap.createScaledBitmap(
                        rotated,
                        (rotated.width * ratio).roundToInt().coerceAtLeast(1),
                        (rotated.height * ratio).roundToInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    rotated
                }

                val name = "receipt-${System.currentTimeMillis()}-" +
                    "${UUID.randomUUID().toString().take(8)}.jpg"
                val out = File(directory(appContext), name)
                out.outputStream().use { stream ->
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 82, stream)) {
                        error("Could not save the photo")
                    }
                }
                Result.success(name)
            } catch (t: Throwable) {
                Log.e("ReceiptStore", "import failed", t)
                Result.failure(t)
            } finally {
                temp?.delete()
            }
        }

    fun delete(context: Context, name: String) {
        if (name.isBlank()) return
        runCatching { file(context, name).delete() }
    }

    /** Deletes receipt files no longer referenced by any expense row. */
    suspend fun cleanupOrphans(context: Context, referenced: Set<String>): Int =
        withContext(Dispatchers.IO) {
            var removed = 0
            val dir = directory(context)
            dir.listFiles()?.forEach { item ->
                if (item.isFile && !item.name.startsWith(".") && item.name !in referenced) {
                    if (item.delete()) removed++
                }
            }
            removed
        }
}
