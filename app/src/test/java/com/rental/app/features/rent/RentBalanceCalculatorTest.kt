package com.rental.app.features.rent

import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RentBalanceCalculatorTest {
    private fun record(due: Double = 1000.0, utilityDue: Double = 0.0, dueDate: String = "2026-04-05") =
        RentRecordDto("rent-1", "tenancy-1", "2026-04-01", "2026-04-01", "2026-04-30", due, utilityDue, dueDate)

    private fun payment(id: String, amount: Double) =
        PaymentDto(id, "rent-1", amount, "2026-04-03", "UPI", null)

    @Test fun unpaidRecordHasFullOutstandingBalance() {
        val result = RentBalanceCalculator.summarize(listOf(record()), emptyList(), emptyList(), LocalDate.parse("2026-04-04")).single()
        assertEquals(0.0, result.paid, 0.001)
        assertEquals(1000.0, result.outstanding, 0.001)
        assertEquals("Unpaid", result.status)
    }

    @Test fun partialPaymentsAreAddedAndRemainPartiallyPaid() {
        val result = RentBalanceCalculator.summarize(
            listOf(record()), listOf(payment("p1", 250.0), payment("p2", 300.0)),
            emptyList(), LocalDate.parse("2026-04-04")
        ).single()
        assertEquals(550.0, result.paid, 0.001)
        assertEquals(450.0, result.outstanding, 0.001)
        assertEquals("Partially paid", result.status)
    }

    @Test fun fullyPaidRecordHasZeroOutstanding() {
        val result = RentBalanceCalculator.summarize(
            listOf(record()), listOf(payment("p1", 1000.0)),
            emptyList(), LocalDate.parse("2026-04-04")
        ).single()
        assertEquals(0.0, result.outstanding, 0.001)
        assertEquals("Paid", result.status)
    }

    @Test fun reversedPaymentIsExcludedFromPaidBalance() {
        val result = RentBalanceCalculator.summarize(
            listOf(record()), listOf(payment("p1", 1000.0)),
            listOf(PaymentReversalDto("rev-1", "p1", "Wrong account")), LocalDate.parse("2026-04-04")
        ).single()
        assertEquals(0.0, result.paid, 0.001)
        assertEquals(1000.0, result.outstanding, 0.001)
        assertEquals("Unpaid", result.status)
    }

    @Test
    fun decimalPartialPaymentsUseExactCentArithmetic() {
        val result = RentBalanceCalculator.summarize(
            listOf(record(due = 0.30)),
            listOf(payment("p1", 0.10), payment("p2", 0.20)),
            emptyList(),
            LocalDate.parse("2026-04-04")
        ).single()

        assertEquals(0.30, result.paid, 0.000001)
        assertEquals(0.0, result.outstanding, 0.000001)
        assertEquals("Paid", result.status)
    }

    @Test fun utilityChargesAreIncludedInOutstandingBalance() {
        val result = RentBalanceCalculator.summarize(
            listOf(record(due = 1000.0, utilityDue = 300.0)),
            listOf(payment("p1", 1000.0)), emptyList(), LocalDate.parse("2026-04-04")
        ).single()
        assertEquals(1000.0, result.paid, 0.001)
        assertEquals(300.0, result.outstanding, 0.001)
        assertEquals("Partially paid", result.status)
    }

    @Test fun reversingPaymentRestoresCombinedRentAndUtilityBalance() {
        val result = RentBalanceCalculator.summarize(
            listOf(record(due = 1000.0, utilityDue = 300.0)),
            listOf(payment("p1", 1300.0)),
            listOf(PaymentReversalDto("rev-1", "p1", "Reversed")),
            LocalDate.parse("2026-04-04")
        ).single()
        assertEquals(0.0, result.paid, 0.001)
        assertEquals(1300.0, result.outstanding, 0.001)
        assertEquals("Unpaid", result.status)
    }

    @Test fun overdueStatusDependsOnRemainingBalanceAndDueDate() {
        val result = RentBalanceCalculator.summarize(
            listOf(record()), listOf(payment("p1", 200.0)),
            emptyList(), LocalDate.parse("2026-04-06")
        ).single()
        assertEquals(800.0, result.outstanding, 0.001)
        assertEquals("Partially paid · Overdue", result.status)
    }

    @Test fun fullyPaidRecordIsNotOverdue() {
        val result = RentBalanceCalculator.summarize(
            listOf(record()), listOf(payment("p1", 1000.0)),
            emptyList(), LocalDate.parse("2026-04-20")
        ).single()
        assertEquals("Paid", result.status)
    }

    @Test fun paymentsForOtherRentRecordsDoNotAffectBalance() {
        val unrelated = PaymentDto("p2", "rent-other", 900.0, "2026-04-03", null, null)
        val result = RentBalanceCalculator.summarize(
            listOf(record()), listOf(unrelated), emptyList(), LocalDate.parse("2026-04-04")
        ).single()
        assertEquals(0.0, result.paid, 0.001)
        assertEquals(1000.0, result.outstanding, 0.001)
    }
}
