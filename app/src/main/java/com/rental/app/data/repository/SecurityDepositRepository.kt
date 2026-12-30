package com.rental.app.data.repository

import com.rental.app.data.model.SecurityDepositDto

interface SecurityDepositRepository {
    suspend fun getTransactions(tenancyId: String): List<SecurityDepositDto>
    suspend fun recordTransaction(
        tenancyId: String,
        type: String,
        amount: Double,
        date: String,
        reason: String?,
        idempotencyKey: String
    ): SecurityDepositDto
}
