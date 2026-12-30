package com.rental.app.data.remote

import com.rental.app.BuildConfig
import java.net.URI
import java.util.Base64

/**
 * Public client configuration only. The publishable/anon key is not a secret;
 * database access must always be protected by Supabase Auth and RLS.
 */
data class SupabaseConfig(
    val projectUrl: String,
    val publishableKey: String,
    val allowInsecureLocalHttp: Boolean = BuildConfig.DEBUG
) {
    val isConfigured: Boolean
        get() {
            if (projectUrl.isBlank() || publishableKey.isBlank()) return false
            if (isPrivilegedKey(publishableKey)) return false
            return runCatching {
                val uri = URI(projectUrl)
                val localHost = uri.host == "10.0.2.2" || uri.host == "localhost"
                val validScheme = uri.scheme == "https" ||
                    (allowInsecureLocalHttp && uri.scheme == "http" && localHost)
                validScheme && !uri.host.isNullOrBlank()
            }.getOrDefault(false)
        }

    private fun isPrivilegedKey(key: String): Boolean {
        if (key.startsWith("sb_secret_", ignoreCase = true)) return true
        val parts = key.split(".")
        if (parts.size != 3) return false
        return runCatching {
            val payload = Base64.getUrlDecoder().decode(parts[1]).decodeToString()
            Regex("\"role\"\\s*:\\s*\"service_role\"").containsMatchIn(payload)
        }.getOrDefault(false)
    }

    companion object {
        fun fromBuildConfig(): SupabaseConfig = SupabaseConfig(
            projectUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )
    }
}
