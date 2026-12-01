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
    primaryContainer = HcBrandPrimaryContainerDark,
    onPrimaryContainer = HcBrandPrimaryOnDarkContainer,
    secondary = HcBrandSecondaryLight,
    onSecondary = HcDarkCanvas,
    secondaryContainer = HcBrandSecondaryContainerDark,
    onSecondaryContainer = HcDarkTextPrimary,
    tertiary = HcBrandAccentLight,
    onTertiary = HcDarkCanvas,
    background = HcDarkCanvas,
    onBackground = HcDarkTextPrimary,
    surface = HcDarkSurface,
    onSurface = HcDarkTextPrimary,
    surfaceVariant = HcDarkSurfaceVariant,
    onSurfaceVariant = HcDarkTextSecondary,
    error = HcStatusDangerDark,
    onError = Color.White,
    errorContainer = HcStatusDangerContainerDark,
    onErrorContainer = HcStatusDangerOnContainerDark,
    outline = HcDarkOutlineStrong,
    outlineVariant = HcDarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = HcBrandPrimary,
    onPrimary = Color.White,
    primaryContainer = HcBrandPrimaryContainer,
    onPrimaryContainer = HcBrandPrimary,
    secondary = HcBrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = HcBrandSecondaryContainer,
    onSecondaryContainer = HcLightTextPrimary,
    tertiary = HcBrandAccent,
    onTertiary = Color.White,
    background = HcLightCanvas,
    onBackground = HcLightTextPrimary,
    surface = HcLightSurface,
    onSurface = HcLightTextPrimary,
    surfaceVariant = HcLightSurfaceVariant,
    onSurfaceVariant = HcLightTextSecondary,
    error = HcStatusDanger,
    onError = Color.White,
    errorContainer = HcStatusDangerContainer,
    onErrorContainer = HcStatusDanger,
    outline = HcLightOutlineStrong,
    outlineVariant = HcLightBorder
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
