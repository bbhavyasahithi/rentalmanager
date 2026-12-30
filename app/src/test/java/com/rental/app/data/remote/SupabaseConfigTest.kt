package com.rental.app.data.remote

import java.util.Base64
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseConfigTest {
    @Test
    fun acceptsHttpsProjectUrlAndPublishableKey() {
        assertTrue(
            SupabaseConfig(
                projectUrl = "https://rental-test.supabase.co",
                publishableKey = "sb_publishable_test"
            ).isConfigured
        )
    }

    @Test
    fun acceptsLocalHttpDevelopmentUrlOnlyWhenExplicitlyAllowed() {
        assertTrue(
            SupabaseConfig(
                projectUrl = "http://10.0.2.2:54321",
                publishableKey = "local-anon-key",
                allowInsecureLocalHttp = true
            ).isConfigured
        )
        assertFalse(
            SupabaseConfig(
                projectUrl = "http://10.0.2.2:54321",
                publishableKey = "local-anon-key",
                allowInsecureLocalHttp = false
            ).isConfigured
        )
    }

    @Test
    fun rejectsMissingValues() {
        assertFalse(SupabaseConfig("", "key").isConfigured)
        assertFalse(SupabaseConfig("https://rental-test.supabase.co", "").isConfigured)
    }

    @Test
    fun rejectsInsecureRemoteHttpAndMalformedUrls() {
        assertFalse(
            SupabaseConfig("http://rental-test.supabase.co", "key").isConfigured
        )
        assertFalse(SupabaseConfig("not-a-url", "key").isConfigured)
    }

    @Test
    fun rejectsSecretKeyPrefixAndLegacyServiceRoleJwt() {
        assertFalse(
            SupabaseConfig(
                "https://rental-test.supabase.co",
                "sb_secret_not-for-mobile"
            ).isConfigured
        )

        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"role":"service_role"}""".toByteArray())
        val serviceRoleJwt = "header.$payload.signature"
        assertFalse(
            SupabaseConfig(
                "https://rental-test.supabase.co",
                serviceRoleJwt
            ).isConfigured
        )
    }
}
