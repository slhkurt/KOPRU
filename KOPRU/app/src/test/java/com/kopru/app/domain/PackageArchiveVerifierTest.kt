package com.kopru.app.domain

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageArchiveVerifierTest {
    @Test fun verifiesArchivedBytesAgainstExpectedSizeAndDigest() {
        val bytes = "KOPRU test audio".toByteArray()
        val digest = sha256(bytes)
        val archive = createArchive("audio/01.wav", bytes)
        try {
            PackageArchiveVerifier.verify(
                archive,
                listOf(PackageAssetDigest("audio/01.wav", bytes.size.toLong(), digest))
            )
        } finally {
            archive.delete()
        }
    }

    @Test fun rejectsTamperedContentAndWrongSize() {
        val archive = createArchive("audio/01.wav", "tampered".toByteArray())
        try {
            assertTrue(runCatching {
                PackageArchiveVerifier.verify(
                    archive,
                    listOf(PackageAssetDigest("audio/01.wav", 8, "a".repeat(64)))
                )
            }.isFailure)
            assertTrue(runCatching {
                PackageArchiveVerifier.verify(
                    archive,
                    listOf(PackageAssetDigest("audio/01.wav", 99, sha256("tampered".toByteArray())))
                )
            }.isFailure)
        } finally {
            archive.delete()
        }
    }

    @Test fun rejectsMissingAndDuplicateExpectedEntries() {
        val archive = createArchive("other/file.bin", byteArrayOf(1))
        try {
            assertTrue(runCatching {
                PackageArchiveVerifier.verify(
                    archive, listOf(PackageAssetDigest("audio/missing.wav", 1, "a".repeat(64)))
                )
            }.isFailure)
            val duplicateExpected = listOf(
                PackageAssetDigest("other/file.bin", 1, sha256(byteArrayOf(1))),
                PackageAssetDigest("other/file.bin", 1, sha256(byteArrayOf(1)))
            )
            assertTrue(runCatching {
                PackageArchiveVerifier.verify(archive, duplicateExpected)
            }.isFailure)
        } finally {
            archive.delete()
        }
    }

    private fun createArchive(path: String, bytes: ByteArray): File =
        File.createTempFile("kopru-verify-", ".zip").also { file ->
            ZipOutputStream(file.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
        }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            "%02x".format(it.toInt() and 0xff)
        }
}
