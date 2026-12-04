package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.settings.ArtistSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.Instant
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

class Ern432NewReleaseMessageBuilderTest {
    private val settings = ArtistSettings(
        ddexSenderDpid = "PADPIDA1234567",
        ddexRecipientDpid = "PADPIDA7654321",
        ddexLanguageAndScriptCode = "tr"
    )

    @Test fun serializesCoreNewReleaseMessageWithLinkedPartyAndResourceReferences() {
        val release = ReleaseBatchEntity(
            title = "Gece & Yol",
            primaryArtist = "NOKTASIZ",
            releaseDateEpoch = 1_800_000_000_000,
            upc = "123456789012",
            labelName = "NOKTASIZ Records",
            phonogramCopyright = "2026 NOKTASIZ",
            copyright = "2026 NOKTASIZ",
            genre = "Electronic",
            ddexReleaseType = "Single"
        )
        val tracks = listOf(
            TrackItemEntity(
                releaseId = release.id,
                trackNumber = 1,
                title = "Yol <Gece>",
                primaryArtist = "NOKTASIZ",
                isrc = "TRABC2600001",
                audioUri = "content://audio/1",
                audioMimeType = "audio/wav",
                audioDurationMs = 183_450
            )
        )

        val result = Ern432NewReleaseMessageBuilder.build(
            release, tracks, settings,
            createdAt = Instant.parse("2026-12-04T10:00:00Z")
        )

        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD", "")
            setAttribute("http://javax.xml.XMLConstants/property/accessExternalSchema", "")
        }
        val document = factory.newDocumentBuilder().parse(InputSource(StringReader(result.xml)))
        assertEquals(Ern432NewReleaseMessageBuilder.NAMESPACE, document.documentElement.namespaceURI)
        assertEquals("NewReleaseMessage", document.documentElement.localName)
        assertNotNull(document.getElementsByTagNameNS(Ern432NewReleaseMessageBuilder.NAMESPACE, "MessageHeader").item(0))
        assertNotNull(document.getElementsByTagNameNS(Ern432NewReleaseMessageBuilder.NAMESPACE, "PartyList").item(0))
        assertNotNull(document.getElementsByTagNameNS(Ern432NewReleaseMessageBuilder.NAMESPACE, "ResourceList").item(0))
        assertNotNull(document.getElementsByTagNameNS(Ern432NewReleaseMessageBuilder.NAMESPACE, "ReleaseList").item(0))
        assertTrue(result.xml.contains("<ern:NewReleaseMessage"))
        assertTrue(result.xml.contains("AvsVersionId=\"6\""))
        assertTrue(result.xml.contains("<PartyReference>P_ARTIST_1</PartyReference>"))
        assertTrue(result.xml.contains("<ArtistPartyReference>P_ARTIST_1</ArtistPartyReference>"))
        assertTrue(result.xml.contains("<PartyReference>P_LABEL</PartyReference>"))
        assertTrue(result.xml.contains("<ResourceReference>A_TRACK_1</ResourceReference>"))
        assertTrue(result.xml.contains("<ResourceGroup>"))
        assertTrue(result.xml.contains("<ResourceGroupContentItem><SequenceNumber>1</SequenceNumber><ReleaseResourceReference>A_TRACK_1</ReleaseResourceReference></ResourceGroupContentItem>"))
        assertTrue(result.xml.contains("<ISRC>TRABC2600001</ISRC>"))
        assertTrue(result.xml.contains("<Duration>PT3M3.45S</Duration>"))
        assertTrue(result.xml.contains("Yol &lt;Gece&gt;"))
        assertTrue(result.xml.contains("<ReleaseType>Single</ReleaseType>"))
        assertTrue(!result.xml.contains("content://"))
    }

    @Test fun rejectsMissingReleaseTypeUpcIsrcAndAudio() {
        val release = ReleaseBatchEntity(
            title = "Tekli",
            primaryArtist = "NOKTASIZ",
            releaseDateEpoch = 1_800_000_000_000,
            labelName = "Label",
            genre = "Pop"
        )
        val missingData = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Parça",
            primaryArtist = "NOKTASIZ"
        )
        runCatching { Ern432NewReleaseMessageBuilder.build(release, listOf(missingData), settings) }
            .onSuccess { throw AssertionError("Incomplete metadata must be rejected") }
    }

    @Test fun usesDistinctPartyReferencesForDifferentTrackArtists() {
        val release = ReleaseBatchEntity(
            title = "Collab",
            primaryArtist = "Artist One",
            releaseDateEpoch = 1_800_000_000_000,
            upc = "123456789012",
            labelName = "Label",
            genre = "Pop",
            ddexReleaseType = "EP"
        )
        val track = TrackItemEntity(
            releaseId = release.id,
            trackNumber = 1,
            title = "Feature",
            primaryArtist = "Artist Two",
            isrc = "TRABC2600001",
            audioUri = "content://audio/1",
            audioMimeType = "audio/wav",
            audioDurationMs = 1000
        )

        val xml = Ern432NewReleaseMessageBuilder.build(release, listOf(track), settings).xml

        assertTrue(xml.contains("<PartyReference>P_ARTIST_1</PartyReference>"))
        assertTrue(xml.contains("<PartyReference>P_ARTIST_2</PartyReference>"))
        assertTrue(xml.contains("<ArtistPartyReference>P_ARTIST_2</ArtistPartyReference>"))
    }
}
