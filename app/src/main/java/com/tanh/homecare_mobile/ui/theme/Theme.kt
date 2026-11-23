package com.tanh.homecare_mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = HcBrandPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = HcBrandPrimary,
    onPrimaryContainer = Color.White,
    secondary = HcBrandSecondaryLight,
    onSecondary = Color.White,
    tertiary = HcBrandAccentLight,
    onTertiary = Color.White,
    background = HcDarkCanvas,
    onBackground = HcDarkTextPrimary,
    surface = HcDarkSurface,
    onSurface = HcDarkTextPrimary,
    surfaceVariant = HcDarkSurfaceVariant,
    onSurfaceVariant = HcDarkTextSecondary,
    outline = HcDarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = HcBrandPrimary,
    onPrimary = Color.White,
    primaryContainer = HcStatusInfoContainer,
    onPrimaryContainer = HcBrandPrimary,
    secondary = HcBrandSecondary,
    onSecondary = Color.White,
    tertiary = HcBrandAccent,
    onTertiary = Color.White,
    background = HcLightCanvas,
    onBackground = HcLightTextPrimary,
    surface = HcLightSurface,
    onSurface = HcLightTextPrimary,
    surfaceVariant = HcLightSurfaceVariant,
    onSurfaceVariant = HcLightTextSecondary,
    outline = HcLightBorder
)

@Composable
fun HomecaremobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
