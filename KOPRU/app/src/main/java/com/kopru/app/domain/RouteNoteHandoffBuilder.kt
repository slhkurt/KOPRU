package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.settings.ArtistSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds RouteNote-oriented handoff documents. These documents help a user enter
 * metadata and inspect files; they do not upload or submit a release to RouteNote.
 */
object RouteNoteHandoffBuilder {
    fun buildMetadataCsv(
        release: ReleaseBatchEntity,
        tracks: List<TrackItemEntity>,
        profile: ArtistSettings = ArtistSettings()
    ): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(release.releaseDateEpoch))
        val headers = listOf(
            "release_title", "release_artist", "contact_email", "label", "p_line", "c_line", "genre",
            "language", "release_date", "upc", "explicit", "ai_disclosure",
            "track_number", "track_title", "track_version", "track_artist", "featuring_artists",
            "composer", "lyricist", "producer", "isrc", "audio_file"
        )
        val rows = tracks.sortedBy { it.trackNumber }.map { track ->
            listOf(
                release.title, release.primaryArtist.ifBlank { profile.artistName }, profile.contactEmail,
                release.labelName.ifBlank { profile.labelName },
                release.phonogramCopyright.ifBlank { profile.phonogramCopyright },
                release.copyright.ifBlank { profile.copyright }, release.genre,
                release.language, date, release.upc.orEmpty(), release.isExplicit.toString(),
                release.aiDisclosure,
                track.trackNumber.toString(), track.title, track.version,
                track.primaryArtist.ifBlank { profile.artistName }, track.featuringArtists,
                track.composers.ifBlank { profile.defaultComposer },
                track.lyricists.ifBlank { profile.defaultLyricist },
                track.producers, track.isrc.orEmpty(), ReleaseManifestBuilder.audioEntryPath(track)
            )
        }
        return (listOf(headers) + rows).joinToString("\n") { row ->
            row.joinToString(",") { csv(it) }
        } + "\n"
    }

    fun buildUploadChecklist(release: ReleaseBatchEntity, tracks: List<TrackItemEntity>): String {
        val lines = mutableListOf(
            "KÖPRÜ → RouteNote yükleme kontrol listesi",
            "",
            "Bu arşiv RouteNote'a otomatik gönderilmemiştir. RouteNote hesabınızda her parçayı ve kapağı seçip yükleyin; metadata.csv yalnızca giriş kolaylığı sağlar.",
            "",
            "1) RouteNote hesabınızda yeni yayın oluşturun.",
            "2) Yayın künyesini metadata.csv dosyasından girin; besteci ve söz yazarı kredilerini her parça için doğrulayın.",
            "3) audio/ klasöründeki parçaları yükleyin ve parça sırasını kontrol edin.",
            "4) artwork/ klasöründeki kapağı yükleyin.",
            "5) AI kullanıldıysa AI beyanını ve izin verilen mağazaları RouteNote'un güncel politikasına göre kontrol edin.",
            "6) Mağazaları, bölgeleri ve yayın tarihini seçin.",
            "7) RouteNote sözleşmesini kendiniz inceleyip onaylayın ve dağıtım planını seçerek moderasyona gönderin.",
            "",
            "RouteNote teknik koşulları ve mağaza kısıtları değişebilir; gönderim öncesi güncel yönergeleri kontrol edin.",
            "",
            "KÖPRÜ'nün kayıtlı teknik metadata denetimi:"
        )
        tracks.sortedBy { it.trackNumber }.forEach { track ->
            val audioStatus = when {
                track.audioMimeType !in setOf("audio/mpeg", "audio/mp3", "audio/flac", "audio/x-flac") ->
                    "FORMAT KONTROLÜ GEREKLİ (" + (track.audioMimeType ?: "bilinmiyor") + ")"
                track.sampleRateHz != null && track.sampleRateHz != 44100 -> "DÜZELT (" + track.sampleRateHz + " Hz)"
                track.channelCount != null && track.channelCount != 2 -> "DÜZELT (" + track.channelCount + " kanal)"
                track.bitrateBps != null && track.audioMimeType in setOf("audio/mpeg", "audio/mp3") && track.bitrateBps < 320000 ->
                    "DÜZELT (" + track.bitrateBps + " bps)"
                track.sampleRateHz == null || track.channelCount == null ||
                    (track.audioMimeType in setOf("audio/mpeg", "audio/mp3") && track.bitrateBps == null) ->
                    "DOSYA ÖZELLİKLERİNİ ROUTENOTE'TA DOĞRULAYIN"
                else -> "KAYITLI METADATA UYGUN"
            }
            lines += "- " + track.trackNumber + ". " + track.title + ": " + audioStatus
        }
        val artworkStatus = when {
            release.artworkMimeType != "image/jpeg" -> "JPG DEĞİL; JPG olarak dışa aktarın"
            release.artworkWidth != 3000 || release.artworkHeight != 3000 -> "3000×3000 değil; yeniden boyutlandırın"
            (release.artworkSizeBytes ?: Long.MAX_VALUE) >= 25L * 1024 * 1024 -> "25 MB sınırını aşıyor veya boyut bilinmiyor"
            else -> "Kayıtlı metadata uygun; RGB ve görsel içerik yönergesini ayrıca kontrol edin"
        }
        lines += "- Kapak: " + artworkStatus
        lines += ""
        lines += "Besteci/söz yazarı varsayılanları KÖPRÜ profilinden gelir; her parçadaki gerçek katkıya göre düzeltilmelidir."
        lines += "Bu rapor RouteNote kabulünü, hak sahipliğini veya DSP teslimatını garanti etmez."
        return lines.joinToString("\n") + "\n"
    }

    private fun csv(value: String): String =
        "\"" + value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""
}