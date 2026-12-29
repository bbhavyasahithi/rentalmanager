package com.rental.app.features.rent

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

data class RentGenerationInput(
    val tenancyId: String,
    val landlordId: String,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val monthlyRent: BigDecimal
)

data class GeneratedRentAmount(
    val tenancyId: String,
    val landlordId: String,
    val billingMonth: YearMonth,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val rentDue: BigDecimal,
    val dueDate: LocalDate
)

object RentCalculator {
    fun calculate(input: RentGenerationInput, month: YearMonth): GeneratedRentAmount? {
        require(input.monthlyRent > BigDecimal.ZERO) { "Monthly rent must be greater than zero." }
        require(input.endDate == null || !input.endDate.isBefore(input.startDate)) {
            "Tenancy end date cannot be before start date."
        }

        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        val eligibleStart = maxOf(input.startDate, monthStart)
        val eligibleEnd = minOf(input.endDate ?: monthEnd, monthEnd)
        if (eligibleEnd.isBefore(eligibleStart)) return null

        val eligibleDays = eligibleEnd.toEpochDay() - eligibleStart.toEpochDay() + 1
        val daysInMonth = month.lengthOfMonth().toLong()
        val amount = input.monthlyRent
            .multiply(BigDecimal.valueOf(eligibleDays))
            .divide(BigDecimal.valueOf(daysInMonth), 2, RoundingMode.HALF_UP)

        val partialFirst = input.startDate.isAfter(monthStart) && !input.startDate.isAfter(monthEnd)
        val partialFinal = input.endDate?.let { it.isBefore(monthEnd) && !it.isBefore(monthStart) } == true
        val candidate = when {
            partialFirst && partialFinal -> maxOf(input.startDate, input.endDate!!)
            partialFirst -> input.startDate
            partialFinal -> input.endDate!!
            else -> month.atDay(5)
        }
        val dueDate = maxOf(candidate, month.atDay(5))

        return GeneratedRentAmount(
            tenancyId = input.tenancyId,
            landlordId = input.landlordId,
            billingMonth = month,
            periodStart = eligibleStart,
            periodEnd = eligibleEnd,
            rentDue = amount,
            dueDate = dueDate
        )
    }
}
