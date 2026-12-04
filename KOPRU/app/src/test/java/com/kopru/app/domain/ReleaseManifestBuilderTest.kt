package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseManifestBuilderTest {
    @Test fun manifestIncludesReleaseAndTrackAssetsWithoutLosingEscapes() {
        val release = ReleaseBatchEntity(
            title = "Köprü \"Gece\"",
            primaryArtist = "NOKTASIZ",
            releaseDateEpoch = 1_800_000_000_000,
            labelName = "NOKTASIZ",
            artworkUri = "content://art/1",
            artworkMimeType = "image/jpeg",
            artworkWidth = 3000,
            artworkHeight = 3000,
            artworkSizeBytes = 900_000
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Satır\\nİçi",
            primaryArtist = "NOKTASIZ",
            isrc = "TRABC2600001",
            audioUri = "content://audio/1",
            audioMimeType = "audio/wav",
            audioDurationMs = 123_000
        )

        val json = ReleaseManifestBuilder.build(release, listOf(track))
        assertTrue(json.contains("\"format\": \"KOPRU_STAGING_MANIFEST_V1\""))
        assertTrue(json.contains("Köprü \\\"Gece\\\""))
        assertTrue(json.contains("Satır\\\\nİçi"))
        assertTrue(json.contains("\"audioMimeType\": \"audio/wav\""))
        assertTrue(json.contains("\"path\": \"artwork/cover.jpg\""))
        assertTrue(json.contains("\"audioPath\": \"audio/01_Sat_r_n_i.wav\""))
        assertTrue(!json.contains("content://"))
        assertTrue(json.contains("\"artworkWidth\": 3000") || json.contains("\"width\": 3000"))
    }
}
