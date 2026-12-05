package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseReadinessValidatorTest {
    private fun release() = ReleaseBatchEntity(
        title = "Tekrar", primaryArtist = "NOKTASIZ", releaseDateEpoch = 1_800_000_000_000,
        upc = "4006381333931", labelName = "NOKTASIZ", phonogramCopyright = "2026 NOKTASIZ",
        copyright = "2026 NOKTASIZ", genre = "Electronic", language = "tr",
        aiDisclosure = "NOT_USED", selectedPlatformsCsv = "spotify",
        artworkUri = "content://art/1", artworkMimeType = "image/jpeg",
        artworkWidth = 3000, artworkHeight = 3000, artworkSizeBytes = 1_000_000
    )

    private fun track() = TrackItemEntity(
        releaseId = "release-1", trackNumber = 1, title = "Tekrar",
        primaryArtist = "NOKTASIZ", isrc = "TRABC2600001",
        audioUri = "content://audio/1", audioMimeType = "audio/wav", audioDurationMs = 180_000
    )

    @Test fun completeReleaseHasNoBlockers() {
        val report = ReleaseReadinessValidator.validate(release(), listOf(track()))
        assertTrue(report.isReady)
        assertEquals(0, report.blockerCount)
    }

    @Test fun missingAudioAndIsrcAreBlockers() {
        val report = ReleaseReadinessValidator.validate(release(), listOf(track().copy(audioUri = null, isrc = null)))
        assertFalse(report.isReady)
        assertTrue(report.issues.any { it.code == "track.1.audio" })
        assertTrue(report.issues.any { it.code == "track.1.isrc" })
    }

    @Test fun missingUpcIsWarningNotBlocker() {
        val report = ReleaseReadinessValidator.validate(release().copy(upc = null), listOf(track()))
        assertTrue(report.isReady)
        assertTrue(report.issues.any { it.code == "release.upc.missing" })
    }

    @Test fun trackCountOutsideRangeBlocksReadiness() {
        val report = ReleaseReadinessValidator.validate(release(), emptyList())
        assertFalse(report.isReady)
        assertTrue(report.issues.any { it.code == "tracks.count" })
    }

    @Test fun nonSquareArtworkBlocksReadiness() {
        val report = ReleaseReadinessValidator.validate(release().copy(artworkWidth = 3000, artworkHeight = 2000), listOf(track()))
        assertFalse(report.isReady)
        assertTrue(report.issues.any { it.code == "release.artwork.shape" })
    }

    @Test fun undersizedArtworkBlocksReadiness() {
        val report = ReleaseReadinessValidator.validate(release().copy(artworkWidth = 1200, artworkHeight = 1200), listOf(track()))
        assertFalse(report.isReady)
        assertTrue(report.issues.any { it.code == "release.artwork.resolution" })
    }

    @Test fun oversizedArtworkBlocksReadiness() {
        val report = ReleaseReadinessValidator.validate(release().copy(artworkSizeBytes = 20L * 1024 * 1024 + 1), listOf(track()))
        assertFalse(report.isReady)
        assertTrue(report.issues.any { it.code == "release.artwork.size" })
    }

    @Test fun unknownAudioTechnicalMetadataIsWarning() {
        val report = ReleaseReadinessValidator.validate(release(), listOf(track()))
        assertTrue(report.isReady)
        assertTrue(report.issues.any { it.code == "track.1.audio.technical.unknown" })
    }
}
