package com.kopru.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Gs1CodeValidatorTest {
    @Test fun acceptsKnownValidCodes() {
        assertTrue(Gs1CodeValidator.isValid("4006381333931"))
        assertTrue(Gs1CodeValidator.isValid("036000291452"))
        assertTrue(Gs1CodeValidator.isValid("10012345000017"))
    }

    @Test fun rejectsWrongCheckDigitAndUnsupportedLength() {
        assertFalse(Gs1CodeValidator.isValid("4006381333932"))
        assertFalse(Gs1CodeValidator.isValid("12345"))
    }

    @Test fun normalizesWhitespace() {
        assertEquals("4006381333931", Gs1CodeValidator.requireValid(" 4006381333931 "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLetters() {
        Gs1CodeValidator.requireValid("40063813339A1")
    }
}
