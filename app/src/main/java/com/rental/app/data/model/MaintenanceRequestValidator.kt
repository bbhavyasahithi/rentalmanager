package com.rental.app.data.model

import java.time.LocalDate

object MaintenanceRequestValidator {
    val categories = setOf("plumbing", "electrical", "appliance", "structural", "cleaning", "pest_control", "general", "other")
    val priorities = setOf("low", "normal", "high", "urgent")
    val statuses = setOf("open", "scheduled", "in_progress", "completed", "cancelled")

    fun validate(title: String, description: String, category: String, priority: String, reportedDate: String): String? {
        if (title.trim().length !in 3..120) return "Title must be 3–120 characters."
        if (description.trim().length !in 3..4000) return "Description must be 3–4000 characters."
        if (category !in categories) return "Choose a valid maintenance category."
        if (priority !in priorities) return "Choose a valid priority."
        val date = runCatching { LocalDate.parse(reportedDate) }.getOrNull()
            ?: return "Enter a valid reported date."
        if (date.isAfter(LocalDate.now())) return "Reported date cannot be in the future."
        return null
    }
}
