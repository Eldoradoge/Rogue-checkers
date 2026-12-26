package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Device-local store for the user's custom circular account avatar.
 * Reads images supplied via the zero-permission Android Photo Picker,
 * applies EXIF rotation, center-crops to a crisp square, and saves to app-internal storage.
 */
class AccountAvatarStore(context: Context) {

    private val appContext = context.applicationContext
    private val avatarFile = File(appContext.filesDir, AVATAR_FILE_NAME)

    private val _avatarBitmap = MutableStateFlow<ImageBitmap?>(loadSavedBitmap())
    val avatarBitmap: StateFlow<ImageBitmap?> = _avatarBitmap.asStateFlow()

    private fun loadSavedBitmap(): ImageBitmap? {
        if (!avatarFile.exists() || avatarFile.length() == 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(avatarFile.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }

    suspend fun saveFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val imageBytes = readUriBytes(uri)
                ?: error("Could not read selected image. Please try another picture.")
            require(imageBytes.isNotEmpty()) {
                "Selected image file is empty."
            }

            val decoded = decodeAvatarBitmap(imageBytes)
                ?: error("Unsupported image format. Please choose a JPG, PNG, WebP, or HEIC photo.")

            val square = cropAndScaleSquare(decoded, TARGET_SIZE_PX)
            val flattened = flattenIfTransparent(square)

            val tmpFile = File(appContext.filesDir, "$AVATAR_FILE_NAME.tmp")
            FileOutputStream(tmpFile).use { out ->
                check(flattened.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    "Could not encode avatar image."
                }
            }
            if (!tmpFile.renameTo(avatarFile)) {
                tmpFile.copyTo(avatarFile, overwrite = true)
                tmpFile.delete()
            }

            if (square !== decoded && !decoded.isRecycled) decoded.recycle()
            if (flattened !== square && !square.isRecycled) square.recycle()

            _avatarBitmap.value = flattened.asImageBitmap()
        }
    }

    private fun readUriBytes(uri: Uri): ByteArray? {
        val stream = runCatching { appContext.contentResolver.openInputStream(uri) }.getOrNull()
            ?: runCatching {
                appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.createInputStream()
            }.getOrNull()
            ?: return null

        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_SOURCE_IMAGE_BYTES) {
                    error("Selected image is too large (max 25 MB).")
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
    }

    private fun decodeAvatarBitmap(bytes: ByteArray): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fromDecoder = runCatching {
                val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    // Force software ARGB_8888 so cropping, compression, and Compose rendering always work
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val minDim = min(info.size.width, info.size.height)
                    if (minDim > TARGET_SIZE_PX * 2) {
                        val scale = (TARGET_SIZE_PX * 2f) / minDim.toFloat()
                        val targetW = (info.size.width * scale).toInt().coerceAtLeast(1)
                        val targetH = (info.size.height * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.getOrNull()
            if (fromDecoder != null) return fromDecoder
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, TARGET_SIZE_PX * 2)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
            ?: return null

        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifOrientation(rawBitmap, orientation)
        if (oriented !== rawBitmap && !rawBitmap.isRecycled) rawBitmap.recycle()
        return oriented
    }

    private fun flattenIfTransparent(source: Bitmap): Bitmap {
        if (!source.hasAlpha()) return source
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.rgb(15, 10, 20))
        canvas.drawBitmap(source, 0f, 0f, null)
        return result
    }

    fun clearAvatar() {
        runCatching {
            if (avatarFile.exists()) avatarFile.delete()
        }
        _avatarBitmap.value = null
    }

    fun reloadFromDisk() {
        _avatarBitmap.value = loadSavedBitmap()
    }

    fun exportBase64(): String? {
        if (!avatarFile.exists() || avatarFile.length() !in 1L..MAX_BACKUP_IMAGE_BYTES) return null
        return runCatching {
            Base64.encodeToString(avatarFile.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun importBase64(encoded: String?): Boolean {
        if (encoded.isNullOrBlank()) return false
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            if (bytes.isEmpty() || bytes.size > MAX_BACKUP_IMAGE_BYTES) return false
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
            val square = cropAndScaleSquare(decoded, TARGET_SIZE_PX)
            FileOutputStream(avatarFile).use { out ->
                square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            if (square !== decoded && !decoded.isRecycled) decoded.recycle()
            _avatarBitmap.value = square.asImageBitmap()
            true
        }.getOrDefault(false)
    }

    private fun computeInSampleSize(width: Int, height: Int, minTarget: Int): Int {
        var sample = 1
        while (min(width / sample, height / sample) > minTarget * 2) {
            sample *= 2
        }
        return sample
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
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
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun cropAndScaleSquare(source: Bitmap, targetSize: Int): Bitmap {
        val side = min(source.width, source.height)
        val x = ((source.width - side) / 2).coerceAtLeast(0)
        val y = ((source.height - side) / 2).coerceAtLeast(0)
        val cropped = if (source.width == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, x, y, side, side)
        }
        val scaled = if (cropped.width == targetSize) {
            cropped
        } else {
            Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        }
        if (cropped !== source && cropped !== scaled && !cropped.isRecycled) {
            cropped.recycle()
        }
        return scaled
    }

    companion object {
        const val AVATAR_FILE_NAME = "account_avatar.jpg"
        private const val TARGET_SIZE_PX = 384
        private const val JPEG_QUALITY = 88
        private const val MAX_BACKUP_IMAGE_BYTES = 2 * 1024 * 1024L
        private const val MAX_SOURCE_IMAGE_BYTES = 25 * 1024 * 1024L
    }
}
