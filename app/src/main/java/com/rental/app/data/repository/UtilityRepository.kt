package com.rental.app.data.repository

import com.rental.app.data.model.UtilityMeterDto
import com.rental.app.data.model.UtilityReadingDto

interface UtilityRepository {
    suspend fun getMeters(propertyId: String): List<UtilityMeterDto>
    suspend fun getReadings(meterId: String): List<UtilityReadingDto>
    suspend fun addMeter(meter: UtilityMeterDto): UtilityMeterDto
    suspend fun updateMeter(meter: UtilityMeterDto): UtilityMeterDto
    suspend fun addReading(reading: UtilityReadingDto): UtilityReadingDto
}
