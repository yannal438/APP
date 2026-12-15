package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = IndigoRoyal,
    onPrimary = Color.White,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = IndigoRoyal,
    secondary = CoralAmber,
    onSecondary = Color.White,
    secondaryContainer = CoralSoft,
    onSecondaryContainer = Color(0xFF7D2E06),
    tertiary = EmeraldSage,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoft,
    onTertiaryContainer = Color(0xFF0A4B35),
    background = CreamPaper,
    onBackground = InkSlate,
    surface = PurePaper,
    onSurface = InkSlate,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedSlate,
    outline = WarmBorder,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedSoft,
    onErrorContainer = Color(0xFF8C1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoNight,
    onPrimary = Color(0xFF0A174A),
    primaryContainer = IndigoDarkContainer,
    onPrimaryContainer = IndigoSoft,
    secondary = CoralNight,
    onSecondary = Color(0xFF4F1D02),
    secondaryContainer = Color(0xFF5A2B12),
    onSecondaryContainer = CoralSoft,
    tertiary = EmeraldNight,
    onTertiary = Color(0xFF053826),
    tertiaryContainer = Color(0xFF0F4C36),
    onTertiaryContainer = EmeraldSoft,
    background = NightBackground,
    onBackground = CreamInk,
    surface = NightSurface,
    onSurface = CreamInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = MutedNight,
    outline = NightOutline,
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF560A0A),
    errorContainer = Color(0xFF631717),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
private fun animateColor(targetValue: Color): Color {
    val animated by animateColorAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 320),
        label = "theme_color"
    )
    return animated
}

@Composable
fun ScoFamilleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val target = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme: ColorScheme = target.copy(
        primary = animateColor(target.primary),
        onPrimary = animateColor(target.onPrimary),
        primaryContainer = animateColor(target.primaryContainer),
        onPrimaryContainer = animateColor(target.onPrimaryContainer),
        secondary = animateColor(target.secondary),
        onSecondary = animateColor(target.onSecondary),
        secondaryContainer = animateColor(target.secondaryContainer),
        onSecondaryContainer = animateColor(target.onSecondaryContainer),
        tertiary = animateColor(target.tertiary),
        onTertiary = animateColor(target.onTertiary),
        tertiaryContainer = animateColor(target.tertiaryContainer),
        onTertiaryContainer = animateColor(target.onTertiaryContainer),
        background = animateColor(target.background),
        onBackground = animateColor(target.onBackground),
        surface = animateColor(target.surface),
        onSurface = animateColor(target.onSurface),
        surfaceVariant = animateColor(target.surfaceVariant),
        onSurfaceVariant = animateColor(target.onSurfaceVariant),
        outline = animateColor(target.outline)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
