package com.rental.app.data.remote

import com.rental.app.BuildConfig
import java.net.URI

/**
 * Public client configuration only. The publishable/anon key is not a secret;
 * database access must always be protected by Supabase Auth and RLS.
 */
data class SupabaseConfig(
    val projectUrl: String,
    val publishableKey: String
) {
    val isConfigured: Boolean
        get() {
            if (projectUrl.isBlank() || publishableKey.isBlank()) return false
            return runCatching {
                val uri = URI(projectUrl)
                val validScheme = uri.scheme == "https" ||
                    (uri.scheme == "http" && (uri.host == "10.0.2.2" || uri.host == "localhost"))
                validScheme && !uri.host.isNullOrBlank()
            }.getOrDefault(false)
        }

    companion object {
        fun fromBuildConfig(): SupabaseConfig = SupabaseConfig(
            projectUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )
    }
}
