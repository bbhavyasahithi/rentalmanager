package com.rental.app.features.tenants

data class TenantFormValues(
    val fullName: String,
    val phone: String,
    val email: String = "",
    val alternateContact: String = "",
    val notes: String = ""
)

data class TenantValidationResult(
    val values: TenantFormValues,
    val errors: Map<String, String>
) {
    val isValid: Boolean get() = errors.isEmpty()
}

object TenantInputValidator {
    private val emailPattern = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun normalizePhone(input: String): String {
        val trimmed = input.trim()
        val hasLeadingPlus = trimmed.startsWith("+")
        val digits = trimmed.filter(Char::isDigit)
        return if (hasLeadingPlus) "+$digits" else digits
    }

    fun validate(input: TenantFormValues): TenantValidationResult {
        val name = input.fullName.trim()
        val phone = normalizePhone(input.phone)
        val email = input.email.trim()
        val alternate = input.alternateContact.trim()
        val notes = input.notes.trim()
        val errors = mutableMapOf<String, String>()

        if (name.isBlank()) {
            errors["fullName"] = "Enter the tenant's full name."
        }

        val phoneDigits = phone.count(Char::isDigit)
        if (phoneDigits !in 8..15 || phone.removePrefix("+").any { !it.isDigit() }) {
            errors["phone"] = "Enter a valid phone number with 8 to 15 digits."
        }

        if (email.isNotEmpty() && !email.matches(emailPattern)) {
            errors["email"] = "Enter a valid email address or leave this field blank."
        }

        return TenantValidationResult(
            values = TenantFormValues(
                fullName = name,
                phone = phone,
                email = email,
                alternateContact = alternate,
                notes = notes
            ),
            errors = errors
        )
    }
}
