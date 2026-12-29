package com.rental.app.data.repository
import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
interface RentRepository {
 suspend fun getRentRecords(month: String): List<RentRecordDto>
 suspend fun getPayments(): List<PaymentDto>
 suspend fun getReversals(): List<PaymentReversalDto>
 suspend fun generateMonthlyRentRecords(month: String): Int
 suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto
 suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto
}
