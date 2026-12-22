package com.tanh.homecare_mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

internal val DarkColorScheme = darkColorScheme(
    primary = HcBrandPrimaryDark,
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
    surfaceContainerLowest = HcDarkSurfaceContainerLowest,
    surfaceContainerLow = HcDarkSurfaceContainerLow,
    surfaceContainer = HcDarkSurfaceContainer,
    surfaceContainerHigh = HcDarkSurfaceContainerHigh,
    surfaceContainerHighest = HcDarkSurfaceContainerHighest,
    surfaceVariant = HcDarkSurfaceVariant,
    onSurfaceVariant = HcDarkTextSecondary,
    error = HcStatusDangerBgDark,
    onError = Color.White,
    errorContainer = HcStatusDangerContainerDark,
    onErrorContainer = HcStatusDangerOnContainerDark,
    outline = HcDarkOutlineStrong,
    outlineVariant = HcDarkBorder
)

internal val LightColorScheme = lightColorScheme(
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
    surfaceContainerLowest = HcLightSurfaceContainerLowest,
    surfaceContainerLow = HcLightSurfaceContainerLow,
    surfaceContainer = HcLightSurfaceContainer,
    surfaceContainerHigh = HcLightSurfaceContainerHigh,
    surfaceContainerHighest = HcLightSurfaceContainerHighest,
    surfaceVariant = HcLightSurfaceVariant,
    onSurfaceVariant = HcLightTextSecondary,
    error = HcStatusDanger,
    onError = Color.White,
    errorContainer = HcStatusDangerContainer,
    onErrorContainer = HcStatusDangerBgDark,
    outline = HcLightOutlineStrong,
    outlineVariant = HcLightBorder
)

@Immutable
data class HcSemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val heroContainer: Color,
    val onHeroContainer: Color,
    val heroSuccess: Color,
    val heroWarning: Color,
    val googleBrand: Color,
    val onGoogleBrand: Color
)

internal val LightHcSemanticColors = HcSemanticColors(
    success = HcStatusSuccess,
    successContainer = HcStatusSuccessContainer,
    warning = HcStatusWarning,
    warningContainer = HcStatusWarningContainer,
    info = HcStatusInfo,
    infoContainer = HcStatusInfoContainer,
    heroContainer = HcBrandHeroDark,
    onHeroContainer = Color.White,
    heroSuccess = HcStatusSuccessDark,
    heroWarning = HcStatusWarningDark,
    googleBrand = HcGoogleBlue,
    onGoogleBrand = HcGoogleOnBlue
)

internal val DarkHcSemanticColors = HcSemanticColors(
    success = HcStatusSuccessDark,
    successContainer = HcStatusSuccessContainerDark,
    warning = HcStatusWarningDark,
    warningContainer = HcStatusWarningContainerDark,
    info = HcStatusInfoDark,
    infoContainer = HcStatusInfoContainerDark,
    heroContainer = HcBrandPrimaryContainerDark,
    onHeroContainer = HcDarkTextPrimary,
    heroSuccess = HcStatusSuccessDark,
    heroWarning = HcStatusWarningDark,
    googleBrand = HcGoogleBlue,
    onGoogleBrand = HcGoogleOnBlue
)

val LocalHcSemanticColors = staticCompositionLocalOf { LightHcSemanticColors }

val MaterialTheme.hcSemanticColors: HcSemanticColors
    @Composable get() = LocalHcSemanticColors.current

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun hcPrimaryTopAppBarColors(): TopAppBarColors {
    val scheme = MaterialTheme.colorScheme
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    if (!view.isInEditMode) {
        DisposableEffect(view, darkTheme) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = false
            onDispose {
                controller?.isAppearanceLightStatusBars = !darkTheme
            }
        }
    }
    return TopAppBarDefaults.topAppBarColors(
        containerColor = scheme.primary,
        scrolledContainerColor = scheme.primary,
        titleContentColor = scheme.onPrimary,
        navigationIconContentColor = scheme.onPrimary,
        actionIconContentColor = scheme.onPrimary
    )
}

@Composable
fun HomecaremobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkHcSemanticColors else LightHcSemanticColors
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

    CompositionLocalProvider(LocalHcSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
