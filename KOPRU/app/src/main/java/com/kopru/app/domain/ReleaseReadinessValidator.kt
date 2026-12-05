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
    private const val MAX_ARTWORK_BYTES_EXCLUSIVE = 25L * 1024 * 1024
    private const val REQUIRED_ARTWORK_EDGE = 3000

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

        if (release.artworkUri.isNullOrBlank()) {
            blocker("release.artwork", "Kapak görseli eklenmedi.")
        } else {
            val mime = release.artworkMimeType?.lowercase()
            if (mime != null && mime != "image/jpeg") {
                blocker("release.artwork.mime", "RouteNote kapağı JPG/JPEG olmalıdır.")
            } else if (mime == null) {
                warning("release.artwork.mime.unknown", "Kapak MIME türü doğrulanamadı.")
            }

            val width = release.artworkWidth
            val height = release.artworkHeight
            if (width == null || height == null) {
                warning("release.artwork.dimensions.unknown", "Kapak piksel ölçüleri doğrulanamadı.")
            } else {
                if (width != REQUIRED_ARTWORK_EDGE || height != REQUIRED_ARTWORK_EDGE) {
                    blocker("release.artwork.resolution", "RouteNote kapağı tam 3000×3000 piksel olmalıdır.")
                }
            }

            warning("release.artwork.colorSpace.unknown", "Kapak RGB renk profili ve görsel içerik uygunluğu otomatik doğrulanmadı; RouteNote yönergelerine göre elle kontrol edin.")

            val size = release.artworkSizeBytes
            if (size == null || size <= 0L) {
                warning("release.artwork.size.unknown", "Kapak dosya boyutu doğrulanamadı.")
            } else if (size >= MAX_ARTWORK_BYTES_EXCLUSIVE) {
                blocker("release.artwork.size", "RouteNote kapağı 25 MB sınırından küçük olmalıdır.")
            }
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
                val audioMime = track.audioMimeType?.substringBefore(';')?.trim()?.lowercase()
                if (audioMime == null) {
                    warning("$prefix.audio.format.unknown", "Parça ${track.trackNumber}: ses formatı doğrulanamadı; RouteNote için MP3 veya FLAC olduğunu kontrol edin.")
                } else if (audioMime !in setOf("audio/mpeg", "audio/flac", "audio/x-flac")) {
                    blocker("$prefix.audio.format", "Parça ${track.trackNumber}: RouteNote MP3 veya FLAC kabul eder.")
                }
                if (track.sampleRateHz == null || track.channelCount == null) {
                    warning("$prefix.audio.technical.unknown", "Parça ${track.trackNumber}: sample rate veya kanal bilgisi okunamadı; teknik uygunluk elle doğrulanmalı.")
                } else {
                    if (track.sampleRateHz != 44_100) blocker("$prefix.audio.sampleRate", "Parça ${track.trackNumber}: örnekleme hızı 44,1 kHz olmalıdır.")
                    if (track.channelCount != 2) blocker("$prefix.audio.channels", "Parça ${track.trackNumber}: ses stereo (2 kanal) olmalıdır.")
                }
                if (audioMime == "audio/mpeg") {
                    val bitrate = track.bitrateBps
                    if (bitrate == null) {
                        warning("$prefix.audio.bitrate.unknown", "Parça ${track.trackNumber}: MP3 bit hızı okunamadı; en az 320 kbps olduğunu elle doğrulayın.")
                    } else if (bitrate < 320_000) {
                        blocker("$prefix.audio.bitrate", "Parça ${track.trackNumber}: MP3 bit hızı en az 320 kbps olmalıdır.")
                    }
                }
            }
        }
        return ReleaseReadinessReport(issues)
    }
}
