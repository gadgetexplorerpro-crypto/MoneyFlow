package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = TransferBlue,
    onSecondary = Color.White,
    secondaryContainer = TransferBlueSoft,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = ProGold,
    onTertiary = Color.White,
    tertiaryContainer = WarningAmberSoft,
    onTertiaryContainer = Color(0xFF78350F),
    error = ExpenseRed,
    onError = Color.White,
    errorContainer = ExpenseRedSoft,
    onErrorContainer = Color(0xFF7F1D1D),
    background = Slate50,
    onBackground = NavySlate900,
    surface = Color.White,
    onSurface = NavySlate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = NavySlate900,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldContainerLight,
    secondary = Color(0xFF60A5FA),
    onSecondary = NavySlate900,
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = TransferBlueSoft,
    tertiary = ProGoldLight,
    onTertiary = NavySlate900,
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = WarningAmberSoft,
    error = Color(0xFFF87171),
    onError = NavySlate900,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = ExpenseRedSoft,
    background = NavySlate900,
    onBackground = Slate50,
    surface = NavySlate800,
    onSurface = Slate50,
    surfaceVariant = NavySlate700,
    onSurfaceVariant = Slate200,
    outline = NavySlate700
)

@Composable
fun MoneyFlowTheme(
    themeMode: String = "SYSTEM", // LIGHT, DARK, SYSTEM
    isRtl: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
