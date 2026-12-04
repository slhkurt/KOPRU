package com.kopru.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageIntegrityManifestBuilderTest {
    private val digestA = "a".repeat(64)
    private val digestB = "b".repeat(64)

    @Test fun sortsAssetsAndRecordsExactPathSizeAndSha256() {
        val json = PackageIntegrityManifestBuilder.build(
            listOf(
                PackageAssetDigest("audio/02_song.wav", 2048, digestB),
                PackageAssetDigest("artwork/cover.jpg", 512, digestA)
            )
        )

        assertTrue(json.contains("\"format\": \"KOPRU_PACKAGE_INTEGRITY_V1\""))
        assertTrue(json.contains("\"algorithm\": \"SHA-256\""))
        assertTrue(json.indexOf("artwork/cover.jpg") < json.indexOf("audio/02_song.wav"))
        assertTrue(json.contains("\"sizeBytes\": 512"))
        assertTrue(json.contains("\"sha256\": \"$digestA\""))
    }

    @Test fun rejectsDuplicateAndUnsafePaths() {
        val duplicate = listOf(
            PackageAssetDigest("audio/01.wav", 1, digestA),
            PackageAssetDigest("audio/01.wav", 2, digestB)
        )
        assertTrue(runCatching { PackageIntegrityManifestBuilder.build(duplicate) }.isFailure)
        assertTrue(runCatching {
            PackageIntegrityManifestBuilder.build(
                listOf(PackageAssetDigest("../secret.wav", 1, digestA))
            )
        }.isFailure)
    }

    @Test fun rejectsEmptyAssetsAndMalformedDigests() {
        assertTrue(runCatching {
            PackageIntegrityManifestBuilder.build(listOf(PackageAssetDigest("audio/a.wav", 0, digestA)))
        }.isFailure)
        assertTrue(runCatching {
            PackageIntegrityManifestBuilder.build(listOf(PackageAssetDigest("audio/a.wav", 1, "xyz")))
        }.isFailure)
        assertEquals(64, digestA.length)
    }
}
