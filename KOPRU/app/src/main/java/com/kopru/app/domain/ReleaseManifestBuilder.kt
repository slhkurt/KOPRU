package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity

/** Creates a UTF-8 JSON inventory for a local staging archive; it is not a DDEX message. */
object ReleaseManifestBuilder {
    fun build(release: ReleaseBatchEntity, tracks: List<TrackItemEntity>): String {
        val sorted = tracks.sortedBy { it.trackNumber }
        return buildString {
            appendLine("{")
            appendLine("  \"format\": \"KOPRU_STAGING_MANIFEST_V1\",")
            appendLine("  \"release\": {")
            appendLine("    \"id\": \"${escape(release.id)}\",")
            appendLine("    \"title\": \"${escape(release.title)}\",")
            appendLine("    \"primaryArtist\": \"${escape(release.primaryArtist)}\",")
            appendLine("    \"releaseDateEpoch\": ${release.releaseDateEpoch},")
            appendLine("    \"upc\": ${nullable(release.upc)},")
            appendLine("    \"labelName\": \"${escape(release.labelName)}\",")
            appendLine("    \"phonogramCopyright\": \"${escape(release.phonogramCopyright)}\",")
            appendLine("    \"copyright\": \"${escape(release.copyright)}\",")
            appendLine("    \"genre\": \"${escape(release.genre)}\",")
            appendLine("    \"language\": \"${escape(release.language)}\",")
            appendLine("    \"isExplicit\": ${release.isExplicit},")
            appendLine("    \"aiDisclosure\": \"${escape(release.aiDisclosure)}\"")
            appendLine("  },")
            appendLine("  \"artwork\": {")
            appendLine("    \"path\": ${nullable(artworkEntryPath(release))},")
            appendLine("    \"mimeType\": ${nullable(release.artworkMimeType)},")
            appendLine("    \"width\": ${release.artworkWidth ?: "null"},")
            appendLine("    \"height\": ${release.artworkHeight ?: "null"},")
            appendLine("    \"sizeBytes\": ${release.artworkSizeBytes ?: "null"}")
            appendLine("  },")
            appendLine("  \"tracks\": [")
            sorted.forEachIndexed { index, track ->
                appendLine("    {")
                appendLine("      \"trackNumber\": ${track.trackNumber},")
                appendLine("      \"title\": \"${escape(track.title)}\",")
                appendLine("      \"primaryArtist\": \"${escape(track.primaryArtist)}\",")
                appendLine("      \"isrc\": ${nullable(track.isrc)},")
                appendLine("      \"audioMimeType\": ${nullable(track.audioMimeType)},")
                appendLine("      \"audioDurationMs\": ${track.audioDurationMs ?: "null"},")
                appendLine("      \"audioPath\": ${nullable(audioEntryPath(track))}")
                append("    }")
                if (index != sorted.lastIndex) append(',')
                appendLine()
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    fun artworkEntryPath(release: ReleaseBatchEntity): String? = when (release.artworkMimeType) {
        "image/jpeg" -> "artwork/cover.jpg"
        "image/png" -> "artwork/cover.png"
        else -> null
    }

    fun audioEntryPath(track: TrackItemEntity): String {
        val extension = when (track.audioMimeType?.lowercase()) {
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/flac", "audio/x-flac" -> "flac"
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/aac", "audio/aacp" -> "aac"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/mp4", "audio/x-m4a" -> "m4a"
            else -> error("Ses dosyası MIME türü tanınmıyor: ${track.audioMimeType}")
        }
        val safeTitle = track.title.replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_').take(60).ifBlank { "track" }
        return "audio/${track.trackNumber.toString().padStart(2, '0')}_$safeTitle.$extension"
    }

    private fun nullable(value: String?): String =
        value?.let { "\""+ escape(it) +"\"" } ?: "null"

    private fun escape(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }
}
