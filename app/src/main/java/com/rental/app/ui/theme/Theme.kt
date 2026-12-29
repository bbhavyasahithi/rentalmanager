package com.rental.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val RentalColorScheme = lightColorScheme(
    primary = Evergreen,
    onPrimary = AppSurface,
    secondary = SoftSage,
    onSecondary = Evergreen,
    background = AppBackground,
    onBackground = Ink,
    surface = AppSurface,
    onSurface = Ink,
    onSurfaceVariant = MutedInk
)

@Composable
fun RentalManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RentalColorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
