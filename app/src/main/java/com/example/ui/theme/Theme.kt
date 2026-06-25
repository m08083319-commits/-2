package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AlphaColorScheme = darkColorScheme(
    primary = AmberEncrypt,
    secondary = CyanDecrypt,
    tertiary = WarningGold,
    background = BlackBackground,
    surface = DarkSurface,
    onPrimary = BlackBackground,
    onSecondary = BlackBackground,
    onBackground = TextColor,
    onSurface = TextLight,
    error = ErrorRed
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AlphaColorScheme,
        typography = Typography,
        content = content
    )
}
