package com.ofekpintok.bitecoach.feature.profile.api

import kotlin.test.Test
import kotlin.test.assertEquals

class UserSummaryTest {

    @Test
    fun `initials extracts up to 2 uppercase characters from name`() {
        val twoWords = UserSummary(id = "1", name = "Alex Rivera", email = "a@b.c")
        assertEquals("AR", twoWords.initials)

        val singleWord = UserSummary(id = "2", name = "ofek", email = "a@b.c")
        assertEquals("O", singleWord.initials)

        val threeWords = UserSummary(id = "3", name = "  Alex   Middle   Rivera ", email = "a@b.c")
        assertEquals("AM", threeWords.initials)

        val blank = UserSummary(id = "4", name = "   ", email = "a@b.c")
        assertEquals("?", blank.initials)
    }
}
