package com.example.mymoney.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat

private val VcnLightColorScheme = lightColorScheme(
    primary = VcnOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF3EC),
    onPrimaryContainer = VcnOrange,
    secondary = VcnOrangeGradientEnd,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF3EC),
    onSecondaryContainer = VcnOrange,
    tertiary = Color(0xFF2E7D32),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEAF7EE),
    onTertiaryContainer = Color(0xFF2E7D32),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF1A1D21),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1D21),
    surfaceVariant = Color(0xFFF6F7F9),
    onSurfaceVariant = Color(0xFF6B7280),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFF6F7F9),
    outline = Color(0xFFECEFF3),
    outlineVariant = Color(0xFFECEFF3),
    error = Color(0xFFE53935),
    onError = Color.White,
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFFE53935),
    inverseSurface = Color(0xFF1E2229),
    inverseOnSurface = Color.White,
    inversePrimary = VcnOrangeGradientStart
)

private val VcnDarkColorScheme = darkColorScheme(
    primary = VcnOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF332116),
    onPrimaryContainer = VcnOrange,
    secondary = VcnOrangeGradientStart,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF332116),
    onSecondaryContainer = VcnOrange,
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF0A1F12),
    tertiaryContainer = Color(0xFF152C1E),
    onTertiaryContainer = Color(0xFF4ADE80),
    background = Color(0xFF11141A),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF1B202A),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF232A38),
    onSurfaceVariant = Color(0xFF9CA3AF),
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF141820),
    surfaceContainerLow = Color(0xFF1B202A),
    surfaceContainer = Color(0xFF1B202A),
    surfaceContainerHigh = Color(0xFF232A38),
    surfaceContainerHighest = Color(0xFF2C3444),
    outline = Color(0xFF2C3444),
    outlineVariant = Color(0xFF2C3444),
    error = Color(0xFFF87171),
    onError = Color(0xFF2A0D10),
    errorContainer = Color(0xFF331B1F),
    onErrorContainer = Color(0xFFF87171),
    inverseSurface = Color(0xFFF3F4F6),
    inverseOnSurface = Color(0xFF11141A),
    inversePrimary = VcnOrange
)

@Composable
fun AndroidzTheme(
    darkTheme: Boolean = VcnThemeState.isDark,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val onOrangeHeader = VcnThemeState.isStatusBarOnBrandOrange
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowInsetsControllerCompat(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme && !onOrangeHeader
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) VcnDarkColorScheme else VcnLightColorScheme,
        typography = Typography,
        content = content
    )
}
