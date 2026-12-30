package com.rental.app.data.repository

import com.rental.app.data.model.PropertyExpenseDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.eq

class SupabasePropertyExpenseRepository(private val client: SupabaseClient) : PropertyExpenseRepository {
    private fun ownerId(): String = client.auth.currentUserOrNull()?.id
        ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    override suspend fun getExpenses(propertyId: String): List<PropertyExpenseDto> {
        ownerId()
        return client.from("property_expenses").select {
            filter { eq("property_id", propertyId) }
        }.decodeList()
    }

    override suspend fun addExpense(expense: PropertyExpenseDto): PropertyExpenseDto {
        val owner = ownerId()
        require(expense.landlordId == owner) { "Expense owner does not match the signed-in account." }
        return client.from("property_expenses").insert(expense.copy(id = null)) { select() }.decodeSingle()
    }

    override suspend fun updateExpense(expense: PropertyExpenseDto): PropertyExpenseDto {
        val owner = ownerId()
        val id = requireNotNull(expense.id) { "Expense ID is missing." }
        require(expense.landlordId == owner) { "Expense owner does not match the signed-in account." }
        return client.from("property_expenses").update(expense) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }

    override suspend fun deleteExpense(expenseId: String) {
        ownerId()
        client.from("property_expenses").delete { filter { eq("id", expenseId) } }
    }
}
