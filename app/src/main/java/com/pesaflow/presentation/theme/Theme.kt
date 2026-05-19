package com.pesaflow.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = NeutralWhite,
    primaryContainer = GreenPrimaryLight.copy(alpha = 0.2f),
    onPrimaryContainer = GreenPrimaryDark,
    secondary = AmberAccent,
    onSecondary = NeutralWhite,
    secondaryContainer = AmberAccent.copy(alpha = 0.2f),
    onSecondaryContainer = AmberAccentDark,
    tertiary = ChartBlue,
    onTertiary = NeutralWhite,
    background = Neutral50,
    onBackground = Neutral900,
    surface = NeutralWhite,
    onSurface = Neutral800,
    surfaceVariant = Neutral100,
    onSurfaceVariant = Neutral600,
    outline = Neutral300,
    outlineVariant = Neutral200,
    error = ExpenseRed,
    onError = NeutralWhite,
    errorContainer = ExpenseRedLight,
    onErrorContainer = ExpenseRed
)

private val DarkColorScheme = darkColorScheme(
    primary = GreenPrimaryLight,
    onPrimary = NeutralWhite,
    primaryContainer = GreenPrimaryDark,
    onPrimaryContainer = GreenPrimaryLight.copy(alpha = 0.3f),
    secondary = AmberAccent,
    onSecondary = Neutral900,
    secondaryContainer = AmberAccentDark,
    onSecondaryContainer = AmberAccent.copy(alpha = 0.3f),
    tertiary = ChartBlue,
    onTertiary = NeutralWhite,
    background = DarkSurface,
    onBackground = Neutral100,
    surface = DarkSurfaceVariant,
    onSurface = Neutral100,
    surfaceVariant = DarkCard,
    onSurfaceVariant = Neutral300,
    outline = DarkBorder,
    outlineVariant = DarkBorder.copy(alpha = 0.5f),
    error = ExpenseRed.copy(alpha = 0.8f),
    onError = NeutralWhite,
    errorContainer = ExpenseRedLight.copy(alpha = 0.15f),
    onErrorContainer = ExpenseRedLight
)

@Composable
fun PesaFlowTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
