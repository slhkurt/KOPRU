package com.kopru.app.domain

import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.settings.ArtistSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Ern432PreflightValidatorTest {
    @Test fun acceptsDdexPartyIdentifierSyntax() {
        assertTrue(Ern432PreflightValidator.isValidDpid("PADPIDA1234567"))
        assertTrue(Ern432PreflightValidator.isValidDpid("padpidaAbC123"))
        assertFalse(Ern432PreflightValidator.isValidDpid("PADPID123"))
        assertFalse(Ern432PreflightValidator.isValidDpid("PADPIDA"))
        assertFalse(Ern432PreflightValidator.isValidDpid("PADPIDA12 34"))
    }

    @Test fun acceptsBcp47LanguageTags() {
        assertTrue(Ern432PreflightValidator.isValidLanguageAndScriptCode("en"))
        assertTrue(Ern432PreflightValidator.isValidLanguageAndScriptCode("tr"))
        assertTrue(Ern432PreflightValidator.isValidLanguageAndScriptCode("zh-Hant-TW"))
        assertFalse(Ern432PreflightValidator.isValidLanguageAndScriptCode("english"))
        assertFalse(Ern432PreflightValidator.isValidLanguageAndScriptCode(""))
    }

    @Test fun blocksMissingOrSameSenderAndRecipientIdentity() {
        val report = Ern432PreflightValidator.validate(
            ReleaseBatchEntity(title = "Release", primaryArtist = "NOKTASIZ", releaseDateEpoch = 1L),
            emptyList(),
            ArtistSettings(
                ddexSenderDpid = "PADPIDA1234567",
                ddexRecipientDpid = "PADPIDA1234567",
                ddexLanguageAndScriptCode = "en"
            )
        )
        assertTrue(report.issues.any { it.code == "ern.parties.same" })
        assertTrue(report.blockerCount > 0)
        assertFalse(report.canCreateMessageDraft)
    }

    @Test fun declaresCurrentErn432SchemaConstants() {
        assertTrue(Ern432PreflightValidator.NAMESPACE.endsWith("/432"))
        assertTrue(Ern432PreflightValidator.SCHEMA_LOCATION.endsWith("/release-notification.xsd"))
        assertTrue(Ern432PreflightValidator.AVS_VERSION_ID == "4")
    }
}
