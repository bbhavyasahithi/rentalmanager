package com.rental.app.data.repository

import com.rental.app.data.model.MaintenanceRequestDto

interface MaintenanceRepository {
    suspend fun getRequests(propertyId: String? = null): List<MaintenanceRequestDto>
    suspend fun create(request: MaintenanceRequestDto): MaintenanceRequestDto
    suspend fun update(request: MaintenanceRequestDto): MaintenanceRequestDto
    suspend fun updateStatus(id: String, status: String, scheduledDate: String? = null, completedDate: String? = null, resolutionNotes: String? = null): MaintenanceRequestDto
    suspend fun delete(id: String)
}
