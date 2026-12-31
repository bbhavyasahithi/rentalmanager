package com.rental.app

import com.rental.app.data.model.MaintenanceRequestValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MaintenanceRequestValidatorTest {
    @Test fun acceptsValidRequest() {
        assertNull(MaintenanceRequestValidator.validate("Leaking tap", "Kitchen tap is leaking continuously.", "plumbing", "high", "2026-12-29"))
    }

    @Test fun rejectsShortTitle() {
        assertEquals("Title must be 3–120 characters.", MaintenanceRequestValidator.validate("No", "Water pipe is leaking.", "plumbing", "normal", "2026-12-29"))
    }

    @Test fun rejectsShortDescription() {
        assertEquals("Description must be 3–4000 characters.", MaintenanceRequestValidator.validate("Repair tap", "No", "plumbing", "normal", "2026-12-29"))
    }

    @Test fun rejectsUnknownCategory() {
        assertEquals("Choose a valid maintenance category.", MaintenanceRequestValidator.validate("Repair tap", "Water pipe is leaking.", "roofing", "normal", "2026-12-29"))
    }

    @Test fun rejectsUnknownPriority() {
        assertEquals("Choose a valid priority.", MaintenanceRequestValidator.validate("Repair tap", "Water pipe is leaking.", "plumbing", "critical", "2026-12-29"))
    }

    @Test fun rejectsReportedDateAfterBusinessDate() {
        assertEquals("Reported date cannot be in the future.", MaintenanceRequestValidator.validate("Repair tap", "Water pipe is leaking.", "plumbing", "normal", "2026-12-31", java.time.LocalDate.parse("2026-12-30")))
    }

    @Test fun acceptsReportedDateOnBusinessDate() {
        assertNull(MaintenanceRequestValidator.validate("Repair tap", "Water pipe is leaking.", "plumbing", "normal", "2026-12-30", java.time.LocalDate.parse("2026-12-30")))
    }

    @Test fun rejectsInvalidDate() {
        assertEquals("Enter a valid reported date.", MaintenanceRequestValidator.validate("Repair tap", "Water pipe is leaking.", "plumbing", "normal", "29-12-2026"))
    }
}
