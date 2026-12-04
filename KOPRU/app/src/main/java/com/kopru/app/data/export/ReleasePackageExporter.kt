package com.kopru.app.data.export

import android.content.ContentResolver
import android.net.Uri
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.domain.Ern432ReleaseMappingPlanBuilder
import com.kopru.app.domain.PackageArchiveVerifier
import com.kopru.app.domain.PackageAssetDigest
import com.kopru.app.domain.PackageIntegrityManifestBuilder
import com.kopru.app.domain.ReleaseManifestBuilder
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReleasePackageExporter {
    private data class StagedAsset(
        val file: File,
        val path: String,
        val sizeBytes: Long,
        val sha256: String
    )

    fun export(
        resolver: ContentResolver,
        destination: Uri,
        cacheDirectory: File,
        release: ReleaseBatchEntity,
        tracks: List<TrackItemEntity>,
        ernXml: String? = null
    ) {
        require(tracks.size in 1..6) { "Arşiv 1–6 parça içermelidir." }
        require(!release.artworkUri.isNullOrBlank()) { "Arşivden önce kapak görseli ekleyin." }
        require(tracks.all { !it.audioUri.isNullOrBlank() }) { "Tüm parçalara ses dosyası eklenmelidir." }
        require(tracks.all { it.audioDurationMs != null && it.audioDurationMs > 0 }) {
            "Tüm parçaların ses süresi okunmuş olmalıdır."
        }
        val artworkPath = ReleaseManifestBuilder.artworkEntryPath(release)
            ?: error("Kapak JPEG veya PNG olmalıdır.")
        require(cacheDirectory.exists() || cacheDirectory.mkdirs()) {
            "Geçici dışa aktarma klasörü oluşturulamadı."
        }
        val stagingDirectory = File(cacheDirectory, "kopru-export-${UUID.randomUUID()}")
        check(stagingDirectory.mkdirs()) { "Geçici paket klasörü oluşturulamadı." }

        try {
            val stagedAssets = mutableListOf<StagedAsset>()
            stagedAssets += stageAsset(
                resolver, Uri.parse(release.artworkUri), artworkPath,
                20L * 1024 * 1024, stagingDirectory
            )
            tracks.sortedBy { it.trackNumber }.forEach { track ->
                val audioUri = track.audioUri ?: error("${track.trackNumber}. parçanın ses dosyası eksik.")
                stagedAssets += stageAsset(
                    resolver, Uri.parse(audioUri), ReleaseManifestBuilder.audioEntryPath(track),
                    500L * 1024 * 1024, stagingDirectory
                )
            }

            val zipFile = File(stagingDirectory, "release-package.zip")
            ZipOutputStream(FileOutputStream(zipFile).buffered()).use { zip ->
                zip.putText("manifest/README.txt", if (ernXml == null) {
                    "KOPRU yerel hazırlık arşividir. DDEX XML taslağı eklenmemiştir. DSP teslimatı veya XSD doğrulaması yapılmamıştır.\n"
                } else {
                    "KOPRU yerel hazırlık arşividir. metadata/ern-4.3.2.xml temel NewReleaseMessage taslağıdır; XSD/AVS/profile/Schematron doğrulaması veya DSP teslimatı yapılmamıştır.\n"
                })
                zip.putText("manifest/release.json",
                    ReleaseManifestBuilder.build(release, tracks))
                zip.putText("manifest/ern-mapping-plan.json",
                    Ern432ReleaseMappingPlanBuilder.build(release, tracks).json)
                if (ernXml != null) zip.putText("metadata/ern-4.3.2.xml", ernXml)

                stagedAssets.forEach { asset ->
                    zip.putNextEntry(ZipEntry(asset.path))
                    asset.file.inputStream().buffered().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                val assetDigests = stagedAssets.map {
                    PackageAssetDigest(it.path, it.sizeBytes, it.sha256)
                }
                val integrityJson = PackageIntegrityManifestBuilder.build(assetDigests)
                zip.putText("manifest/package-integrity.json", integrityJson)
                zip.finish()
            }

            // Re-open the completed ZIP and hash its actual entries. Do not trust only the
            // hashes calculated while staging the source files.
            PackageArchiveVerifier.verify(
                zipFile,
                stagedAssets.map { PackageAssetDigest(it.path, it.sizeBytes, it.sha256) }
            )

            // Do not open/truncate the user's destination until all source files and the ZIP
            // have been read and built successfully. This prevents source/metadata failures
            // from leaving a partial archive at the selected destination.
            val output = resolver.openOutputStream(destination, "wt")
                ?: error("Hedef arşiv dosyası oluşturulamadı.")
            output.use { target ->
                zipFile.inputStream().buffered().use { it.copyTo(target) }
                target.flush()
            }
        } finally {
            stagingDirectory.deleteRecursively()
        }
    }

    private fun stageAsset(
        resolver: ContentResolver,
        uri: Uri,
        entryName: String,
        maxBytes: Long,
        stagingDirectory: File
    ): StagedAsset {
        val stagedFile = File.createTempFile("asset-", ".bin", stagingDirectory)
        val digest = MessageDigest.getInstance("SHA-256")
        var totalBytes = 0L
        try {
            val input = resolver.openInputStream(uri) ?: error("Dosya okunamadı: $entryName")
            input.buffered().use { source ->
                FileOutputStream(stagedFile).buffered().use { target ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        totalBytes += read
                        require(totalBytes <= maxBytes) {
                            "Dosya boyut sınırını aşıyor: $entryName"
                        }
                        digest.update(buffer, 0, read)
                        target.write(buffer, 0, read)
                    }
                }
            }
            require(totalBytes > 0) { "Dosya boş: $entryName" }
            val hash = digest.digest().joinToString("") { byte ->
                "%02x".format(byte.toInt() and 0xff)
            }
            return StagedAsset(stagedFile, entryName, totalBytes, hash)
        } catch (error: Exception) {
            stagedFile.delete()
            throw error
        }
    }

    private fun ZipOutputStream.putText(path: String, value: String) {
        putNextEntry(ZipEntry(path))
        write(value.toByteArray(Charsets.UTF_8))
        closeEntry()
    }
}
