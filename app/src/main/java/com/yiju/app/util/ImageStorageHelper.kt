package com.yiju.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 实拍图片存储、高清压缩与后期编辑（顺时针旋转 90°、红笔涂鸦圈重点合成）工具
 */
object ImageStorageHelper {

    data class PendingCapture(
        val file: File,
        val uri: Uri
    )

    fun createTempCameraCapture(context: Context): PendingCapture {
        val dir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
        val tempFile = File(dir, "capture_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return PendingCapture(file = tempFile, uri = uri)
    }

    suspend fun persistCapturedFile(context: Context, tempFile: File): String? =
        withContext(Dispatchers.IO) {
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            try {
                val rotation = readExifRotation(tempFile.absolutePath)
                val decoded = decodeSampledBitmapFromFile(tempFile.absolutePath, maxDimension = 1920)
                    ?: return@withContext null
                val finalBitmap = rotateAndScaleBitmap(decoded, rotation, maxDimension = 1920)
                val outPath = writeToPhotosDir(context, finalBitmap)
                if (finalBitmap !== decoded) decoded.recycle()
                finalBitmap.recycle()
                runCatching { tempFile.delete() }
                outPath
            } catch (_: Throwable) {
                null
            }
        }

    suspend fun persistGalleryUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val rotation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    exifOrientationToDegrees(
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    )
                } ?: 0

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

                val sampleOpts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, 1920)
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, sampleOpts)
                } ?: return@withContext null

                val finalBitmap = rotateAndScaleBitmap(decoded, rotation, maxDimension = 1920)
                val outPath = writeToPhotosDir(context, finalBitmap)
                if (finalBitmap !== decoded) decoded.recycle()
                finalBitmap.recycle()
                outPath
            } catch (_: Throwable) {
                null
            }
        }

    /**
     * 顺时针旋转照片 90°，生成新文件名确保图片缓存立即刷新，并删除旧图文件
     */
    suspend fun rotatePhoto90Degrees(context: Context, sourcePath: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val srcFile = File(sourcePath)
                if (!srcFile.exists()) return@withContext null
                val decoded = BitmapFactory.decodeFile(sourcePath) ?: return@withContext null
                val matrix = Matrix().apply { postRotate(90f) }
                val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                val newPath = writeToPhotosDir(context, rotated)
                if (rotated !== decoded) decoded.recycle()
                rotated.recycle()
                runCatching { srcFile.delete() }
                newPath
            } catch (_: Throwable) {
                null
            }
        }

    /**
     * 将用户在全屏看图器手绘的红笔圈重点轨迹（归一化图片坐标 0..1）烧录保存到高清照片中
     */
    suspend fun burnAnnotationsOntoPhoto(
        context: Context,
        sourcePath: String,
        normalizedStrokes: List<List<Pair<Float, Float>>>
    ): String? = withContext(Dispatchers.IO) {
        if (normalizedStrokes.isEmpty()) return@withContext sourcePath
        try {
            val srcFile = File(sourcePath)
            if (!srcFile.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inMutable = true }
            val bitmap = BitmapFactory.decodeFile(sourcePath, opts) ?: return@withContext null
            val mutableBmp = if (bitmap.isMutable) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, true).also { bitmap.recycle() }
            }

            val canvas = Canvas(mutableBmp)
            val strokePx = (min(mutableBmp.width, mutableBmp.height) * 0.0085f).coerceAtLeast(5f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 38, 38)
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            val w = mutableBmp.width.toFloat()
            val h = mutableBmp.height.toFloat()

            normalizedStrokes.forEach { pts ->
                if (pts.size >= 2) {
                    val path = Path()
                    path.moveTo(pts[0].first * w, pts[0].second * h)
                    for (i in 1 until pts.size) {
                        path.lineTo(pts[i].first * w, pts[i].second * h)
                    }
                    canvas.drawPath(path, paint)
                } else if (pts.size == 1) {
                    canvas.drawCircle(pts[0].first * w, pts[0].second * h, strokePx, paint)
                }
            }

            val newPath = writeToPhotosDir(context, mutableBmp)
            mutableBmp.recycle()
            runCatching { srcFile.delete() }
            newPath
        } catch (_: Throwable) {
            null
        }
    }

    private fun writeToPhotosDir(context: Context, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "house_photos").apply { mkdirs() }
        val destFile = File(dir, "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        FileOutputStream(destFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            fos.flush()
        }
        return destFile.absolutePath
    }

    private fun readExifRotation(filePath: String): Int = runCatching {
        val exif = ExifInterface(filePath)
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        exifOrientationToDegrees(orientation)
    }.getOrDefault(0)

    private fun exifOrientationToDegrees(orientation: Int): Int = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }

    private fun decodeSampledBitmapFromFile(path: String, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        val longest = max(width, height)
        while (longest / inSampleSize > maxDimension * 1.6) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun rotateAndScaleBitmap(source: Bitmap, rotationDegrees: Int, maxDimension: Int): Bitmap {
        val matrix = Matrix()
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees.toFloat())
        }
        val rotatedW = if (rotationDegrees == 90 || rotationDegrees == 270) source.height else source.width
        val rotatedH = if (rotationDegrees == 90 || rotationDegrees == 270) source.width else source.height
        val longest = max(rotatedW, rotatedH)
        if (longest > maxDimension) {
            val scale = maxDimension.toFloat() / longest.toFloat()
            matrix.postScale(scale, scale)
        }
        return if (matrix.isIdentity) {
            source
        } else {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        }
    }

    fun formatDuration(ms: Long): String {
        val totalSec = max(0L, (ms / 1000.0).roundToInt().toLong())
        val m = totalSec / 60
        val s = totalSec % 60
        return "%02d:%02d".format(m, s)
    }
}
