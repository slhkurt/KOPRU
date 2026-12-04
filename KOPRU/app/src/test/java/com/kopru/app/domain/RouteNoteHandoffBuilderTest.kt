package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteNoteHandoffBuilderTest {
    @Test
    fun metadataCsvQuotesCommasAndIncludesTrackAssets() {
        val release = ReleaseBatchEntity(
            title = "Single, Vol. 1",
            primaryArtist = "NOKTASIZ",
            releaseDateEpoch = 1796342400000,
            labelName = "My Label",
            genre = "Pop",
            language = "tr"
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "A, B",
            primaryArtist = "NOKTASIZ",
            audioMimeType = "audio/mpeg",
            audioDurationMs = 180000
        )

        val csv = RouteNoteHandoffBuilder.buildMetadataCsv(release, listOf(track))

        assertTrue(csv.contains("\"Single, Vol. 1\""))
        assertTrue(csv.contains("\"A, B\""))
        assertTrue(csv.contains("audio/01_A_B.mp3"))
        assertTrue(csv.startsWith("\"release_title\","))
    }

    @Test
    fun checklistFlagsUnsupportedAudioAndArtwork() {
        val release = ReleaseBatchEntity(
            title = "Test",
            releaseDateEpoch = 1796342400000,
            artworkMimeType = "image/png",
            artworkWidth = 1400,
            artworkHeight = 1400,
            artworkSizeBytes = 1000
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Track",
            audioMimeType = "audio/wav",
            audioDurationMs = 1000
        )

        val checklist = RouteNoteHandoffBuilder.buildUploadChecklist(release, listOf(track))

        assertTrue(checklist.contains("FORMAT KONTROLÜ GEREKLİ"))
        assertTrue(checklist.contains("JPG DEĞİL"))
        assertTrue(checklist.contains("otomatik gönderilmemiştir"))
    }

    @Test
    fun checklistFlagsKnownSampleRateAndBitrateMismatches() {
        val release = ReleaseBatchEntity(
            title = "Test",
            releaseDateEpoch = 1796342400000,
            artworkMimeType = "image/jpeg",
            artworkWidth = 3000,
            artworkHeight = 3000,
            artworkSizeBytes = 1000
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Track",
            audioMimeType = "audio/mpeg",
            audioDurationMs = 1000,
            sampleRateHz = 48000,
            channelCount = 2,
            bitrateBps = 256000
        )

        val checklist = RouteNoteHandoffBuilder.buildUploadChecklist(release, listOf(track))

        assertTrue(checklist.contains("DÜZELT (48000 Hz)"))
    }
    @Test
    fun metadataCsvUsesArtistProfileDefaultsForCreditsAndCopyright() {
        val release = ReleaseBatchEntity(
            title = "Profile defaults",
            primaryArtist = "",
            releaseDateEpoch = 1796342400000
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Default credits",
            primaryArtist = "",
            composers = "",
            lyricists = "",
            audioMimeType = "audio/mpeg"
        )
        val profile = com.kopru.app.data.settings.ArtistSettings(
            artistName = "NOKTASIZ",
            legalName = "Salih Kurt",
            contactEmail = "noktasizx@gmail.com",
            defaultComposer = "Salih Kurt",
            defaultLyricist = "Salih Kurt",
            labelName = "NOKTASIZ Records",
            phonogramCopyright = "2026 Salih Kurt",
            copyright = "2026 Salih Kurt"
        )

        val csv = RouteNoteHandoffBuilder.buildMetadataCsv(release, listOf(track), profile)

        assertTrue(csv.contains("\"noktasizx@gmail.com\""))
        assertTrue(csv.contains("\"NOKTASIZ Records\""))
        assertTrue(csv.contains("\"2026 Salih Kurt\""))
        assertTrue(csv.contains("\"Salih Kurt\""))
    }

    @Test
    fun metadataCsvIncludesEditableFeaturingAndTrackCredits() {
        val release = ReleaseBatchEntity(
            title = "Credits",
            releaseDateEpoch = 1796342400000
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Collaboration",
            audioMimeType = "audio/mpeg",
            featuringArtists = "Guest Artist",
            composers = "Composer One, Composer Two",
            lyricists = "Writer One",
            producers = "Producer One"
        )

        val csv = RouteNoteHandoffBuilder.buildMetadataCsv(release, listOf(track))

        assertTrue(csv.contains("\"featuring_artists\""))
        assertTrue(csv.contains("\"Guest Artist\""))
        assertTrue(csv.contains("\"Composer One, Composer Two\""))
        assertTrue(csv.contains("\"Writer One\""))
        assertTrue(csv.contains("\"Producer One\""))
    }
}
