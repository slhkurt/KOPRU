package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.settings.ArtistSettings
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

data class Ern432NewReleaseMessage(
    val messageId: String,
    val messageThreadId: String,
    val xml: String
)

/**
 * Serializes the core audio NewReleaseMessage structure from explicit, user-entered metadata.
 * It does not select a DSP profile or create DealList terms, and is not an XSD/AVS validator.
 */
object Ern432NewReleaseMessageBuilder {
    const val NAMESPACE = "http://ddex.net/xml/ern/432"
    const val SCHEMA_LOCATION = "http://ddex.net/xml/ern/432/release-notification.xsd"
    const val AVS_VERSION_ID = "6"
    val RELEASE_TYPES = setOf("Single", "EP", "Album", "SingleResourceRelease")

    fun build(
        release: ReleaseBatchEntity,
        tracks: List<TrackItemEntity>,
        settings: ArtistSettings,
        releaseType: String,
        createdAt: Instant = Instant.now()
    ): Ern432NewReleaseMessage {
        require(Ern432PreflightValidator.isValidDpid(settings.ddexSenderDpid)) { "Gönderen DPID geçersiz." }
        require(Ern432PreflightValidator.isValidDpid(settings.ddexRecipientDpid)) { "Alıcı DPID geçersiz." }
        require(!settings.ddexSenderDpid.equals(settings.ddexRecipientDpid, ignoreCase = true)) {
            "Gönderen ve alıcı DPID aynı olamaz."
        }
        require(Ern432PreflightValidator.isValidLanguageAndScriptCode(settings.ddexLanguageAndScriptCode)) {
            "Mesaj dili geçersiz."
        }
        require(releaseType in RELEASE_TYPES) { "ERN 4.3.2 ReleaseType seçilmelidir: ${RELEASE_TYPES.joinToString()}." }
        require(release.title.isNotBlank() && release.primaryArtist.isNotBlank()) {
            "Yayın adı ve sanatçı zorunludur."
        }
        require(release.labelName.isNotBlank()) { "DDEX ReleaseLabelReference için label adı zorunludur." }
        require(release.genre.isNotBlank()) { "DDEX DisplayGenre için tür bilgisi zorunludur." }
        val upc = release.upc?.trim().orEmpty()
        require(upc.isNotBlank()) { "DDEX ReleaseId için UPC/EAN zorunludur." }
        require(Gs1CodeValidator.isValid(upc)) { "UPC/EAN doğrulaması başarısız." }

        val ordered = tracks.sortedBy { it.trackNumber }
        require(ordered.size in 1..6) { "Yayın 1–6 parça içermelidir." }
        require(ordered.all { it.releaseId == release.id }) { "Başka bir yayına ait parça bulundu." }
        require(ordered.map { it.trackNumber } == (1..ordered.size).toList()) {
            "Parça numaraları kesintisiz ve 1'den başlamalıdır."
        }
        require(ordered.all { !it.audioUri.isNullOrBlank() && it.audioDurationMs != null && it.audioDurationMs > 0 }) {
            "Her parçanın ses dosyası ve süresi bulunmalıdır."
        }
        require(ordered.all { runCatching { TrackMetadataValidator.normalizeIsrc(it.isrc.orEmpty()) }.getOrNull() != null }) {
            "Her parçaya geçerli ISRC girilmelidir."
        }

        val messageId = UUID.randomUUID().toString()
        val threadId = UUID.randomUUID().toString()
        val lang = xml(settings.ddexLanguageAndScriptCode)
        val artist = xml(release.primaryArtist)
        val label = xml(release.labelName)
        val title = xml(release.title)
        val genre = xml(release.genre)
        val timestamp = DateTimeFormatter.ISO_INSTANT.format(createdAt)
        val artistNames = (listOf(release.primaryArtist) + ordered.map { it.primaryArtist })\n            .map { it.trim() }.distinct()\n        val artistPartyRefs = artistNames.mapIndexed { index, name -> name to "P_ARTIST_${index + 1}" }.toMap()\n        val date = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC)
            .format(Instant.ofEpochMilli(release.releaseDateEpoch))

