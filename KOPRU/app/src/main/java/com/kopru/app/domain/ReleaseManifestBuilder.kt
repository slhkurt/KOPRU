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
            appendLine("    \"uri\": ${nullable(release.artworkUri)},")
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
                appendLine("      \"audioDurationMs\": ${track.audioDurationMs ?: "null"}")
                append("    }")
                if (index != sorted.lastIndex) append(',')
                appendLine()
            }
            appendLine("  ]")
            appendLine("}")
        }
    }

    private fun nullable(value: String?): String =
        value?.let { "\"" + escape(it) + "\"" } ?: "null"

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
