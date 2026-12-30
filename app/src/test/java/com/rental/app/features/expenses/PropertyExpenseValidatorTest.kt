package com.rental.app.features.expenses

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PropertyExpenseValidatorTest {
    private val today = LocalDate.parse("2026-12-30")

    @Test fun acceptsValidExpense() {
        assertNull(PropertyExpenseValidator.validate("maintenance", "Lift service", "2500.50", "2026-12-01", today))
    }

    @Test fun rejectsUnknownCategory() {
        assertEquals("Choose a valid expense category.", PropertyExpenseValidator.validate("rent", "Rent", "1000", "2026-12-01", today))
    }

    @Test fun rejectsBlankDescription() {
        assertEquals("Enter an expense description.", PropertyExpenseValidator.validate("other", " ", "100", "2026-12-01", today))
    }

    @Test fun rejectsInvalidAmount() {
        assertEquals("Enter a valid amount.", PropertyExpenseValidator.validate("other", "Repair", "abc", "2026-12-01", today))
    }

    @Test fun rejectsNonPositiveAmount() {
        assertEquals("Amount must be greater than zero.", PropertyExpenseValidator.validate("other", "Repair", "0", "2026-12-01", today))
    }

    @Test fun rejectsMoreThanTwoDecimalPlaces() {
        assertEquals("Amount can have at most two decimal places.", PropertyExpenseValidator.validate("other", "Repair", "10.001", "2026-12-01", today))
    }

    @Test fun rejectsInvalidDate() {
        assertEquals("Enter a valid date (YYYY-MM-DD).", PropertyExpenseValidator.validate("other", "Repair", "10", "01-12-2026", today))
    }

    @Test fun rejectsFutureDate() {
        assertEquals("Expense date cannot be in the future.", PropertyExpenseValidator.validate("other", "Repair", "10", "2027-01-01", today))
    }
}
