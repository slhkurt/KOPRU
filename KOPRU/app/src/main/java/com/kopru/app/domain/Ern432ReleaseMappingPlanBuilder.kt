package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity

data class Ern432TrackMapping(
    val trackId: String,
    val trackNumber: Int,
    val resourceReference: String,
    val releaseReference: String,
    val title: String,
    val artist: String,
    val isrc: String?,
    val audioArchivePath: String,
    val durationMs: Long
)

data class Ern432ReleaseMappingPlan(
    val releaseId: String,
    val releaseReference: String,
    val artistPartyReference: String,
    val labelPartyReference: String?,
    val artworkResourceReference: String?,
    val artworkArchivePath: String?,
    val tracks: List<Ern432TrackMapping>,
    val json: String
)

/**
 * Creates a deterministic KÖPRÜ-side mapping inventory for later ERN XML serialization.
 * It is not an ERN XML document and does not claim XSD/profile conformance.
 */
object Ern432ReleaseMappingPlanBuilder {
    fun build(release: ReleaseBatchEntity, tracks: List<TrackItemEntity>): Ern432ReleaseMappingPlan {
        require(release.title.isNotBlank()) { "Yayın adı boş olamaz." }
        require(release.primaryArtist.isNotBlank()) { "Yayın sanatçısı boş olamaz." }
        require(tracks.all { it.releaseId == release.id }) { "Başka bir yayına ait parça eşlenemez." }
        val sorted = tracks.sortedBy { it.trackNumber }
        require(sorted.map { it.id }.distinct().size == sorted.size) { "Aynı parça birden fazla kez eşlenemez." }
        require(sorted.size in 1..6) { "Yayın 1–6 parça içermelidir." }
        require(sorted.map { it.trackNumber } == (1..sorted.size).toList()) {
            "Parça numaraları 1'den başlayarak kesintisiz olmalıdır."
        }
        require(sorted.all { it.title.isNotBlank() && it.primaryArtist.isNotBlank() }) {
            "Her parçanın adı ve sanatçısı bulunmalıdır."
        }
        require(sorted.all { !it.audioUri.isNullOrBlank() && it.audioDurationMs != null && it.audioDurationMs > 0 }) {
            "Her parçaya ses dosyası ve geçerli süre eklenmelidir."
        }

        val artistRef = "P_ARTIST"
        val labelRef = release.labelName.trim().takeIf { it.isNotEmpty() }?.let { "P_LABEL" }
        val artworkPath = ReleaseManifestBuilder.artworkEntryPath(release)
        val artworkRef = artworkPath?.let { "A_COVER" }
        val mappedTracks = sorted.map { track ->
            Ern432TrackMapping(
                trackId = track.id,
                trackNumber = track.trackNumber,
                resourceReference = "A_TRACK_" + track.trackNumber,
                releaseReference = "R_TRACK_" + track.trackNumber,
                title = track.title,
                artist = track.primaryArtist,
                isrc = track.isrc?.trim()?.takeIf { it.isNotEmpty() },
                audioArchivePath = ReleaseManifestBuilder.audioEntryPath(track),
                durationMs = track.audioDurationMs!!
            )
        }
        val releaseRef = "R_RELEASE"
        val json = buildString {
            appendLine("{")
            appendLine("  \"format\": \"KOPRU_ERN432_MAPPING_PLAN_V1\",")
            appendLine("  \"status\": \"MAPPING_PLAN_ONLY_NOT_ERN_XML\",")
            appendLine("  \"release\": {")
            appendLine("    \"databaseId\": \"" + escape(release.id) + "\",")
            appendLine("    \"releaseReference\": \"" + escape(releaseRef) + "\",")
            appendLine("    \"title\": \"" + escape(release.title) + "\",")
            appendLine("    \"artist\": \"" + escape(release.primaryArtist) + "\",")
            appendLine("    \"upc\": " + nullable(release.upc) + ",")
            appendLine("    \"label\": " + nullable(release.labelName.takeIf { it.isNotBlank() }) + ",")
            appendLine("    \"artistPartyReference\": \"" + escape(artistRef) + "\",")
            appendLine("    \"labelPartyReference\": " + nullable(labelRef) + ",")
            appendLine("    \"artworkResourceReference\": " + nullable(artworkRef) + ",")
            appendLine("    \"artworkArchivePath\": " + nullable(artworkPath))
            appendLine("  },")
            appendLine("  \"tracks\": [")
            mappedTracks.forEachIndexed { index, track ->
                appendLine("    {")
                appendLine("      \"databaseId\": \"" + escape(track.trackId) + "\",")
                appendLine("      \"trackNumber\": " + track.trackNumber + ",")
                appendLine("      \"resourceReference\": \"" + escape(track.resourceReference) + "\",")
                appendLine("      \"releaseReference\": \"" + escape(track.releaseReference) + "\",")
                appendLine("      \"title\": \"" + escape(track.title) + "\",")
                appendLine("      \"artist\": \"" + escape(track.artist) + "\",")
                appendLine("      \"isrc\": " + nullable(track.isrc) + ",")
                appendLine("      \"audioArchivePath\": \"" + escape(track.audioArchivePath) + "\",")
                appendLine("      \"durationMs\": " + track.durationMs)
                append("    }")
                if (index != mappedTracks.lastIndex) append(',')
                appendLine()
            }
            appendLine("  ],")
            appendLine("  \"notImplemented\": [\"PartyList XML\", \"ResourceList XML\", \"ReleaseList XML\", \"DealList\", \"DSP Release Profile\", \"XSD/AVS validation\"]")
            appendLine("}")
        }
        return Ern432ReleaseMappingPlan(
            releaseId = release.id,
            releaseReference = releaseRef,
            artistPartyReference = artistRef,
            labelPartyReference = labelRef,
            artworkResourceReference = artworkRef,
            artworkArchivePath = artworkPath,
            tracks = mappedTracks,
            json = json
        )
    }

    private fun nullable(value: String?): String = value?.let { "\""+ escape(it) +"\"" } ?: "null"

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
