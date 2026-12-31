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


    @Test
    fun authenticationFailuresShowSafeMessagesWithoutBackendDetails() {
        val message = AuthErrorMessage.forFailure(
            IllegalStateException("raw database response with sensitive detail"),
            signingUp = false
        )
        assertTrue(message.contains("Sign-in failed"))
        assertFalse(message.contains("raw database response"))
    }

    @Test
    fun networkAuthenticationFailureOffersRetryGuidance() {
        val message = AuthErrorMessage.forFailure(
            java.io.IOException("socket details"),
            signingUp = false
        )
        assertTrue(message.contains("Connection problem"))
        assertTrue(message.contains("try again"))
        assertFalse(message.contains("socket details"))
    }
}
