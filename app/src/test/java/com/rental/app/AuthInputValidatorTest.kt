package com.rental.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthInputValidatorTest {
    @Test
    fun rejectsBlankAndMalformedEmailAddresses() {
        listOf("", "   ", "not-an-email", "person@", "@example.com", "person@example").forEach {
            assertFalse("Expected invalid email: $it", AuthInputValidator.isValidEmail(it))
        }
    }

    @Test
    fun acceptsReasonableEmailAddressAndTrimsWhitespace() {
        assertTrue(AuthInputValidator.isValidEmail("landlord@example.com"))
        assertTrue(AuthInputValidator.isValidEmail(" landlord@example.co.in "))
    }

    @Test
    fun requiresPasswordOfAtLeastEightCharacters() {
        assertFalse(AuthInputValidator.isValidPassword(""))
        assertFalse(AuthInputValidator.isValidPassword("short7"))
        assertTrue(AuthInputValidator.isValidPassword("safePass8"))
    }
}
