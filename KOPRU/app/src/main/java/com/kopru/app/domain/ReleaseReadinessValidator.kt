package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity

enum class ReadinessSeverity { BLOCKER, WARNING }

data class ReadinessIssue(
    val code: String,
    val message: String,
    val severity: ReadinessSeverity
)

data class ReleaseReadinessReport(
    val issues: List<ReadinessIssue>
) {
    val blockerCount: Int get() = issues.count { it.severity == ReadinessSeverity.BLOCKER }
    val warningCount: Int get() = issues.count { it.severity == ReadinessSeverity.WARNING }
    val isReady: Boolean get() = blockerCount == 0
}

/**
 * Local preflight only. It does not replace a distributor's metadata rules,
 * audio QC, rights review, DDEX XSD validation or delivery acknowledgement.
 */
object ReleaseReadinessValidator {
    fun validate(
        release: ReleaseBatchEntity,
        tracks: List<TrackItemEntity>
    ): ReleaseReadinessReport {
        val issues = mutableListOf<ReadinessIssue>()
        fun blocker(code: String, message: String) {
            issues += ReadinessIssue(code, message, ReadinessSeverity.BLOCKER)
        }
        fun warning(code: String, message: String) {
            issues += ReadinessIssue(code, message, ReadinessSeverity.WARNING)
        }

        if (release.title.isBlank()) blocker("release.title", "Yayın adı eksik.")
        if (release.primaryArtist.isBlank()) blocker("release.artist", "Ana sanatçı eksik.")
        if (release.releaseDateEpoch <= 0L) blocker("release.date", "Yayın tarihi geçersiz.")
        if (release.labelName.isBlank()) blocker("release.label", "Label / plak şirketi bilgisi eksik.")
        if (release.phonogramCopyright.isBlank()) blocker("release.pLine", "℗ fonogram hakkı bilgisi eksik.")
        if (release.copyright.isBlank()) blocker("release.cLine", "© eser/yayın hakkı bilgisi eksik.")
        if (release.genre.isBlank()) blocker("release.genre", "Tür bilgisi eksik.")
        if (release.language.isBlank()) blocker("release.language", "Dil bilgisi eksik.")
        if (release.artworkUri.isNullOrBlank()) blocker("release.artwork", "Kapak görseli eklenmedi.")
        if (release.artworkWidth != null && release.artworkHeight != null && release.artworkWidth != release.artworkHeight) {
            blocker("release.artwork.shape", "Kapak görseli kare değil.")
        }

        release.upc?.takeIf { it.isNotBlank() }?.let {
            if (!Gs1CodeValidator.isValid(it)) blocker("release.upc", "UPC/EAN biçimi veya kontrol hanesi geçersiz.")
        } ?: warning("release.upc.missing", "UPC/EAN henüz girilmedi.")
        if (release.aiDisclosure == "NOT_DECLARED") {
            warning("release.ai.disclosure", "Yapay zekâ kullanım beyanı henüz değerlendirilmedi.")
        }
        if (release.selectedPlatformsCsv.isBlank()) {
            warning("release.platforms", "Dağıtım platformu seçimi yapılmadı.")
        }
        if (tracks.size !in 1..6) {
            blocker("tracks.count", "Yayın 1–6 parça içermelidir.")
        } else {
            tracks.sortedBy { it.trackNumber }.forEachIndexed { index, track ->
                val prefix = "track.${track.trackNumber}"
                if (track.trackNumber != index + 1) blocker("$prefix.order", "Parça numaraları kesintisiz 1'den başlamalı.")
                if (track.title.isBlank()) blocker("$prefix.title", "Parça ${track.trackNumber}: parça adı eksik.")
                if (track.primaryArtist.isBlank()) blocker("$prefix.artist", "Parça ${track.trackNumber}: sanatçı bilgisi eksik.")
                if (track.isrc.isNullOrBlank()) {
                    blocker("$prefix.isrc", "Parça ${track.trackNumber}: ISRC eksik.")
                } else if (runCatching { TrackMetadataValidator.normalizeIsrc(track.isrc) }.isFailure) {
                    blocker("$prefix.isrc.invalid", "Parça ${track.trackNumber}: ISRC biçimi geçersiz.")
                }
                if (track.audioUri.isNullOrBlank()) {
                    blocker("$prefix.audio", "Parça ${track.trackNumber}: ses dosyası eklenmedi.")
                }
                if ((track.audioDurationMs ?: 0L) <= 0L) {
                    blocker("$prefix.duration", "Parça ${track.trackNumber}: ses süresi okunamadı.")
                }
            }
        }
        return ReleaseReadinessReport(issues)
    }
}
