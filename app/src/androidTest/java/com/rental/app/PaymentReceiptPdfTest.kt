package com.rental.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rental.app.receipts.PaymentReceiptDetails
import com.rental.app.receipts.PaymentReceiptPdf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaymentReceiptPdfTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun createsReadablePdfReceiptForRecordedPayment() {
        val details = PaymentReceiptDetails(
            receiptNumber = "A1B2C3D4",
            paymentId = "payment-123",
            rentRecordId = "rent-record-456",
            billingMonth = "2026-12",
            rentAmount = 12000.0,
            utilityAmount = 850.0,
            paymentAmount = 5000.0,
            paymentDate = "2026-12-31",
            paymentMethod = "UPI",
            reference = "UPI-REF-987",
            reversed = false,
            reversalReason = null
        )

        val file = PaymentReceiptPdf.create(context, details)
        try {
            assertTrue("Receipt PDF should exist", file.isFile)
            assertTrue("Receipt PDF should not be empty", file.length() > 100)
            val header = file.inputStream().use { input ->
                ByteArray(5).also { buffer ->
                    assertEquals(5, input.read(buffer))
                }
            }
            assertEquals("%PDF-", header.decodeToString())
            assertEquals("receipt-payment-123.pdf", file.name)
        } finally {
            file.delete()
        }
    }

    @Test
    fun createsReceiptForReversedPaymentAndSanitizesFileName() {
        val details = PaymentReceiptDetails(
            receiptNumber = "A1B2C3D4",
            paymentId = "../../payment:unsafe",
            rentRecordId = "rent-record-456",
            billingMonth = "2026-12",
            rentAmount = 12000.0,
            utilityAmount = 0.0,
            paymentAmount = 12000.0,
            paymentDate = "2026-12-20",
            paymentMethod = "Bank",
            reference = null,
            reversed = true,
            reversalReason = "Duplicate payment"
        )

        val file = PaymentReceiptPdf.create(context, details)
        try {
            assertTrue("Reversed receipt should be generated", file.isFile)
            assertTrue(file.name.matches(Regex("receipt-[A-Za-z0-9_-]+\\.pdf")))
            assertFalse(file.name.contains(".."))
            assertTrue(file.length() > 100)
        } finally {
            file.delete()
        }
    }
}
