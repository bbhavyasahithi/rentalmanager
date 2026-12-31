package com.rental.app.features.rent

import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
import com.rental.app.time.BusinessClock
import java.math.BigDecimal
import java.math.RoundingMode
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
        today: LocalDate = BusinessClock.today()
    ): List<RentRecordSummary> {
        val reversedPaymentIds = reversals.mapTo(mutableSetOf()) { it.paymentId }
        return records.map { record ->
            val paidAmount = payments.asSequence()
                .filter { it.rentRecordId == record.id && it.id !in reversedPaymentIds }
                .fold(BigDecimal.ZERO) { total, payment ->
                    total.add(BigDecimal.valueOf(payment.amount))
                }.setScale(2, RoundingMode.HALF_UP)
            val rentDue = BigDecimal.valueOf(record.totalDue).setScale(2, RoundingMode.HALF_UP)
            val outstandingAmount = rentDue.subtract(paidAmount).max(BigDecimal.ZERO)
            val paid = paidAmount.toDouble()
            val outstanding = outstandingAmount.toDouble()
            val hasOutstanding = outstandingAmount.signum() > 0
            val hasPaid = paidAmount.signum() > 0
            val overdue = hasOutstanding && record.dueDate < today.toString()
            val status = when {
                !hasOutstanding -> "Paid"
                hasPaid && overdue -> "Partially paid · Overdue"
                hasPaid -> "Partially paid"
                overdue -> "Overdue"
                else -> "Unpaid"
            }
            RentRecordSummary(record, paid, outstanding, status)
        }
    }
}
