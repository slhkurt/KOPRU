package com.kopru.app.domain

object AudioMimeValidator {
    private val supported = setOf(
        "audio/flac", "audio/x-flac", "audio/mpeg"
    )

    fun requireSupported(mimeType: String?): String {
        val normalized = mimeType?.substringBefore(';')?.trim()?.lowercase()
        require(normalized != null && normalized in supported) {
            "RouteNote için MP3 veya FLAC ses dosyası seçin."
        }
        return normalized
    }
}
