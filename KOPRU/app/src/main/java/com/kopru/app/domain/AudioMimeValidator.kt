package com.kopru.app.domain

object AudioMimeValidator {
    private val supported = setOf(
        "audio/wav", "audio/x-wav", "audio/wave", "audio/flac",
        "audio/mpeg", "audio/mp4", "audio/aac", "audio/ogg"
    )

    fun requireSupported(mimeType: String?): String {
        val normalized = mimeType?.substringBefore(';')?.trim()?.lowercase()
        require(normalized != null && normalized in supported) {
            "Desteklenmeyen ses biçimi. WAV, FLAC, MP3, AAC, OGG veya M4A seçin."
        }
        return normalized
    }
}
