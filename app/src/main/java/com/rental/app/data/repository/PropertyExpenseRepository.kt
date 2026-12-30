package com.rental.app.data.repository

import com.rental.app.data.model.PropertyExpenseDto

interface PropertyExpenseRepository {
    suspend fun getExpenses(propertyId: String): List<PropertyExpenseDto>
    suspend fun addExpense(expense: PropertyExpenseDto): PropertyExpenseDto
    suspend fun updateExpense(expense: PropertyExpenseDto): PropertyExpenseDto
    suspend fun deleteExpense(expenseId: String)
}