        val xml = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            appendLine("<ern:NewReleaseMessage xmlns:ern=\"$NAMESPACE\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"")
            appendLine("  AvsVersionId=\"$AVS_VERSION_ID\" LanguageAndScriptCode=\"$lang\"")
            appendLine("  xsi:schemaLocation=\"$NAMESPACE $SCHEMA_LOCATION\">")
            appendLine("  <MessageHeader>")
            appendLine("    <MessageThreadId>$threadId</MessageThreadId>")
            appendLine("    <MessageId>$messageId</MessageId>")
            appendLine("    <MessageSender><PartyId>${xml(settings.ddexSenderDpid.trim().uppercase())}</PartyId></MessageSender>")
            appendLine("    <MessageRecipient><PartyId>${xml(settings.ddexRecipientDpid.trim().uppercase())}</PartyId></MessageRecipient>")
            appendLine("    <MessageCreatedDateTime>$timestamp</MessageCreatedDateTime>")
            appendLine("  </MessageHeader>")
            appendLine("  <PartyList>")
            artistNames.forEach { name ->\n                val partyRef = artistPartyRefs.getValue(name)\n                appendLine("    <Party><PartyReference>$partyRef</PartyReference><PartyName><FullName>${xml(name)}</FullName></PartyName></Party>")\n            }
            appendLine("    <Party><PartyReference>P_LABEL</PartyReference><PartyName><FullName>$label</FullName></PartyName></Party>")
            appendLine("  </PartyList>")
            appendLine("  <ResourceList>")
            ordered.forEach { track ->
                val ref = "A_TRACK_${track.trackNumber}"
                appendLine("    <SoundRecording>")
                appendLine("      <ResourceReference>$ref</ResourceReference>")
                appendLine("      <Type>MusicalWorkSoundRecording</Type>")
                appendLine("      <SoundRecordingEdition>")
                appendLine("        <ResourceId><ISRC>${xml(track.isrc!!.trim().uppercase())}</ISRC></ResourceId>")
                appendLine("      </SoundRecordingEdition>")
                appendLine("      <DisplayTitleText>${xml(track.title)}</DisplayTitleText>")
                appendLine("      <DisplayTitle><TitleText>${xml(track.title)}</TitleText></DisplayTitle>")
                appendLine("      <DisplayArtistName>${xml(track.primaryArtist)}</DisplayArtistName>")
                appendLine("      <DisplayArtist SequenceNumber=\"1\"><ArtistPartyReference>P_ARTIST</ArtistPartyReference><DisplayArtistRole>MainArtist</DisplayArtistRole></DisplayArtist>")
                appendLine("      <Duration>${isoDuration(track.audioDurationMs!!)}</Duration>")
                appendLine("    </SoundRecording>")
            }
            appendLine("  </ResourceList>")
            appendLine("  <ReleaseList>")
            appendLine("    <Release IsMainRelease=\"true\">")
            appendLine("      <ReleaseReference>R_RELEASE</ReleaseReference>")
            appendLine("      <ReleaseType>$releaseType</ReleaseType>")
            appendLine("      <ReleaseId><ICPN>$upc</ICPN></ReleaseId>")
            appendLine("      <DisplayTitleText>$title</DisplayTitleText>")
            appendLine("      <DisplayTitle><TitleText>$title</TitleText></DisplayTitle>")
            appendLine("      <DisplayArtistName>$artist</DisplayArtistName>")
            appendLine("      <DisplayArtist SequenceNumber=\"1\"><ArtistPartyReference>P_ARTIST</ArtistPartyReference><DisplayArtistRole>MainArtist</DisplayArtistRole></DisplayArtist>")
            appendLine("      <ReleaseLabelReference IsDefault=\"true\">P_LABEL</ReleaseLabelReference>")
            appendLine("      <DisplayGenre><GenreText>$genre</GenreText></DisplayGenre>")
            appendLine("      <ReleaseDate>$date</ReleaseDate>")
            ordered.forEach { appendLine("      <ReleaseResourceReference>A_TRACK_${it.trackNumber}</ReleaseResourceReference>") }
            if (release.phonogramCopyright.isNotBlank()) {
                appendLine("      <PLine><PLineText>${xml(release.phonogramCopyright)}</PLineText></PLine>")
            }
            if (release.copyright.isNotBlank()) {
                appendLine("      <CLine><CLineText>${xml(release.copyright)}</CLineText></CLine>")
            }
            appendLine("    </Release>")
            appendLine("  </ReleaseList>")
            appendLine("</ern:NewReleaseMessage>")
        }

        return Ern432NewReleaseMessage(messageId, threadId, xml)
    }

    private fun isoDuration(durationMs: Long): String {
        val totalSeconds = durationMs / 1000
        val millis = durationMs % 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val secondsText = if (millis == 0L) seconds.toString()
            else seconds.toString() + "." + millis.toString().padStart(3, '0').trimEnd('0')
        return buildString {
            append("PT")
            if (hours > 0) append(hours).append('H')
            if (minutes > 0) append(minutes).append('M')
            if (seconds > 0 || millis > 0 || (hours == 0L && minutes == 0L)) append(secondsText).append('S')
        }
    }

    private fun xml(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
