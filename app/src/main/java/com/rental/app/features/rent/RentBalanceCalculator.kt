package com.rental.app.features.rent

import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
import java.time.LocalDate

/**
 * Pure rent balance calculation shared by the rent screen and unit tests.
 * A reversed payment remains in history but is excluded from the collected balance.
 */
object RentBalanceCalculator {
    fun summarize(
        records: List<RentRecordDto>,
        payments: List<PaymentDto>,
        reversals: List<PaymentReversalDto>,
        today: LocalDate = LocalDate.now()
    ): List<RentRecordSummary> {
        val reversedPaymentIds = reversals.mapTo(mutableSetOf()) { it.paymentId }
        return records.map { record ->
            val paid = payments.asSequence()
                .filter { it.rentRecordId == record.id && it.id !in reversedPaymentIds }
                .sumOf { it.amount }
            val outstanding = (record.rentDue - paid).coerceAtLeast(0.0)
            val overdue = outstanding > 0.009 && record.dueDate < today.toString()
            val status = when {
                outstanding <= 0.009 -> "Paid"
                paid > 0.009 && overdue -> "Partially paid · Overdue"
                paid > 0.009 -> "Partially paid"
                overdue -> "Overdue"
                else -> "Unpaid"
            }
            RentRecordSummary(record, paid, outstanding, status)
        }
    }
}
