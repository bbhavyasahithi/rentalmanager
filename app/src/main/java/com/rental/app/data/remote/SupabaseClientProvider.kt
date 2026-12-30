package com.rental.app.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

/**
 * Creates one process-wide client. Never put a service-role key in this class
 * or in BuildConfig; mobile clients must use the publishable/anon key.
 */
object SupabaseClientProvider {
    @Volatile
    private var client: SupabaseClient? = null

    fun get(config: SupabaseConfig = SupabaseConfig.fromBuildConfig()): Result<SupabaseClient> {
        if (!config.isConfigured) {
            return Result.failure(
                IllegalStateException(
                    "Supabase is not configured. Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY to local.properties."
                )
            )
        }

        return runCatching {
            client ?: synchronized(this) {
                client ?: createSupabaseClient(
                    supabaseUrl = config.projectUrl.trimEnd('/'),
                    supabaseKey = config.publishableKey
                ) {
                    install(Auth) {
                        alwaysAutoRefresh = true
                        autoLoadFromStorage = true
                    }
                    install(Postgrest)
                    install(Storage)
                }.also { client = it }
            }
        }
    }
}
