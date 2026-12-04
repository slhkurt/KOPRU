package com.kopru.app.domain

object TrackMetadataValidator {
    private val isrcPattern = Regex("^[A-Z]{2}[A-Z0-9]{3}[0-9]{7}$")

    fun normalizeIsrc(value: String): String? {
        val normalized = value.trim().uppercase().replace("-", "").replace(" ", "")
        if (normalized.isEmpty()) return null
        require(isrcPattern.matches(normalized)) {
            "ISRC 12 karakter olmalı (ör. TRABC2400001)."
        }
        return normalized
    }

    fun requireTrackTitle(value: String): String {
        val normalized = value.trim()
        require(normalized.isNotEmpty()) { "Parça adı boş bırakılamaz." }
        require(normalized.length <= 200) { "Parça adı 200 karakteri aşamaz." }
        return normalized
    }
}
