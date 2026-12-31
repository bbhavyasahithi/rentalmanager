package com.rental.app.data.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

class SupabaseConnectivityCheckerTest {
    private val config = SupabaseConfig(
        projectUrl = "https://rental-test.supabase.co",
        publishableKey = "publishable-test-key"
    )

    @Test
    fun missingConfigurationReturnsNotConfiguredWithoutNetworkRequest() = runBlocking {
        var requested = false
        val checker = SupabaseConnectivityChecker {
            requested = true
            FakeConnection(it, 200)
        }

        val result = checker.check(SupabaseConfig(projectUrl = "", publishableKey = ""))

        assertEquals(ConnectivityResult.NotConfigured, result)
        assertEquals(false, requested)
    }

    @Test
    fun successfulHealthResponseReturnsConnectedAndSendsPublishableKey() = runBlocking {
        lateinit var connection: FakeConnection
        val checker = SupabaseConnectivityChecker {
            FakeConnection(it, 200).also { connection = it }
        }

        assertEquals(ConnectivityResult.Connected, checker.check(config))
        assertEquals("publishable-test-key", connection.getRequestProperty("apikey"))
        assertEquals("GET", connection.requestMethod)
    }

    @Test
    fun unauthorizedAndForbiddenResponsesReturnInvalidConfiguration() = runBlocking {
        val unauthorized = SupabaseConnectivityChecker { FakeConnection(it, 401) }
        val forbidden = SupabaseConnectivityChecker { FakeConnection(it, 403) }

        assertEquals(ConnectivityResult.InvalidConfiguration, unauthorized.check(config))
        assertEquals(ConnectivityResult.InvalidConfiguration, forbidden.check(config))
    }

    @Test
    fun serverErrorReturnsServiceUnavailable() = runBlocking {
        val checker = SupabaseConnectivityChecker { FakeConnection(it, 503) }
        assertEquals(ConnectivityResult.ServiceUnavailable, checker.check(config))
    }

    @Test
    fun socketTimeoutReturnsTimedOut() = runBlocking {
        val checker = SupabaseConnectivityChecker { throw SocketTimeoutException() }
        assertEquals(ConnectivityResult.TimedOut, checker.check(config))
    }

    @Test
    fun connectionFailureReturnsNetworkUnavailable() = runBlocking {
        val checker = SupabaseConnectivityChecker { throw IOException("offline") }
        assertEquals(ConnectivityResult.NetworkUnavailable, checker.check(config))
    }

    private class FakeConnection(url: URL, private val status: Int) : HttpURLConnection(url) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy(): Boolean = false
        override fun getResponseCode(): Int = status
    }
}
