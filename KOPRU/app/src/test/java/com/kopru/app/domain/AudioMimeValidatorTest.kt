package com.kopru.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AudioMimeValidatorTest {
    @Test fun acceptsWavAndNormalizesMime() {
        assertEquals("audio/wav", AudioMimeValidator.requireSupported(" AUDIO/WAV "))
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
