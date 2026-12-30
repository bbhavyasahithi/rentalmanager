package com.rental.app.data.repository

import com.rental.app.data.model.UtilityMeterDto
import com.rental.app.data.model.UtilityReadingDto
import com.rental.app.data.model.UtilityChargeDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.model.TenantDto

interface UtilityRepository {
    suspend fun getMeters(propertyId: String): List<UtilityMeterDto>
    suspend fun getReadings(meterId: String): List<UtilityReadingDto>
    suspend fun addMeter(meter: UtilityMeterDto): UtilityMeterDto
    suspend fun updateMeter(meter: UtilityMeterDto): UtilityMeterDto
    suspend fun addReading(reading: UtilityReadingDto): UtilityReadingDto
    suspend fun getCharges(): List<UtilityChargeDto>
    suspend fun getTenancies(propertyId: String): List<TenancyDto>
    suspend fun getTenants(): List<TenantDto>
    suspend fun billReading(readingId: String, tenancyId: String, billingMonth: String): UtilityChargeDto
}
