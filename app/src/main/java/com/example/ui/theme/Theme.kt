package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

private val ChellehDarkColorScheme = darkColorScheme(
    primary = TealLight,
    onPrimary = CelestialNavy,
    primaryContainer = TealDarkContainer,
    onPrimaryContainer = TealLight,
    secondary = GoldAccent,
    onSecondary = CelestialNavy,
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = GoldAccent,
    tertiary = EmeraldSmall,
    onTertiary = Color.White,
    background = SurfaceDark,
    onBackground = TextMainDark,
    surface = CardDark,
    onSurface = TextMainDark,
    surfaceVariant = InputDark,
    onSurfaceVariant = TextMutedDark,
    error = CrimsonEmergency,
    onError = Color.White,
)

private val ChellehLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealSoftContainer,
    onPrimaryContainer = TealDark,
    secondary = GoldWarm,
    onSecondary = Color.White,
    secondaryContainer = GoldSoftContainer,
    onSecondaryContainer = GoldWarm,
    tertiary = EmeraldSmall,
    onTertiary = Color.White,
    background = SurfaceLight,
    onBackground = TextMainLight,
    surface = CardLight,
    onSurface = TextMainLight,
    surfaceVariant = InputLight,
    onSurfaceVariant = TextMutedLight,
    error = CrimsonEmergency,
    onError = Color.White,
)

@Composable
fun ChellehNeshinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontScaleMultiplier: Float = 1.0f,
    fontFamily: FontFamily = VazirmatnFontFamily,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ChellehDarkColorScheme else ChellehLightColorScheme
    val typography = remember(fontFamily) { buildChellehTypography(fontFamily) }
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.75f, 1.8f),
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
