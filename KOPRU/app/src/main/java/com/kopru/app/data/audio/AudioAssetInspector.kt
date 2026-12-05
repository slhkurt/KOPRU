package com.kopru.app.data.audio

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.kopru.app.domain.AudioMimeValidator

data class AudioAssetInfo(
    val uri: Uri,
    val mimeType: String,
    val durationMs: Long?,
    val sizeBytes: Long?,
    val sampleRateHz: Int?,
    val channelCount: Int?,
    val bitrateBps: Int?
)

private data class AudioTechnicalFormat(
    val codecMimeType: String?,
    val sampleRateHz: Int?,
    val channelCount: Int?,
    val bitrateBps: Int?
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
        val duration: Long?
        val metadataBitrate: Int?
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.takeIf { it > 0 }
            metadataBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()
                ?.takeIf { it > 0 }
        } finally {
            retriever.release()
        }
        require(duration != null) { "Ses dosyasının süresi okunamadı veya dosya geçersiz." }

        val technical = inspectTechnicalFormat(context, uri)
        val actualCodec = technical.codecMimeType
        require(actualCodec == null || actualCodec in setOf("audio/mpeg", "audio/flac")) {
            "Seçilen dosyanın gerçek ses codec'i MP3 veya FLAC değil."
        }
        return AudioAssetInfo(
            uri = uri,
            mimeType = mime,
            durationMs = duration,
            sizeBytes = size,
            sampleRateHz = technical.sampleRateHz,
            channelCount = technical.channelCount,
            bitrateBps = technical.bitrateBps ?: metadataBitrate
        )
    }

    private fun inspectTechnicalFormat(context: Context, uri: Uri): AudioTechnicalFormat {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val trackMime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (trackMime.startsWith("audio/")) {
                    return AudioTechnicalFormat(
                        codecMimeType = trackMime,
                        sampleRateHz = format.intOrNull(MediaFormat.KEY_SAMPLE_RATE),
                        channelCount = format.intOrNull(MediaFormat.KEY_CHANNEL_COUNT),
                        bitrateBps = format.intOrNull(MediaFormat.KEY_BIT_RATE)
                    )
                }
            }
            AudioTechnicalFormat(null, null, null, null)
        } catch (_: Exception) {
            AudioTechnicalFormat(null, null, null, null)
        } finally {
            extractor.release()
        }
    }

    private fun MediaFormat.intOrNull(key: String): Int? =
        runCatching { getInteger(key).takeIf { it > 0 } }.getOrNull()
}
