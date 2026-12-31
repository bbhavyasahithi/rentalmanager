package com.rental.app.data.repository

import com.rental.app.data.model.PropertyDocumentDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import java.util.UUID

class SupabasePropertyDocumentRepository(private val client: SupabaseClient) {
    private val bucket get() = client.storage.from("rental-documents")
    private fun ownerId() = client.auth.currentUserOrNull()?.id
        ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    suspend fun list(propertyId: String): List<PropertyDocumentDto> =
        client.from("property_documents").select {
            filter { eq("property_id", propertyId) }
        }.decodeList()

    suspend fun upload(
        propertyId: String,
        documentName: String,
        mimeType: String,
        bytes: ByteArray,
        tenantId: String? = null,
        tenancyId: String? = null
    ): PropertyDocumentDto {
        val owner = ownerId()
        require(bytes.isNotEmpty() && bytes.size <= 10 * 1024 * 1024) { "File must be between 1 byte and 10 MB." }
        require(mimeType in setOf("application/pdf", "image/jpeg", "image/png")) { "Only PDF, JPG and PNG files are supported." }
        require((tenantId == null) == (tenancyId == null)) { "A tenancy-linked document must include both tenant and tenancy." }
        val id = UUID.randomUUID().toString()
        val safeName = documentName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "document" }
        val path = "$owner/$propertyId/$id-$safeName"
        bucket.upload(path, bytes) { upsert = false }
        return try {
            val document = PropertyDocumentDto(
                id = id, landlordId = owner, propertyId = propertyId,
                tenantId = tenantId, tenancyId = tenancyId,
                documentName = documentName.trim(), storagePath = path,
                mimeType = mimeType, fileSizeBytes = bytes.size.toLong()
            )
            client.from("property_documents").insert(document) { select() }.decodeSingle()
        } catch (failure: Throwable) {
            runCatching { bucket.delete(path) }
            throw failure
        }
    }

    suspend fun download(document: PropertyDocumentDto): ByteArray {
        require(document.landlordId == ownerId()) { "This document does not belong to the signed-in account." }
        return bucket.downloadAuthenticated(document.storagePath)
    }

    suspend fun delete(document: PropertyDocumentDto) {
        require(document.landlordId == ownerId()) { "This document does not belong to the signed-in account." }
        if (bucket.exists(document.storagePath)) {
            bucket.delete(document.storagePath)
        }
        client.from("property_documents").delete {
            filter { eq("id", document.id) }
        }
    }
}
