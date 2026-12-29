package com.rental.app.data.repository
import com.rental.app.data.model.RentRecordDto
interface RentRepository {
 suspend fun getRentRecords(month: String): List<RentRecordDto>
 suspend fun generateMonthlyRentRecords(month: String): Int
}
