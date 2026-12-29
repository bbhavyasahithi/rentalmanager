package com.rental.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

sealed interface ConnectivityResult {
    data object Connected : ConnectivityResult
    data object NotConfigured : ConnectivityResult
    data object TimedOut : ConnectivityResult
    data object NetworkUnavailable : ConnectivityResult
    data object ServiceUnavailable : ConnectivityResult
}

/**
 * Checks the Supabase Auth health endpoint away from the main thread.
 * Response bodies and credentials are deliberately never logged or returned.
 */
class SupabaseConnectivityChecker {
    suspend fun check(config: SupabaseConfig): ConnectivityResult {
        if (!config.isConfigured) return ConnectivityResult.NotConfigured

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val endpoint = config.projectUrl.trimEnd('/') + "/auth/v1/health"
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("apikey", config.publishableKey)
                    setRequestProperty("Accept", "application/json")
                }
                val status = connection.responseCode
                if (status in 200..299) ConnectivityResult.Connected
                else ConnectivityResult.ServiceUnavailable
            } catch (_: SocketTimeoutException) {
                ConnectivityResult.TimedOut
            } catch (_: IOException) {
                ConnectivityResult.NetworkUnavailable
            } catch (_: Exception) {
                ConnectivityResult.ServiceUnavailable
            } finally {
                connection?.disconnect()
            }
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 5_000
        const val READ_TIMEOUT_MS = 5_000
    }
}
