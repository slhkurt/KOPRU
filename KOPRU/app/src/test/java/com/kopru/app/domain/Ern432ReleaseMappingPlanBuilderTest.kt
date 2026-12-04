package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Ern432ReleaseMappingPlanBuilderTest {
    @Test fun mapsOneToSixTracksToStableResourceAndReleaseReferences() {
        val release = ReleaseBatchEntity(
            title = "Gece Yolculuğu",
            primaryArtist = "NOKTASIZ",
            releaseDateEpoch = 1_800_000_000_000,
            upc = "123456789012",
            labelName = "NOKTASIZ",
            artworkMimeType = "image/jpeg",
            artworkWidth = 3000,
            artworkHeight = 3000
        )
        val tracks = listOf(
            TrackItemEntity(
                releaseId = release.id, trackNumber = 1, title = "Yol",
                primaryArtist = "NOKTASIZ", isrc = "TRABC2600001",
                audioUri = "content://audio/1", audioMimeType = "audio/wav",
                audioDurationMs = 181_000
            ),
            TrackItemEntity(
                releaseId = release.id, trackNumber = 2, title = "Dönüş",
                primaryArtist = "NOKTASIZ", isrc = null,
                audioUri = "content://audio/2", audioMimeType = "audio/flac",
                audioDurationMs = 201_000
            )
        )

        val plan = Ern432ReleaseMappingPlanBuilder.build(release, tracks)

        assertEquals("R_RELEASE", plan.releaseReference)
        assertEquals("P_ARTIST", plan.artistPartyReference)
        assertEquals("P_LABEL", plan.labelPartyReference)
        assertEquals("A_COVER", plan.artworkResourceReference)
        assertEquals(listOf("A_TRACK_1", "A_TRACK_2"), plan.tracks.map { it.resourceReference })
        assertEquals(listOf("R_TRACK_1", "R_TRACK_2"), plan.tracks.map { it.releaseReference })
        assertEquals("audio/01_Yol.wav", plan.tracks.first().audioArchivePath)
        assertTrue(plan.json.contains("KOPRU_ERN432_MAPPING_PLAN_V1"))
        assertTrue(plan.json.contains("MAPPING_PLAN_ONLY_NOT_ERN_XML"))
        assertTrue(!plan.json.contains("content://"))
    }

    @Test fun rejectsMissingAudioAndNonContiguousTrackNumbers() {
        val release = ReleaseBatchEntity(
            title = "Tekli", primaryArtist = "NOKTASIZ", releaseDateEpoch = 1_800_000_000_000
        )
        val missingAudio = TrackItemEntity(
            releaseId = release.id, trackNumber = 1, title = "Parça",
            primaryArtist = "NOKTASIZ"
        )
        val nonContiguous = listOf(
            TrackItemEntity(
                releaseId = release.id, trackNumber = 2, title = "Parça 2",
                primaryArtist = "NOKTASIZ", audioUri = "content://a",
                audioMimeType = "audio/wav", audioDurationMs = 1000
            )
        )

        runCatching { Ern432ReleaseMappingPlanBuilder.build(release, listOf(missingAudio)) }
            .onSuccess { throw AssertionError("Missing audio must be rejected") }
        runCatching { Ern432ReleaseMappingPlanBuilder.build(release, nonContiguous) }
            .onSuccess { throw AssertionError("Non-contiguous track numbering must be rejected") }
    }
}
