package com.rental.app.features.rent

import androidx.lifecycle.SavedStateHandle

import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
import com.rental.app.data.repository.RentRepository
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RentViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun slowerPreviousMonthLoadCannotReplaceNewerMonthRecords() = runTest(dispatcher) {
        val previousMonth = CompletableDeferred<List<RentRecordDto>>()
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String): List<RentRecordDto> =
                if (month == "2026-12-01") previousMonth.await() else listOf(record("rent-jan", "2027-01-01"))
            override suspend fun getPayments(): List<PaymentDto> = emptyList()
            override suspend fun getReversals(): List<PaymentReversalDto> = emptyList()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) =
                error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val viewModel = RentViewModel(repository)

        viewModel.load("2026-12-01")
        runCurrent()
        viewModel.load("2027-01-01")
        advanceUntilIdle()

        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })
        assertFalse(viewModel.state.value.loading)

        previousMonth.complete(listOf(record("rent-dec", "2026-12-01")))
        advanceUntilIdle()

        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })
    }


    @Test
    fun slowerRentGenerationCannotReplaceRecordsForNewlySelectedMonth() = runTest(dispatcher) {
        val generation = CompletableDeferred<Int>()
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String): List<RentRecordDto> =
                listOf(record(if (month == "2027-01-01") "rent-jan" else "rent-dec", month))
            override suspend fun getPayments(): List<PaymentDto> = emptyList()
            override suspend fun getReversals(): List<PaymentReversalDto> = emptyList()
            override suspend fun generateMonthlyRentRecords(month: String): Int = generation.await()
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) =
                error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val viewModel = RentViewModel(repository)

        viewModel.load("2026-12-01")
        advanceUntilIdle()
        viewModel.generate()
        runCurrent()
        viewModel.shiftMonth(1)
        advanceUntilIdle()

        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })

        generation.complete(1)
        advanceUntilIdle()

        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })
        assertFalse(viewModel.state.value.generating)
    }



    @Test
    fun generationRetryAfterUncertainResponseDoesNotDuplicateRentRecords() = runTest(dispatcher) {
        val persisted = mutableListOf(record("rent-jan", "2027-01-01"))
        var generationCalls = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = persisted.filter { it.billingMonth == month }
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String): Int {
                generationCalls += 1
                if (generationCalls == 1) error("Connection lost after database commit")
                return 0 // unique tenancy/month constraint makes the retry a no-op
            }
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val viewModel = RentViewModel(repository)
        viewModel.load("2027-01-01")
        advanceUntilIdle()

        viewModel.generate()
        advanceUntilIdle()
        assertEquals("Connection lost after database commit", viewModel.state.value.error)

        viewModel.generate()
        advanceUntilIdle()

        assertEquals(2, generationCalls)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })
        assertEquals("No new records were needed.", viewModel.state.value.message)
        assertFalse(viewModel.state.value.generating)
    }

    @Test
    fun successfulGenerationWithFailedRefreshIsReportedAsCompleted() = runTest(dispatcher) {
        var generationCalls = 0
        var reads = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String): List<RentRecordDto> {
                reads += 1
                if (reads == 1) return emptyList()
                error("Refresh unavailable")
            }
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String): Int {
                generationCalls += 1
                return 2
            }
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val viewModel = RentViewModel(repository)
        viewModel.load("2027-01-01")
        advanceUntilIdle()

        viewModel.generate()
        advanceUntilIdle()

        assertEquals(1, generationCalls)
        assertEquals("2 rent record(s) generated.", viewModel.state.value.message)
        assertEquals("Rent generation completed, but records could not be refreshed. Refresh this month; retrying generation is safe.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.generating)
    }

    @Test
    fun paymentRequestKeyIsRestoredFromSavedStateAfterViewModelRecreation() = runTest(dispatcher) {
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val first = RentViewModel(repository, SavedStateHandle())
        val key = first.paymentRequestKey("rent-1")
        val restored = RentViewModel(repository, SavedStateHandle(mapOf("pending_payment_key_rent-1" to key)))
        assertEquals(key, restored.paymentRequestKey("rent-1"))
    }

    @Test
    fun reversalIsNotStartedWhilePaymentSubmissionIsInFlight() = runTest(dispatcher) {
        val paymentRequest = CompletableDeferred<PaymentDto>()
        var reversalCalls = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto =
                paymentRequest.await()
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto {
                reversalCalls += 1
                error("Reversal should not start during payment submission")
            }
        }
        val viewModel = RentViewModel(repository)

        viewModel.recordPayment("rent-1", "100.00", LocalDate.now().toString(), "Cash", "", "request-1")
        runCurrent()
        viewModel.reversePayment("payment-1", "Incorrect entry")
        runCurrent()

        assertEquals(0, reversalCalls)
        assertEquals(true, viewModel.state.value.savingPayment)

        paymentRequest.complete(
            PaymentDto(
                id = "payment-1",
                rentRecordId = "rent-1",
                amount = 100.0,
                paymentDate = LocalDate.now().toString(),
                method = "Cash",
                reference = null,
            )
        )
        advanceUntilIdle()
        assertFalse(viewModel.state.value.savingPayment)
    }


    @Test
    fun paymentCompletionKeepsItsOriginalRecordContextAfterMonthNavigation() = runTest(dispatcher) {
        val paymentRequest = CompletableDeferred<PaymentDto>()
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String): List<RentRecordDto> =
                listOf(record(if (month == "2027-01-01") "rent-jan" else "rent-dec", month))
            override suspend fun getPayments(): List<PaymentDto> = emptyList()
            override suspend fun getReversals(): List<PaymentReversalDto> = emptyList()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto =
                paymentRequest.await()
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val viewModel = RentViewModel(repository)

        viewModel.load("2026-12-01")
        advanceUntilIdle()
        viewModel.recordPayment("rent-dec", "100.00", LocalDate.now().toString(), "Cash", "", "request-1")
        runCurrent()
        viewModel.shiftMonth(1)
        advanceUntilIdle()

        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals("rent-dec", viewModel.state.value.paymentMutationRecordId)

        paymentRequest.complete(
            PaymentDto(
                id = "payment-dec",
                rentRecordId = "rent-dec",
                amount = 100.0,
                paymentDate = LocalDate.now().toString(),
                method = "Cash",
                reference = null,
            )
        )
        advanceUntilIdle()

        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals("rent-dec", viewModel.state.value.paymentMutationRecordId)
        assertEquals("Payment recorded successfully.", viewModel.state.value.message)
        assertFalse(viewModel.state.value.savingPayment)
    }

    @Test
    fun olderMonthLoadCannotOverwriteReversalDataAfterMonthNavigation() = runTest(dispatcher) {
        val oldLoadReversals = CompletableDeferred<List<PaymentReversalDto>>()
        val reversal = PaymentReversalDto(id = "reversal-1", paymentId = "payment-1", reason = "Incorrect entry")
        var reversalReads = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String): List<RentRecordDto> =
                listOf(record(if (month == "2027-01-01") "rent-jan" else "rent-dec", month))
            override suspend fun getPayments(): List<PaymentDto> = emptyList()
            override suspend fun getReversals(): List<PaymentReversalDto> {
                reversalReads += 1
                return if (reversalReads == 1) oldLoadReversals.await() else listOf(reversal)
            }
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto = reversal
        }
        val viewModel = RentViewModel(repository)
        viewModel.load("2026-12-01")
        runCurrent()
        viewModel.reversePayment("payment-1", "Incorrect entry")
        runCurrent()
        viewModel.shiftMonth(1)
        advanceUntilIdle()
        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })
        assertEquals(true, viewModel.isReversed("payment-1"))
        oldLoadReversals.complete(emptyList())
        advanceUntilIdle()
        assertEquals("2027-01-01", viewModel.state.value.month)
        assertEquals(listOf("rent-jan"), viewModel.state.value.records.map { it.id })
        assertEquals(true, viewModel.isReversed("payment-1"))
    }
    @Test
    fun cancelledPaymentSubmissionClearsSavingStateAndReleasesMutationLock() = runTest(dispatcher) {
        val paymentRequest = CompletableDeferred<PaymentDto>()
        var reversalCalls = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto = paymentRequest.await()
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto {
                reversalCalls += 1
                return PaymentReversalDto(id = "reversal-1", paymentId = paymentId, reason = reason)
            }
        }
        val viewModel = RentViewModel(repository)
        viewModel.recordPayment("rent-1", "100.00", LocalDate.now().toString(), "Cash", "", "request-1")
        runCurrent()
        assertEquals(true, viewModel.state.value.savingPayment)
        paymentRequest.cancel()
        runCurrent()
        assertFalse(viewModel.state.value.savingPayment)
        viewModel.reversePayment("payment-1", "Incorrect entry")
        advanceUntilIdle()
        assertEquals(1, reversalCalls)
        assertFalse(viewModel.state.value.reversingPayment)
    }

    @Test
    fun cancelledReversalClearsReversingStateAndReleasesMutationLock() = runTest(dispatcher) {
        val reversalRequest = CompletableDeferred<PaymentReversalDto>()
        var paymentCalls = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto {
                paymentCalls += 1
                return PaymentDto(id = "payment-2", rentRecordId = rentRecordId, amount = amount, paymentDate = paymentDate, method = method, reference = reference)
            }
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto = reversalRequest.await()
        }
        val viewModel = RentViewModel(repository)
        viewModel.reversePayment("payment-1", "Incorrect entry")
        runCurrent()
        assertEquals(true, viewModel.state.value.reversingPayment)
        reversalRequest.cancel()
        runCurrent()
        assertFalse(viewModel.state.value.reversingPayment)
        viewModel.recordPayment("rent-1", "100.00", LocalDate.now().toString(), "Cash", "", "request-2")
        advanceUntilIdle()
        assertEquals(1, paymentCalls)
        assertFalse(viewModel.state.value.savingPayment)
    }
    @Test
    fun paymentFailureIsScopedToPaymentFormAndClearsOldSuccessMessage() = runTest(dispatcher) {
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto = error("Payment network failure")
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto = error("Not used")
        }
        val viewModel = RentViewModel(repository)
        viewModel.recordPayment("rent-1", "100.00", LocalDate.now().toString(), "Cash", "", "request-1")
        advanceUntilIdle()
        assertEquals("Payment network failure", viewModel.state.value.paymentError)
        assertEquals(null, viewModel.state.value.reversalError)
        assertEquals(null, viewModel.state.value.message)
        assertFalse(viewModel.state.value.savingPayment)
    }


    @Test
    fun uncertainPaymentRetryReusesSameIdempotencyKeyAfterFormReopen() = runTest(dispatcher) {
        val receivedKeys = mutableListOf<String>()
        val persistedPayments = mutableListOf<PaymentDto>()
        var paymentCalls = 0
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = persistedPayments.toList()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto {
                receivedKeys += idempotencyKey
                paymentCalls += 1
                if (paymentCalls == 1) error("Connection lost after request")
                val payment = PaymentDto(id = "payment-1", rentRecordId = rentRecordId, amount = amount, paymentDate = paymentDate, method = method, reference = reference)
                persistedPayments.add(payment)
                return payment
            }
            override suspend fun reversePayment(paymentId: String, reason: String) = error("Not used")
        }
        val viewModel = RentViewModel(repository)

        val firstKey = viewModel.paymentRequestKey("rent-1")
        viewModel.recordPayment("rent-1", "100.00", LocalDate.now().toString(), "Cash", "", firstKey)
        advanceUntilIdle()
        assertEquals("Connection lost after request", viewModel.state.value.paymentError)

        // Closing and reopening the form requests the same pending key.
        val retryKey = viewModel.paymentRequestKey("rent-1")
        assertEquals(firstKey, retryKey)
        viewModel.recordPayment("rent-1", "100.00", LocalDate.now().toString(), "Cash", "", retryKey)
        advanceUntilIdle()

        assertEquals(listOf(firstKey, firstKey), receivedKeys)
        assertEquals("Payment recorded successfully.", viewModel.state.value.message)
        assertEquals(1, viewModel.state.value.payments.size)
        assertFalse(viewModel.state.value.savingPayment)

        val nextPaymentKey = viewModel.paymentRequestKey("rent-1")
        if (nextPaymentKey == firstKey) throw AssertionError("A confirmed payment must release its idempotency key")
    }


    @Test
    fun blankReversalReasonIsNotPersistedAndCanBeCorrected() = runTest(dispatcher) {
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto = error("Not used")
        }
        val savedStateHandle = SavedStateHandle()
        val viewModel = RentViewModel(repository, savedStateHandle)

        assertEquals("", viewModel.reversalRequestReason("payment-1", "   "))
        assertEquals(null, savedStateHandle.get<String>("pending_reversal_reason_payment-1"))
        assertEquals("Incorrect entry", viewModel.reversalRequestReason("payment-1", " Incorrect entry "))
        assertEquals("Incorrect entry", savedStateHandle.get<String>("pending_reversal_reason_payment-1"))
    }

    @Test
    fun uncertainReversalRetryReusesOriginalReasonAcrossViewModelRecreation() = runTest(dispatcher) {
        var calls = 0
        val receivedReasons = mutableListOf<String>()
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?) = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto {
                calls += 1
                receivedReasons += reason
                if (calls == 1) error("Connection lost after reversal request")
                return PaymentReversalDto(id = "reversal-1", paymentId = paymentId, reason = reason)
            }
        }
        val firstHandle = SavedStateHandle()
        val first = RentViewModel(repository, firstHandle)
        first.reversePayment("payment-1", first.reversalRequestReason("payment-1", "Incorrect entry"))
        advanceUntilIdle()
        assertEquals("Connection lost after reversal request", first.state.value.reversalError)

        val savedReason = firstHandle.get<String>("pending_reversal_reason_payment-1")
        val restored = RentViewModel(repository, SavedStateHandle(mapOf("pending_reversal_reason_payment-1" to savedReason)))
        val retryReason = restored.reversalRequestReason("payment-1", "A different edited reason")
        assertEquals("Incorrect entry", retryReason)
        restored.reversePayment("payment-1", retryReason)
        advanceUntilIdle()

        assertEquals(listOf("Incorrect entry", "Incorrect entry"), receivedReasons)
        assertEquals("Payment reversed. The original payment remains in the audit history.", restored.state.value.message)
        assertEquals("A different edited reason", restored.reversalRequestReason("payment-1", "A different edited reason"))
    }

    @Test
    fun reversalFailureIsScopedToReversalForm() = runTest(dispatcher) {
        val repository = object : RentRepository {
            override suspend fun getRentRecords(month: String) = emptyList<RentRecordDto>()
            override suspend fun getPayments() = emptyList<PaymentDto>()
            override suspend fun getReversals() = emptyList<PaymentReversalDto>()
            override suspend fun generateMonthlyRentRecords(month: String) = 0
            override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto = error("Not used")
            override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto = error("Reversal permission denied")
        }
        val viewModel = RentViewModel(repository)
        viewModel.reversePayment("payment-1", "Incorrect entry")
        advanceUntilIdle()
        assertEquals("Reversal permission denied", viewModel.state.value.reversalError)
        assertEquals(null, viewModel.state.value.paymentError)
        assertEquals(null, viewModel.state.value.message)
        assertFalse(viewModel.state.value.reversingPayment)
    }
    private fun record(id: String, month: String) = RentRecordDto(
        id = id,
        tenancyId = "tenancy-1",
        billingMonth = month,
        periodStart = month,
        periodEnd = month,
        rentDue = 1000.0,
        dueDate = month
    )
}
