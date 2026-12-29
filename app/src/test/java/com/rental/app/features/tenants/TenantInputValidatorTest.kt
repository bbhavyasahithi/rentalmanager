package com.rental.app.features.tenants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TenantInputValidatorTest {

    @Test
    fun trimsRequiredAndOptionalFields() {
        val result = TenantInputValidator.validate(
            TenantFormValues(
                fullName = "  Ananya Rao  ",
                phone = " +91 98765-43210 ",
                email = " ananya@example.com ",
                alternateContact = "  Parent: 9876543210 ",
                notes = "  Pays by bank transfer  "
            )
        )

        assertTrue(result.isValid)
        assertEquals("Ananya Rao", result.values.fullName)
        assertEquals("+919876543210", result.values.phone)
        assertEquals("ananya@example.com", result.values.email)
        assertEquals("Parent: 9876543210", result.values.alternateContact)
        assertEquals("Pays by bank transfer", result.values.notes)
    }

    @Test
    fun rejectsBlankNameAndMissingOrShortPhone() {
        listOf("", "   ").forEach { name ->
            val result = TenantInputValidator.validate(TenantFormValues(name, ""))
            assertFalse(result.isValid)
            assertTrue(result.errors.containsKey("fullName"))
            assertTrue(result.errors.containsKey("phone"))
        }
        assertFalse(TenantInputValidator.validate(TenantFormValues("A", "1234567")).isValid)
    }

    @Test
    fun acceptsInternationalPhoneFormatsAfterNormalization() {
        val values = listOf("+1 (415) 555-2671", "+91-98765-43210", "00442079460018")
        values.forEach { phone ->
            val result = TenantInputValidator.validate(TenantFormValues("Tenant", phone))
            assertTrue("Expected valid phone: $phone", result.isValid)
        }
    }

    @Test
    fun rejectsInvalidOptionalEmailButAllowsBlankEmail() {
        assertFalse(TenantInputValidator.validate(TenantFormValues("Tenant", "9876543210", "wrong-email")).isValid)
        assertTrue(TenantInputValidator.validate(TenantFormValues("Tenant", "9876543210", "   ")).isValid)
    }

    @Test
    fun preservesOptionalFieldsAsEmptyWhenNotProvided() {
        val result = TenantInputValidator.validate(TenantFormValues("Tenant", "9876543210"))
        assertTrue(result.isValid)
        assertEquals("", result.values.email)
        assertEquals("", result.values.alternateContact)
        assertEquals("", result.values.notes)
    }
}
