package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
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
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Could not read selected image.")

            require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                "Selected file is not a valid image."
            }

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, TARGET_SIZE_PX * 2)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: error("Could not decode selected image.")

            val orientation = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val oriented = applyExifOrientation(rawBitmap, orientation)
            val square = cropAndScaleSquare(oriented, TARGET_SIZE_PX)

            val tmpFile = File(appContext.filesDir, "$AVATAR_FILE_NAME.tmp")
            FileOutputStream(tmpFile).use { out ->
                check(square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    "Could not encode avatar image."
                }
            }
            if (!tmpFile.renameTo(avatarFile)) {
                tmpFile.copyTo(avatarFile, overwrite = true)
                tmpFile.delete()
            }

            if (oriented !== rawBitmap && !rawBitmap.isRecycled) rawBitmap.recycle()
            if (square !== oriented && !oriented.isRecycled) oriented.recycle()

            _avatarBitmap.value = square.asImageBitmap()
        }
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
    }
}
