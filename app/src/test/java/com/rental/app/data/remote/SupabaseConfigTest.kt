package com.rental.app.data.remote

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
    fun acceptsLocalHttpDevelopmentUrl() {
        assertTrue(
            SupabaseConfig(
                projectUrl = "http://10.0.2.2:54321",
                publishableKey = "local-anon-key"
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
}
