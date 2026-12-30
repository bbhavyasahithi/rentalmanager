package com.rental.app.features.deposits

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecurityDepositValidatorTest {
    private val today = LocalDate.parse("2026-12-30")

    @Test fun acceptsDepositReceivedWithoutReason() {
        assertNull(SecurityDepositValidator.validate("received", "15000.00", "2026-12-01", "", 0.0, today))
    }

    @Test fun acceptsDeductionWithinBalanceWithReason() {
        assertNull(SecurityDepositValidator.validate("deduction", "2500", "2026-12-02", "Wall repair", 15000.0, today))
    }

    @Test fun rejectsDeductionWithoutReason() {
        assertEquals("A reason is required.", SecurityDepositValidator.validate("deduction", "100", "2026-12-02", " ", 15000.0, today))
    }

    @Test fun rejectsRefundAboveBalance() {
        assertEquals("Amount exceeds the available deposit balance.", SecurityDepositValidator.validate("refund", "15001", "2026-12-02", "Final refund", 15000.0, today))
    }

    @Test fun rejectsInvalidAmountPrecision() {
        assertEquals("Amount can have at most two decimal places.", SecurityDepositValidator.validate("received", "100.001", "2026-12-02", "", 0.0, today))
    }

    @Test fun rejectsFutureDate() {
        assertEquals("Date cannot be in the future.", SecurityDepositValidator.validate("received", "100", "2027-01-01", "", 0.0, today))
    }

    @Test fun rejectsUnknownType() {
        assertEquals("Choose a deposit transaction type.", SecurityDepositValidator.validate("chargeback", "100", "2026-12-02", "", 0.0, today))
    }
}
