package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = OnElectricMint,
    primaryContainer = ElectricMintContainer,
    onPrimaryContainer = OnElectricMintContainer,
    secondary = RadarCyan,
    onSecondary = OnRadarCyan,
    secondaryContainer = RadarCyanContainer,
    onSecondaryContainer = OnRadarCyanContainer,
    tertiary = AmberBeacon,
    onTertiary = OnElectricMint,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = CrimsonStop,
    onError = TextPrimaryDark,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
    background = MidnightBg,
    onBackground = TextPrimaryDark,
    surface = MidnightSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    outline = MidnightOutline
)

private val LightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = CartoSurface,
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = OnDeepEmeraldContainer,
    secondary = DeepAzure,
    onSecondary = CartoSurface,
    secondaryContainer = DeepAzureContainer,
    onSecondaryContainer = OnDeepAzureContainer,
    tertiary = AmberBeacon,
    onTertiary = TextPrimaryLight,
    tertiaryContainer = OnAmberContainer,
    onTertiaryContainer = AmberContainer,
    error = CrimsonStop,
    onError = CartoSurface,
    errorContainer = OnCrimsonContainer,
    onErrorContainer = CrimsonContainer,
    background = CartoBg,
    onBackground = TextPrimaryLight,
    surface = CartoSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = CartoSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    outline = CartoOutline
)

val GeoDriftShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun GeoDriftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GeoDriftTypography,
        shapes = GeoDriftShapes,
        content = content
    )
}
