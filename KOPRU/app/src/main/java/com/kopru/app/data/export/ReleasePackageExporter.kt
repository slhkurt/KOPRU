package com.kopru.app.data.export

import android.content.ContentResolver
import android.net.Uri
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.domain.Ern432ReleaseMappingPlanBuilder
import com.kopru.app.domain.ReleaseManifestBuilder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReleasePackageExporter {
    fun export(
        resolver: ContentResolver,
        destination: Uri,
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
        val output = resolver.openOutputStream(destination, "wt")
            ?: error("Hedef arşiv dosyası oluşturulamadı.")
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest/README.txt"))
            val readme = if (ernXml == null) {
                "KOPRU yerel hazırlık arşividir. DDEX XML taslağı eklenmemiştir. DSP teslimatı veya XSD doğrulaması yapılmamıştır.\n"
            } else {
                "KOPRU yerel hazırlık arşividir. metadata/ern-4.3.2.xml temel NewReleaseMessage taslağıdır; XSD/AVS/profile/Schematron doğrulaması veya DSP teslimatı yapılmamıştır.\n"
            }
            zip.write(readme.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("manifest/release.json"))
            zip.write(ReleaseManifestBuilder.build(release, tracks).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("manifest/ern-mapping-plan.json"))
            zip.write(Ern432ReleaseMappingPlanBuilder.build(release, tracks).json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            if (ernXml != null) {
                zip.putNextEntry(ZipEntry("metadata/ern-4.3.2.xml"))
                zip.write(ernXml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            addContent(zip, resolver, Uri.parse(release.artworkUri), artworkPath)
            tracks.sortedBy { it.trackNumber }.forEach { track ->
                val audioUri = track.audioUri ?: error("${track.trackNumber}. parçanın ses dosyası eksik.")
                addContent(zip, resolver, Uri.parse(audioUri), ReleaseManifestBuilder.audioEntryPath(track))
            }
            zip.finish()
        }
    }

    private fun addContent(zip: ZipOutputStream, resolver: ContentResolver, uri: Uri, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        resolver.openInputStream(uri)?.use { input -> input.copyTo(zip) }
            ?: error("Dosya okunamadı: $entryName")
        zip.closeEntry()
    }
}
