package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds provider-neutral distribution handoff documents.
 * It does not upload or submit a release to any DSP or distributor.
 */
object DistributionHandoffBuilder {
    fun buildMetadataCsv(release: ReleaseBatchEntity, tracks: List<TrackItemEntity>): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(release.releaseDateEpoch))
        val headers = listOf(
            "release_title", "release_artist", "label", "p_line", "c_line", "genre",
            "language", "release_date", "upc", "explicit", "track_number",
            "track_title", "track_artist", "isrc", "audio_file"
        )
        val rows = tracks.sortedBy { it.trackNumber }.map { track ->
            listOf(
                release.title, release.primaryArtist, release.labelName,
                release.phonogramCopyright, release.copyright, release.genre,
                release.language, date, release.upc.orEmpty(), release.isExplicit.toString(),
                track.trackNumber.toString(), track.title, track.primaryArtist,
                track.isrc.orEmpty(), ReleaseManifestBuilder.audioEntryPath(track)
            )
        }
        return (listOf(headers) + rows).joinToString("\n") { row ->
            row.joinToString(",") { csv(it) }
        } + "\n"
    }

    fun buildDeliveryChecklist(release: ReleaseBatchEntity, tracks: List<TrackItemEntity>): String {
        val lines = mutableListOf(
            "KÖPRÜ — KİŞİSEL DAĞITIM PAKETİ",
            "",
            "Bu arşiv herhangi bir müzik mağazasına veya dağıtım sağlayıcısına otomatik gönderilmemiştir.",
            "Gerçek teslimat için yetkili dağıtım sağlayıcısının hesabı, sözleşmesi ve teknik bağlantısı gerekir.",
            "",
            "YAYIN BİLGİLERİ",
            "- Yayın: ${release.title}",
            "- Sanatçı: ${release.primaryArtist}",
            "- UPC/EAN: ${release.upc ?: "Henüz atanmadı"}",
            "- Parça sayısı: ${tracks.size}",
            "",
            "TESLİMAT ÖNCESİ KONTROLLER",
            "- Sağlayıcının güncel ses formatı, örnekleme hızı, bit derinliği ve kanal şartlarını doğrulayın.",
            "- Kapak ölçüsü, dosya türü, renk profili ve görsel içerik şartlarını doğrulayın.",
            "- ISRC/UPC kodlarının doğruluğunu ve kullanım hakkını kontrol edin.",
            "- Yayın tarihi, mağaza/bölge seçimi, ℗/© ve eser sahipliği bilgilerini kontrol edin.",
            "- Sağlayıcı sözleşmesini ve hak sahipliği beyanlarını kendiniz inceleyip onaylayın.",
            "",
            "KAYITLI SES TEKNİK BİLGİLERİ"
        )
        tracks.sortedBy { it.trackNumber }.forEach { track ->
            val audioStatus = when {
                track.audioMimeType !in setOf("audio/mpeg", "audio/mp3", "audio/flac", "audio/x-flac", "audio/wav", "audio/x-wav") ->
                    "FORMATI SAĞLAYICIYLA DOĞRULAYIN (" + (track.audioMimeType ?: "bilinmiyor") + ")"
                track.sampleRateHz == null || track.channelCount == null -> "TEKNİK METADATA EKSİK; KAYNAK DOSYAYI DOĞRULAYIN"
                else -> "KAYITLI: ${track.audioMimeType}, ${track.sampleRateHz} Hz, ${track.channelCount} kanal" +
                    (track.bitrateBps?.let { ", $it bps" } ?: "")
            }
            lines += "- ${track.trackNumber}. ${track.title}: $audioStatus"
        }
        val artworkStatus = when {
            release.artworkMimeType !in setOf("image/jpeg", "image/png") -> "KAPAK FORMATINI DOĞRULAYIN"
            release.artworkWidth == null || release.artworkHeight == null -> "KAPAK ÖLÇÜSÜ BİLİNMİYOR"
            release.artworkWidth != release.artworkHeight -> "KAPAK KARE DEĞİL"
            else -> "KAYITLI: ${release.artworkMimeType}, ${release.artworkWidth}×${release.artworkHeight}px"
        }
        lines += "- Kapak: $artworkStatus"
        lines += ""
        lines += "Bu rapor codec içeriğini, ses kalitesini, renk profilini, hak sahipliğini, DDEX uygunluğunu veya mağaza kabulünü garanti etmez."
        return lines.joinToString("\n") + "\n"
    }

    private fun csv(value: String): String =
        "\"" + value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""
}
