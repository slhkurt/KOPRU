package com.kopru.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReleaseInputValidatorTest {
    @Test
    fun parsesCommaAndNewlineSeparatedTrackNames() {
        assertEquals(
            listOf("Birinci", "İkinci", "Üçüncü"),
            ReleaseInputValidator.parseTrackTitles("Birinci, İkinci\nÜçüncü")
        )
    }

    @Test
    fun rejectsEmptyTrackList() {
        assertThrows(IllegalArgumentException::class.java) {
            ReleaseInputValidator.parseTrackTitles(" , \n ")
        }
    }

    @Test
    fun rejectsMoreThanSixTracks() {
        assertThrows(IllegalArgumentException::class.java) {
            ReleaseInputValidator.parseTrackTitles("1,2,3,4,5,6,7")
        }
    }

    @Test
    fun rejectsDuplicateTrackNamesIgnoringCase() {
        assertThrows(IllegalArgumentException::class.java) {
            ReleaseInputValidator.parseTrackTitles("Nakarat,nakarat")
        }
    }
}
