package com.genoma.blokora.game.account

import org.junit.Assert.assertEquals
import org.junit.Test

class UserProfileTest {

    @Test
    fun `initials use the first and last names`() {
        assertEquals("AR", profile(name = "Asha Rao").initials)
        assertEquals("AK", profile(name = "anil kumar sharma-khan").initials)
    }

    @Test
    fun `a single name gives one initial`() {
        assertEquals("M", profile(name = "Madhu").initials)
    }

    @Test
    fun `no name falls back to the email`() {
        assertEquals("Z", profile(name = " ", email = "zoe@example.com").initials)
        assertEquals("zoe", profile(name = "", email = "zoe@example.com").firstName)
    }

    @Test
    fun `first name is the first word`() {
        assertEquals("Asha", profile(name = "  Asha Rao").firstName)
    }
}
