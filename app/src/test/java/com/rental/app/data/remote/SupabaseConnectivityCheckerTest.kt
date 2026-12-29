package com.rental.app.data.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SupabaseConnectivityCheckerTest {
    @Test
    fun missingConfigurationReturnsNotConfiguredWithoutNetworkRequest() = runBlocking {
        val result = SupabaseConnectivityChecker().check(
            SupabaseConfig(projectUrl = "", publishableKey = "")
        )
        assertEquals(ConnectivityResult.NotConfigured, result)
    }
}
