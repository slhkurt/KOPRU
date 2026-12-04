package com.kopru.app.domain

import com.kopru.app.data.settings.ArtistSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class Ern432MessageHeaderBuilderTest {
    @Test fun createsHeaderWithDistinctMessageAndThreadIds() {
        val settings = ArtistSettings(
            ddexSenderDpid = "PADPIDA1234567",
            ddexRecipientDpid = "PADPIDA7654321",
            ddexLanguageAndScriptCode = "tr"
        )
        val result = Ern432MessageHeaderBuilder.build(
            settings,
            Instant.parse("2026-12-04T12:00:00Z")
        )

        assertNotEquals(result.threadId, result.messageId)
        assertTrue(result.xml.contains("<MessageThreadId>${result.threadId}</MessageThreadId>"))
        assertTrue(result.xml.contains("<MessageId>${result.messageId}</MessageId>"))
        assertTrue(result.xml.contains("<PartyId>PADPIDA1234567</PartyId>"))
        assertTrue(result.xml.contains("<PartyId>PADPIDA7654321</PartyId>"))
        assertTrue(result.xml.contains("<MessageCreatedDateTime>2026-12-04T12:00:00Z</MessageCreatedDateTime>"))
    }

    @Test fun rejectsInvalidSenderAndRecipientIds() {
        val invalidSender = ArtistSettings(
            ddexSenderDpid = "NOT_A_DPID",
            ddexRecipientDpid = "PADPIDA7654321"
        )
        val sameParty = ArtistSettings(
            ddexSenderDpid = "PADPIDA1234567",
            ddexRecipientDpid = "PADPIDA1234567"
        )

        runCatching { Ern432MessageHeaderBuilder.build(invalidSender) }
            .onSuccess { throw AssertionError("Invalid sender must be rejected") }
        runCatching { Ern432MessageHeaderBuilder.build(sameParty) }
            .onSuccess { throw AssertionError("Same sender and recipient must be rejected") }
    }
}
