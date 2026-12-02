package com.example.mymoney.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Tiện ích xử lý file ảnh / icon & ảnh đại diện (avatar) người dùng tải lên từ thiết bị:
 * - Tự động xoay đúng chiều EXIF (ảnh chụp dọc từ camera không bị xoay ngang).
 * - Cắt vuông trung tâm & thu gọn (96x96 cho icon, 192x192 cho avatar).
 * - Mã hóa Base64 dạng "img:<base64>" để lưu trực tiếp vào Firestore & đồng bộ đa thiết bị.
 * - Bộ nhớ đệm ImageBitmap trong RAM giúp cuộn danh sách mượt mà.
 */
object CustomIconCodec {

    const val CUSTOM_ICON_PREFIX = "img:"
    private const val TARGET_ICON_SIZE_PX = 96
    private const val TARGET_AVATAR_SIZE_PX = 192
    private const val MAX_PNG_BYTES = 28 * 1024

    private const val MAX_CACHE_SIZE = 64
    private val bitmapCache = object : LinkedHashMap<String, ImageBitmap>(MAX_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean {
            return size > MAX_CACHE_SIZE
        }
    }

    private fun getCachedBitmap(key: String): ImageBitmap? = synchronized(bitmapCache) {
        bitmapCache[key]
    }

    private fun putCachedBitmap(key: String, bmp: ImageBitmap) = synchronized(bitmapCache) {
        bitmapCache[key] = bmp
    }

    fun isCustomIcon(iconName: String?): Boolean =
        iconName != null && iconName.startsWith(CUSTOM_ICON_PREFIX) && iconName.length > CUSTOM_ICON_PREFIX.length

    fun encodeUriToIconString(context: Context, uri: Uri): String? =
        encodeSquareBitmap(context, uri, targetPx = TARGET_ICON_SIZE_PX, preferPng = true)

    fun encodeAvatarUriToString(context: Context, uri: Uri): String? =
        encodeSquareBitmap(context, uri, targetPx = TARGET_AVATAR_SIZE_PX, preferPng = false)

    private fun readExifRotationDegrees(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun encodeSquareBitmap(
        context: Context,
        uri: Uri,
        targetPx: Int,
        preferPng: Boolean
    ): String? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetPx * 2 &&
                bounds.outHeight / (sampleSize * 2) >= targetPx * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawDecoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotation = readExifRotationDegrees(context, uri)
            val decoded = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val rotated = Bitmap.createBitmap(
                    rawDecoded, 0, 0, rawDecoded.width, rawDecoded.height, matrix, true
                )
                if (rotated !== rawDecoded) rawDecoded.recycle()
                rotated
            } else {
                rawDecoded
            }

            val side = min(decoded.width, decoded.height)
            val startX = (decoded.width - side) / 2
            val startY = (decoded.height - side) / 2
            val cropped = if (decoded.width != decoded.height) {
                Bitmap.createBitmap(decoded, startX, startY, side, side)
            } else {
                decoded
            }
            val scaled = if (cropped.width != targetPx || cropped.height != targetPx) {
                cropped.scale(targetPx, targetPx)
            } else {
                cropped
            }

            val bytes = if (preferPng) {
                val pngOut = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
                if (pngOut.size() <= MAX_PNG_BYTES) {
                    pngOut.toByteArray()
                } else {
                    compressJpegOnWhite(scaled)
                }
            } else {
                compressJpegOnWhite(scaled)
            }

            if (cropped !== decoded) decoded.recycle()
            if (scaled !== cropped) cropped.recycle()

            val encoded = CUSTOM_ICON_PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP)
            // Cache lại đúng ảnh đã nén để hiển thị đồng nhất trước và sau khi khởi động lại app
            val decodedForCache = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            putCachedBitmap(encoded, (decodedForCache ?: scaled).asImageBitmap())
            encoded
        } catch (_: Throwable) {
            null
        }
    }

    private fun compressJpegOnWhite(bitmap: Bitmap): ByteArray {
        val opaque = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(opaque)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        val jpegOut = ByteArrayOutputStream()
        opaque.compress(Bitmap.CompressFormat.JPEG, 84, jpegOut)
        opaque.recycle()
        return jpegOut.toByteArray()
    }

    fun decodeIconToBitmap(iconName: String?): ImageBitmap? {
        if (!isCustomIcon(iconName)) return null
        val key = iconName!!
        getCachedBitmap(key)?.let { return it }
        return try {
            val raw = Base64.decode(key.removePrefix(CUSTOM_ICON_PREFIX), Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            putCachedBitmap(key, imageBitmap)
            imageBitmap
        } catch (_: Throwable) {
            null
        }
    }
}
