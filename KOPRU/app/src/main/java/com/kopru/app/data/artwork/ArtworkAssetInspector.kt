package com.kopru.app.data.artwork

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns

data class ArtworkAssetInfo(
    val uri: Uri,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int
)

object ArtworkAssetInspector {
    const val MAX_BYTES_EXCLUSIVE = 25L * 1024 * 1024
    const val REQUIRED_EDGE = 3000

    fun inspect(context: Context, uri: Uri): ArtworkAssetInfo {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.substringBefore(';')?.trim()?.lowercase()
            ?: error("Kapak görselinin MIME türü okunamadı.")
        require(mime == "image/jpeg") {
            "RouteNote kapağı JPG/JPEG formatında olmalıdır."
        }
        val size = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0).takeIf { it >= 0 } else null
        } ?: error("Kapak dosyasının boyutu okunamadı.")
        require(size in 1 until MAX_BYTES_EXCLUSIVE) {
            "RouteNote kapak görseli 25 MB'tan küçük olmalıdır."
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val input = resolver.openInputStream(uri) ?: error("Kapak görseli açılamadı.")
        input.use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0) { "Görsel boyutları okunamadı." }
        require(options.outWidth == REQUIRED_EDGE && options.outHeight == REQUIRED_EDGE) {
            "RouteNote kapağı tam 3000×3000 piksel olmalıdır."
        }
        return ArtworkAssetInfo(uri, mime, size, options.outWidth, options.outHeight)
    }
}
