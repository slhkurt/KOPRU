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
 * Serializes a core audio NewReleaseMessage from explicit release metadata.
 * This is a draft serializer, not an XSD/AVS/profile validator.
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
        releaseType: String = release.ddexReleaseType.orEmpty(),
        createdAt: Instant = Instant.now()
    ): Ern432NewReleaseMessage {
        val sender = settings.ddexSenderDpid.trim().uppercase()
        val recipient = settings.ddexRecipientDpid.trim().uppercase()
        require(Ern432PreflightValidator.isValidDpid(sender)) { "Gönderen DPID geçersiz." }
        require(Ern432PreflightValidator.isValidDpid(recipient)) { "Alıcı DPID geçersiz." }
        require(sender != recipient) { "Gönderen ve alıcı DPID aynı olamaz." }
        require(Ern432PreflightValidator.isValidLanguageAndScriptCode(settings.ddexLanguageAndScriptCode)) {
            "Mesaj dili geçersiz."
        }
        require(releaseType in RELEASE_TYPES) {
            "ERN ReleaseType seçilmelidir: ${RELEASE_TYPES.joinToString()}."
        }
        require(release.title.isNotBlank() && release.primaryArtist.isNotBlank()) {
            "Yayın adı ve sanatçı zorunludur."
        }
        require(release.labelName.isNotBlank()) { "ReleaseLabelReference için label adı zorunludur." }
        require(release.genre.isNotBlank()) { "DisplayGenre için tür bilgisi zorunludur." }
        val upc = Gs1CodeValidator.requireValid(release.upc.orEmpty())

        val ordered = tracks.sortedBy { it.trackNumber }
        require(ordered.size in 1..6) { "Yayın 1–6 parça içermelidir." }
        require(ordered.all { it.releaseId == release.id }) { "Başka bir yayına ait parça bulundu." }
        require(ordered.map { it.id }.distinct().size == ordered.size) { "Aynı parça kaydı birden fazla kez eşlenemez." }
        require(ordered.all { it.title.isNotBlank() && it.primaryArtist.isNotBlank() }) {
            "Her parçanın adı ve sanatçısı zorunludur."
        }
        require(ordered.map { it.trackNumber } == (1..ordered.size).toList()) {
            "Parça numaraları kesintisiz ve 1'den başlamalıdır."
        }
        require(ordered.all { !it.audioUri.isNullOrBlank() && it.audioDurationMs != null && it.audioDurationMs > 0 }) {
            "Her parçanın ses dosyası ve süresi bulunmalıdır."
        }
        val normalizedIsrcs = ordered.associate { track ->
            track.id to (TrackMetadataValidator.normalizeIsrc(track.isrc.orEmpty())
                ?: error("Her parçaya geçerli ISRC girilmelidir."))
        }

        val messageId = UUID.randomUUID().toString()
        val threadId = UUID.randomUUID().toString()
        val lang = xml(settings.ddexLanguageAndScriptCode)
        val artistNames = (listOf(release.primaryArtist) + ordered.map { it.primaryArtist })
            .map { it.trim() }.distinct()
        val artistPartyRefs = artistNames.mapIndexed { index, name ->
            name to "P_ARTIST_${index + 1}"
        }.toMap()
        val timestamp = DateTimeFormatter.ISO_INSTANT.format(createdAt)
        val date = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC)
            .format(Instant.ofEpochMilli(release.releaseDateEpoch))

        val xml = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            appendLine("<ern:NewReleaseMessage xmlns:ern=\"$NAMESPACE\" xmlns=\"$NAMESPACE\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"")
            appendLine("  AvsVersionId=\"$AVS_VERSION_ID\" LanguageAndScriptCode=\"$lang\"")
            appendLine("  xsi:schemaLocation=\"$NAMESPACE $SCHEMA_LOCATION\">")
            appendLine("  <MessageHeader>")
            appendLine("    <MessageThreadId>$threadId</MessageThreadId>")
            appendLine("    <MessageId>$messageId</MessageId>")
            appendLine("    <MessageSender><PartyId>$sender</PartyId></MessageSender>")
            appendLine("    <MessageRecipient><PartyId>$recipient</PartyId></MessageRecipient>")
            appendLine("    <MessageCreatedDateTime>$timestamp</MessageCreatedDateTime>")
            appendLine("  </MessageHeader>")
            appendLine("  <PartyList>")
            artistNames.forEach { name ->
                val partyRef = artistPartyRefs.getValue(name)
                appendLine("    <Party><PartyReference>$partyRef</PartyReference><PartyName><FullName>${xml(name)}</FullName></PartyName></Party>")
            }
            appendLine("    <Party><PartyReference>P_LABEL</PartyReference><PartyName><FullName>${xml(release.labelName)}</FullName></PartyName></Party>")
            appendLine("  </PartyList>")
            appendLine("  <ResourceList>")
            ordered.forEach { track ->
                val resourceRef = "A_TRACK_${track.trackNumber}"
                val artistRef = artistPartyRefs.getValue(track.primaryArtist.trim())
                appendLine("    <SoundRecording>")
                appendLine("      <ResourceReference>$resourceRef</ResourceReference>")
                appendLine("      <Type>MusicalWorkSoundRecording</Type>")
                appendLine("      <SoundRecordingEdition>")
                appendLine("        <ResourceId><ISRC>${normalizedIsrcs.getValue(track.id)}</ISRC></ResourceId>")
                appendLine("      </SoundRecordingEdition>")
                appendLine("      <DisplayTitleText>${xml(track.title)}</DisplayTitleText>")
                appendLine("      <DisplayTitle><TitleText>${xml(track.title)}</TitleText></DisplayTitle>")
                appendLine("      <DisplayArtistName>${xml(track.primaryArtist)}</DisplayArtistName>")
                appendLine("      <DisplayArtist SequenceNumber=\"1\"><ArtistPartyReference>$artistRef</ArtistPartyReference><DisplayArtistRole>MainArtist</DisplayArtistRole></DisplayArtist>")
                appendLine("      <Duration>${isoDuration(track.audioDurationMs!!)}</Duration>")
                appendLine("    </SoundRecording>")
            }
            appendLine("  </ResourceList>")
            appendLine("  <ReleaseList>")
            appendLine("    <Release IsMainRelease=\"true\">")
            appendLine("      <ReleaseReference>R_RELEASE</ReleaseReference>")
            appendLine("      <ReleaseType>$releaseType</ReleaseType>")
            appendLine("      <ReleaseId><ICPN>$upc</ICPN></ReleaseId>")
            appendLine("      <DisplayTitleText>${xml(release.title)}</DisplayTitleText>")
            appendLine("      <DisplayTitle><TitleText>${xml(release.title)}</TitleText></DisplayTitle>")
            appendLine("      <DisplayArtistName>${xml(release.primaryArtist)}</DisplayArtistName>")
            appendLine("      <DisplayArtist SequenceNumber=\"1\"><ArtistPartyReference>${artistPartyRefs.getValue(release.primaryArtist.trim())}</ArtistPartyReference><DisplayArtistRole>MainArtist</DisplayArtistRole></DisplayArtist>")
            appendLine("      <ReleaseLabelReference IsDefault=\"true\">P_LABEL</ReleaseLabelReference>")
            if (release.phonogramCopyright.isNotBlank()) {
                appendLine("      <PLine><PLineText>${xml(release.phonogramCopyright)}</PLineText></PLine>")
            }
            if (release.copyright.isNotBlank()) {
                appendLine("      <CLine><CLineText>${xml(release.copyright)}</CLineText></CLine>")
            }
            val totalDuration = ordered.sumOf { it.audioDurationMs!! }
            appendLine("      <Duration>${isoDuration(totalDuration)}</Duration>")
            appendLine("      <DisplayGenre><GenreText>${xml(release.genre)}</GenreText></DisplayGenre>")
            appendLine("      <ReleaseDate>$date</ReleaseDate>")
            appendLine("      <ResourceGroup>")
            appendLine("        <SequenceNumber>1</SequenceNumber>")
            ordered.forEach { track ->
                appendLine("        <ResourceGroupContentItem><SequenceNumber>${track.trackNumber}</SequenceNumber><ReleaseResourceReference>A_TRACK_${track.trackNumber}</ReleaseResourceReference></ResourceGroupContentItem>")
            }
            appendLine("      </ResourceGroup>")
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
                else -> {
                    require(ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                        "XML 1.0 içinde geçersiz kontrol karakteri bulundu."
                    }
                    append(ch)
                }
            }
        }
    }
}
