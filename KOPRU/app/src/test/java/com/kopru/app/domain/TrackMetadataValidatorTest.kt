package com.kopru.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class TrackMetadataValidatorTest {
    @Test fun normalizesIsrc() {
        assertEquals("TRABC2400001", TrackMetadataValidator.normalizeIsrc("tr-abc-24-00001"))
    }
    @Test fun blankIsrcBecomesNull() {
        assertNull(TrackMetadataValidator.normalizeIsrc("  "))
    }
    @Test fun rejectsInvalidIsrc() {
        assertThrows(IllegalArgumentException::class.java) {
            TrackMetadataValidator.normalizeIsrc("INVALID")
        }
    }
    @Test fun trimsTrackTitle() {
        assertEquals("Yeni Parça", TrackMetadataValidator.requireTrackTitle(" Yeni Parça "))
    }
}
