package com.kopru.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AudioMimeValidatorTest {
    @Test fun acceptsMp3AndFlacAndNormalizesMime() {
        assertEquals("audio/mpeg", AudioMimeValidator.requireSupported(" AUDIO/MPEG "))
        assertEquals("audio/flac", AudioMimeValidator.requireSupported("audio/flac"))
        assertEquals("audio/x-flac", AudioMimeValidator.requireSupported("audio/x-flac; codecs=flac"))
    }
    @Test fun rejectsWavBecauseRouteNoteInputIsMp3OrFlac() {
        assertThrows(IllegalArgumentException::class.java) {
            AudioMimeValidator.requireSupported("audio/wav")
        }
    }
    @Test fun rejectsVideoMime() {
        assertThrows(IllegalArgumentException::class.java) {
            AudioMimeValidator.requireSupported("video/mp4")
        }
    }
    @Test fun rejectsMissingMime() {
        assertThrows(IllegalArgumentException::class.java) {
            AudioMimeValidator.requireSupported(null)
        }
    }
}
