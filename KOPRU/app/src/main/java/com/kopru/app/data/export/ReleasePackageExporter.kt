package com.kopru.app.data.export

import android.content.ContentResolver
import android.net.Uri
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.domain.ReleaseManifestBuilder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReleasePackageExporter {
    fun export(
        resolver: ContentResolver,
        destination: Uri,
        release: ReleaseBatchEntity,
        tracks: List<TrackItemEntity>
    ) {
        require(tracks.size in 1..6) { "Arşiv 1–6 parça içermelidir." }
        require(!release.artworkUri.isNullOrBlank()) { "Arşivden önce kapak görseli ekleyin." }
        require(tracks.all { !it.audioUri.isNullOrBlank() }) { "Tüm parçalara ses dosyası eklenmelidir." }
        require(tracks.all { it.audioDurationMs != null && it.audioDurationMs > 0 }) { "Tüm parçaların ses süresi okunmuş olmalıdır." }
        val output = resolver.openOutputStream(destination, "wt")
            ?: error("Hedef arşiv dosyası oluşturulamadı.")
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest/README.txt"))
            zip.write("KOPRU yerel hazırlık arşividir. Bu dosya DDEX ERN mesajı değildir; DSP teslimatı veya XSD doğrulaması yapılmamıştır.\\n".toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("manifest/release.json"))
            zip.write(ReleaseManifestBuilder.build(release, tracks).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            release.artworkUri?.let { artworkUri ->
                val mime = release.artworkMimeType ?: error("Kapak MIME bilgisi eksik.")
                val extension = when (mime) {
                    "image/jpeg" -> "jpg"
                    "image/png" -> "png"
                    else -> error("Desteklenmeyen kapak biçimi: $mime")
                }
                addContent(zip, resolver, Uri.parse(artworkUri), "artwork/cover.$extension")
            }

            tracks.sortedBy { it.trackNumber }.forEach { track ->
                val audioUri = track.audioUri ?: error("${track.trackNumber}. parçanın ses dosyası eksik.")
                val extension = audioExtension(track.audioMimeType)
                val safeTitle = track.title
                    .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                    .trim('_')
                    .take(60)
                    .ifBlank { "track" }
                val name = "audio/${track.trackNumber.toString().padStart(2, '0')}_$safeTitle.$extension"
                addContent(zip, resolver, Uri.parse(audioUri), name)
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

    private fun audioExtension(mime: String?): String = when (mime?.lowercase()) {
        "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
        "audio/flac", "audio/x-flac" -> "flac"
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/aac", "audio/aacp" -> "aac"
        "audio/ogg", "application/ogg" -> "ogg"
        "audio/mp4", "audio/x-m4a" -> "m4a"
        else -> error("Ses dosyası MIME türü tanınmıyor: $mime")
    }
}
