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
    const val MAX_BYTES = 20L * 1024 * 1024
    const val RECOMMENDED_MIN_EDGE = 1400

    fun inspect(context: Context, uri: Uri): ArtworkAssetInfo {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.lowercase()
            ?: error("Kapak görselinin MIME türü okunamadı.")
        require(mime in setOf("image/jpeg", "image/png")) {
            "Kapak görseli JPEG veya PNG olmalıdır."
        }
        val size = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0).takeIf { it >= 0 } else null
        } ?: error("Kapak dosyasının boyutu okunamadı.")
        require(size in 1..MAX_BYTES) { "Kapak görseli 20 MB sınırını aşamaz." }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val input = resolver.openInputStream(uri) ?: error("Kapak görseli açılamadı.")
        input.use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outWidth > 0 && options.outHeight > 0) { "Görsel boyutları okunamadı." }
        require(options.outWidth == options.outHeight) { "Kapak görseli kare olmalıdır." }
        require(options.outWidth >= RECOMMENDED_MIN_EDGE) {
            "Kapak en az 1400×1400 piksel olmalıdır."
        }
        return ArtworkAssetInfo(uri, mime, size, options.outWidth, options.outHeight)
    }
}
