package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

object AvatarImageUtils {
    private const val TARGET_SIZE_PX = 160
    private const val MAX_BASE64_LENGTH = 48_000
    const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

    suspend fun uriToAvatarDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver

                val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val rawWidth = bounds.outWidth
                val rawHeight = bounds.outHeight
                if (rawWidth <= 0 || rawHeight <= 0) {
                    error("Não foi possível ler a imagem selecionada.")
                }

                var sampleSize = 1
                while (min(rawWidth / sampleSize, rawHeight / sampleSize) > TARGET_SIZE_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("Falha ao decodificar a imagem.")

                val rotated = if (rotationDegrees != 0f) {
                    val matrix = Matrix().apply { postRotate(rotationDegrees) }
                    val r = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    if (r != decoded) decoded.recycle()
                    r
                } else {
                    decoded
                }

                val side = min(rotated.width, rotated.height)
                val xOffset = (rotated.width - side) / 2
                val yOffset = (rotated.height - side) / 2
                val square = Bitmap.createBitmap(rotated, xOffset, yOffset, side, side)
                if (square != rotated) rotated.recycle()

                val scaled = Bitmap.createScaledBitmap(square, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
                if (scaled != square) square.recycle()

                var quality = 74
                var bytes: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    quality -= 10
                } while (bytes.size * 4 / 3 > MAX_BASE64_LENGTH - 128 && quality >= 30)

                scaled.recycle()
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val dataUri = DATA_URI_PREFIX + encoded
                if (dataUri.length > MAX_BASE64_LENGTH) {
                    error("Imagem muito grande mesmo após compressão. Escolha outra foto.")
                }
                dataUri
            }
        }

    fun decodeDataUriToBitmap(dataUri: String): Bitmap? {
        if (!dataUri.startsWith("data:image/")) return null
        val commaIdx = dataUri.indexOf(',')
        if (commaIdx <= 0 || commaIdx >= dataUri.lastIndex) return null
        return try {
            val base64Part = dataUri.substring(commaIdx + 1)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
