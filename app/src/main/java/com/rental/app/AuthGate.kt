package com.rental.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.rental.app.data.remote.ConnectivityResult
import com.rental.app.data.remote.SupabaseConfig
import com.rental.app.data.remote.SupabaseConnectivityChecker
import com.rental.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@Composable
internal fun AuthGate() {
    var client by remember { mutableStateOf<SupabaseClient?>(null) }
    val scope = rememberCoroutineScope()
    var initializing by remember { mutableStateOf(true) }
    var authenticated by remember { mutableStateOf(false) }
    var configurationError by remember { mutableStateOf<String?>(null) }
    var retryAttempt by remember { mutableStateOf(0) }
    var connectivityRetry by remember { mutableStateOf(0) }
    var connectivityResult by remember { mutableStateOf<ConnectivityResult?>(null) }
    var sessionRestoreTimedOut by remember { mutableStateOf(false) }
    val parentViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
    val sessionViewModelStoreOwner = remember(parentViewModelStoreOwner) {
        SessionScopedViewModelStoreOwner(parentViewModelStoreOwner)
    }

    LaunchedEffect(client, connectivityRetry) {
        if (client != null) {
            connectivityResult = SupabaseConnectivityChecker().check(SupabaseConfig.fromBuildConfig())
        }
    }

    LaunchedEffect(retryAttempt) {
        sessionRestoreTimedOut = false
        initializing = true
        configurationError = null
        val result = SupabaseClientProvider.get()
        val configuredClient = result.getOrElse {
            configurationError = it.message ?: "Backend configuration is missing."
            initializing = false
            return@LaunchedEffect
        }
        client = configuredClient
        val initialStatus = withTimeoutOrNull(SESSION_RESTORE_TIMEOUT_MS) {
            configuredClient.auth.sessionStatus.first { it != SessionStatus.Initializing }
        }
        if (initialStatus == null) {
            sessionRestoreTimedOut = true
            sessionViewModelStoreOwner.clear()
            authenticated = false
            initializing = false
            configurationError = "Your saved session is taking too long to load. Check your connection and try again."
        } else {
            applySessionStatus(
                initialStatus,
                sessionViewModelStoreOwner,
                onAuthenticated = { authenticated = it },
                onInitializing = { initializing = it },
                onError = { configurationError = it }
            )
        }
        configuredClient.auth.sessionStatus.collect { status ->
            when (status) {
                SessionStatus.Initializing -> if (!sessionRestoreTimedOut) initializing = true
                is SessionStatus.RefreshFailure -> {
                    // Do not retain account-scoped ViewModels when session ownership
                    // cannot be confirmed. ViewModelStore.clear() cancels their jobs.
                    sessionViewModelStoreOwner.clear()
                    authenticated = false
                    initializing = false
                    configurationError = "We couldn't check your saved session. Check your internet connection and try again."
                }
                is SessionStatus.NotAuthenticated -> {
                    // A new account must never inherit the previous account's
                    // in-memory screen state or in-flight ViewModel work.
                    sessionViewModelStoreOwner.clear()
                    authenticated = false
                    initializing = false
                    configurationError = null
                }
                is SessionStatus.Authenticated -> {
                    authenticated = true
                    initializing = false
                    configurationError = null
                }
            }
        }
    }

    when {
        initializing -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
                Text("Checking your secure session…", modifier = Modifier.padding(top = 16.dp))
            }
        }
        authenticated && client != null -> androidx.compose.runtime.CompositionLocalProvider(
            LocalViewModelStoreOwner provides sessionViewModelStoreOwner
        ) {
            RentalManagerApp(
            signOutError = configurationError,
            onSignOut = {
                // Sign-out is executed by the AuthGate-owned client.
                // The sessionStatus flow returns the app to the sign-in screen.
                scope.launch {
                    runCatching { client?.auth?.signOut() }
                        .onFailure {
                            configurationError = "Sign-out failed. Your session is still active. Please try again."
                        }
                }
            }
            )
        }
        else -> AuthScreen(
            configurationError = configurationError,
            client = client,
            onRetry = { retryAttempt++ },
            connectivityResult = connectivityResult,
            onRetryConnectivity = { connectivityRetry++ }
        )
    }
}

