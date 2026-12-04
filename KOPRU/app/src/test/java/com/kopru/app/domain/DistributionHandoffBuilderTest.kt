package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class DistributionHandoffBuilderTest {
    @Test
    fun metadataCsvQuotesCommasAndIncludesTrackAssets() {
        val release = ReleaseBatchEntity(
            title = "Single, Vol. 1", primaryArtist = "NOKTASIZ",
            releaseDateEpoch = 1796342400000, labelName = "My Label", genre = "Pop", language = "tr"
        )
        val track = TrackItemEntity(
            releaseId = release.id, trackNumber = 1, title = "A, B",
            primaryArtist = "NOKTASIZ", audioMimeType = "audio/mpeg", audioDurationMs = 180000
        )
        val csv = DistributionHandoffBuilder.buildMetadataCsv(release, listOf(track))
        assertTrue(csv.contains("\"Single, Vol. 1\""))
        assertTrue(csv.contains("\"A, B\""))
        assertTrue(csv.contains("audio/01_A_B.mp3"))
        assertTrue(csv.startsWith("\"release_title\","))
    }

    @Test
    fun checklistReportsMissingOrUnsupportedTechnicalInformation() {
        val release = ReleaseBatchEntity(
            title = "Test", releaseDateEpoch = 1796342400000,
            artworkMimeType = "image/png", artworkWidth = 1400, artworkHeight = 1200,
            artworkSizeBytes = 1000
        )
        val track = TrackItemEntity(
            releaseId = release.id, trackNumber = 1, title = "Track",
            audioMimeType = "audio/wav", audioDurationMs = 1000
        )
        val checklist = DistributionHandoffBuilder.buildDeliveryChecklist(release, listOf(track))
        assertTrue(checklist.contains("TEKNİK METADATA EKSİK"))
        assertTrue(checklist.contains("KAPAK KARE DEĞİL"))
        assertTrue(checklist.contains("otomatik gönderilmemiştir"))
    }

    @Test
    fun checklistIncludesKnownAudioTechnicalMetadata() {
        val release = ReleaseBatchEntity(
            title = "Test", releaseDateEpoch = 1796342400000,
            artworkMimeType = "image/jpeg", artworkWidth = 3000, artworkHeight = 3000,
            artworkSizeBytes = 1000
        )
        val track = TrackItemEntity(
            releaseId = release.id, trackNumber = 1, title = "Track",
            audioMimeType = "audio/mpeg", audioDurationMs = 1000,
            sampleRateHz = 44100, channelCount = 2, bitrateBps = 320000
        )
        val checklist = DistributionHandoffBuilder.buildDeliveryChecklist(release, listOf(track))
        assertTrue(checklist.contains("44100 Hz, 2 kanal"))
    }
}
