package com.rental.app.data.repository

import com.rental.app.data.model.TenantDto
import com.rental.app.data.model.TenantUpdatePayload
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.eq
import kotlinx.coroutines.CancellationException

/**
 * Tenant persistence. Ownership is always taken from the active Supabase
 * session; callers cannot provide or override landlord_id.
 */
class SupabaseTenantRepository(
    private val client: SupabaseClient
) : TenantRepository {

    private fun landlordId(): String =
        client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    override suspend fun getTenants(): List<TenantDto> =
        client.from("tenants").select().decodeList()

    override suspend fun getTenant(id: String): TenantDto? =
        client.from("tenants").select {
            filter { eq("id", id) }
        }.decodeList<TenantDto>().singleOrNull()

    override suspend fun addTenant(
        requestId: String,
        fullName: String,
        phone: String,
        email: String?,
        alternateContact: String?,
        notes: String?
    ): TenantDto {
        val tenant = TenantDto(
            id = requestId,
            landlordId = landlordId(),
            fullName = fullName.trim(),
            phone = phone.trim(),
            email = email?.trim()?.ifBlank { null },
            alternateContact = alternateContact?.trim()?.ifBlank { null },
            notes = notes?.trim()?.ifBlank { null }
        )
        return try {
            client.from("tenants").insert(tenant) { select() }.decodeSingle()
        } catch (failure: Throwable) {
            if (failure is CancellationException) throw failure
            val existing = runCatching {
                client.from("tenants").select {
                    filter { eq("id", requestId) }
                }.decodeList<TenantDto>().singleOrNull()
            }.getOrNull()
            if (existing != null) {
                require(
                    existing.landlordId == tenant.landlordId &&
                        existing.fullName == tenant.fullName &&
                        existing.phone == tenant.phone &&
                        existing.email == tenant.email &&
                        existing.alternateContact == tenant.alternateContact &&
                        existing.notes == tenant.notes
                ) { "Create request ID was already used for a different tenant payload." }
                existing
            } else throw failure
        }
    }

    override suspend fun updateTenant(tenant: TenantDto): TenantDto {
        val id = tenant.id ?: throw IllegalArgumentException("Tenant ID is missing.")
        require(tenant.landlordId == landlordId()) {
            "This tenant does not belong to the signed-in account."
        }
        val payload = TenantUpdatePayload(
            fullName = tenant.fullName.trim(),
            phone = tenant.phone.trim(),
            email = tenant.email?.trim()?.ifBlank { null },
            alternateContact = tenant.alternateContact?.trim()?.ifBlank { null },
            notes = tenant.notes?.trim()?.ifBlank { null }
        )
        return client.from("tenants").update(payload) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }
}
