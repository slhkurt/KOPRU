package com.kopru.app.data.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.kopru.app.domain.AudioMimeValidator

data class AudioAssetInfo(
    val uri: Uri,
    val mimeType: String,
    val durationMs: Long?,
    val sizeBytes: Long?
)

object AudioAssetInspector {
    fun inspect(context: Context, uri: Uri): AudioAssetInfo {
        val mime = AudioMimeValidator.requireSupported(context.contentResolver.getType(uri))
        val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
            ?.takeIf { it >= 0 }
        require(size == null || size <= 500L * 1024 * 1024) {
            "Ses dosyası 500 MB sınırını aşıyor."
        }

        val retriever = MediaMetadataRetriever()
        val duration = try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.takeIf { it > 0 }
        } finally {
            retriever.release()
        }
        require(duration != null) { "Ses dosyasının süresi okunamadı veya dosya geçersiz." }
        return AudioAssetInfo(uri, mime, duration, size)
    }
}