@Composable
private fun AuthScreen(configurationError: String?, client: SupabaseClient?, onRetry: () -> Unit, connectivityResult: ConnectivityResult?, onRetryConnectivity: () -> Unit) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember(configurationError) { mutableStateOf<String?>(configurationError) }
    val scope = rememberCoroutineScope()
    val validEmail = AuthInputValidator.isValidEmail(email)
    val validPassword = AuthInputValidator.isValidPassword(password)
    val submitAuth: () -> Unit = {
        val activeClient = client
        if (activeClient != null && !busy && validEmail && validPassword) {
            scope.launch {
                busy = true
                message = null
                try {
                    if (isSignUp) {
                        activeClient.auth.signUpWith(Email) {
                            this.email = email.trim()
                            this.password = password
                        }
                        message = "Account request submitted. If email confirmation is enabled, check your inbox to verify your address."
                    } else {
                        activeClient.auth.signInWith(Email) {
                            this.email = email.trim()
                            this.password = password
                        }
                    }
                } catch (failure: Exception) {
                    message = AuthErrorMessage.forFailure(failure, signingUp = isSignUp)
                } finally {
                    busy = false
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("RentalManager", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                "A calmer way to manage your rentals.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))
            Text(if (isSignUp) "Create landlord account" else "Welcome back", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; message = null },
                label = { Text("Email address") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                isError = email.isNotBlank() && !validEmail,
                supportingText = {
                    if (email.isNotBlank() && !validEmail) Text("Enter a valid email address.")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; message = null },
                label = { Text("Password (at least 8 characters)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitAuth() }),
                isError = password.isNotBlank() && !validPassword,
                supportingText = {
                    if (password.isNotBlank() && !validPassword) Text("Use at least 8 characters.")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            )
            val connectivityMessage = when (connectivityResult) {
                ConnectivityResult.Connected -> null
                ConnectivityResult.NotConfigured -> "Backend configuration is missing or invalid."
                ConnectivityResult.InvalidConfiguration -> "The backend rejected its public key. Please contact support."
                ConnectivityResult.TimedOut -> "The connection check timed out."
                ConnectivityResult.NetworkUnavailable -> "No connection to the service. Check your internet connection."
                ConnectivityResult.ServiceUnavailable -> "The service is temporarily unavailable."
                null -> null
            }
            if (connectivityMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(connectivityMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRetryConnectivity, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Check connection again")
                }
            }
            if (message != null) {
                Spacer(Modifier.height(12.dp))
                Text(message!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { submitAuth() },
                enabled = client != null && !busy && validEmail && validPassword,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (busy) CircularProgressIndicator()
                else Text(if (isSignUp) "Create account" else "Sign in")
            }
            TextButton(
                onClick = { isSignUp = !isSignUp; message = null },
                enabled = !busy && client != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isSignUp) "Already have an account? Sign in" else "New to RentalManager? Create an account")
            }
            if (client != null && configurationError != null) {
                TextButton(onClick = onRetry, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Try again")
                }
            }
            if (client == null && configurationError != null) {
                Text(
                    if (BuildConfig.DEBUG) {
                        "Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY to local.properties, then rebuild."
                    } else {
                        "The service is temporarily unavailable. Please try again later."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


/**
 * Keeps feature ViewModels isolated to one authenticated session. The delegate
 * preserves the Activity's SavedStateHandle factory/extras while using a
 * separate ViewModelStore that can be cleared immediately on sign-out.
 */
private class SessionScopedViewModelStoreOwner(
    private val delegate: ViewModelStoreOwner
) : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
    override val viewModelStore = ViewModelStore()

    private val factoryOwner: HasDefaultViewModelProviderFactory
        get() = delegate as? HasDefaultViewModelProviderFactory
            ?: error("The parent ViewModelStoreOwner must provide a default ViewModel factory.")

    override val defaultViewModelProviderFactory
        get() = factoryOwner.defaultViewModelProviderFactory

    override val defaultViewModelCreationExtras: CreationExtras
        get() = factoryOwner.defaultViewModelCreationExtras

    fun clear() {
        viewModelStore.clear()
    }
}


private const val SESSION_RESTORE_TIMEOUT_MS = 10_000L

private fun applySessionStatus(
    status: SessionStatus,
    sessionViewModelStoreOwner: SessionScopedViewModelStoreOwner,
    onAuthenticated: (Boolean) -> Unit,
    onInitializing: (Boolean) -> Unit,
    onError: (String?) -> Unit
) {
    when (status) {
        SessionStatus.Initializing -> onInitializing(true)
        is SessionStatus.RefreshFailure -> {
            sessionViewModelStoreOwner.clear()
            onAuthenticated(false)
            onInitializing(false)
            onError("We couldn't check your saved session. Check your internet connection and try again.")
        }
        is SessionStatus.NotAuthenticated -> {
            sessionViewModelStoreOwner.clear()
            onAuthenticated(false)
            onInitializing(false)
            onError(null)
        }
        is SessionStatus.Authenticated -> {
            onAuthenticated(true)
            onInitializing(false)
            onError(null)
        }
    }
}
