package com.kopru.app.domain

import com.kopru.app.data.settings.ArtistSettings
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.UUID

data class Ern432MessageHeader(
    val threadId: String,
    val messageId: String,
    val createdDateTime: String,
    val xml: String
)

/**
 * Builds only the ERN 4.3.2 MessageHeader composite.
 * This is an XML fragment, not a complete NewReleaseMessage.
 */
object Ern432MessageHeaderBuilder {
    fun build(settings: ArtistSettings, now: Instant = Instant.now()): Ern432MessageHeader {
        val sender = settings.ddexSenderDpid.trim().uppercase()
        val recipient = settings.ddexRecipientDpid.trim().uppercase()
        require(Ern432PreflightValidator.isValidDpid(sender)) { "Gönderen DPID geçersiz." }
        require(Ern432PreflightValidator.isValidDpid(recipient)) { "Alıcı DPID geçersiz." }
        require(sender != recipient) { "Gönderen ve alıcı DPID aynı olamaz." }

        val threadId = UUID.randomUUID().toString()
        val messageId = UUID.randomUUID().toString()
        val created = DateTimeFormatter.ISO_INSTANT.format(now)

        val xml = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            appendLine("<MessageHeader>")
            appendLine("  <MessageThreadId>${escape(threadId)}</MessageThreadId>")
            appendLine("  <MessageId>${escape(messageId)}</MessageId>")
            appendLine("  <MessageSender>")
            appendLine("    <PartyId>${escape(sender)}</PartyId>")
            appendLine("  </MessageSender>")
            appendLine("  <MessageRecipient>")
            appendLine("    <PartyId>${escape(recipient)}</PartyId>")
            appendLine("  </MessageRecipient>")
            appendLine("  <MessageCreatedDateTime>${escape(created)}</MessageCreatedDateTime>")
            appendLine("</MessageHeader>")
        }
        return Ern432MessageHeader(threadId, messageId, created, xml)
    }

    private fun escape(value: String): String = buildString {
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
