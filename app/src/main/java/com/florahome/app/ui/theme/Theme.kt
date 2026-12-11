package com.florahome.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.florahome.app.data.model.ThemeMode

// Botanical natural palette: Forest Sage, Warm Terracotta, Soft Cream, Deep Moss
val ForestPrimary = Color(0xFF2D5A3D)
val ForestOnPrimary = Color(0xFFFFFFFF)
val ForestPrimaryContainer = Color(0xFFCDEBD5)
val ForestOnPrimaryContainer = Color(0xFF0A2414)

val TerracottaSecondary = Color(0xFFA85B40)
val TerracottaOnSecondary = Color(0xFFFFFFFF)
val TerracottaSecondaryContainer = Color(0xFFFFDBD0)
val TerracottaOnSecondaryContainer = Color(0xFF391408)

val SkyWaterTertiary = Color(0xFF2F6F94)
val SkyWaterContainer = Color(0xFFCBE7F9)

val LightBackground = Color(0xFFF6F7F3)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9EEE6)
val LightOnSurface = Color(0xFF19211B)
val LightOnSurfaceVariant = Color(0xFF4B594F)
val LightOutline = Color(0xFFC6D0C5)

val DarkPrimary = Color(0xFF93D4A8)
val DarkOnPrimary = Color(0xFF09361C)
val DarkPrimaryContainer = Color(0xFF1D472E)
val DarkOnPrimaryContainer = Color(0xFFC4F0D0)

val DarkSecondary = Color(0xFFE9A389)
val DarkOnSecondary = Color(0xFF471B0C)
val DarkSecondaryContainer = Color(0xFF6B3522)
val DarkOnSecondaryContainer = Color(0xFFFFDBD0)

val DarkBackground = Color(0xFF111813)
val DarkSurface = Color(0xFF19221C)
val DarkSurfaceVariant = Color(0xFF26332A)
val DarkOnSurface = Color(0xFFE4ECE5)
val DarkOnSurfaceVariant = Color(0xFFB3C2B6)
val DarkOutline = Color(0xFF435347)

// Semantic status colors
val WaterBlue = Color(0xFF2E86C1)
val FertilizeAmber = Color(0xFFD68910)
val PrunePurple = Color(0xFF7D5BA6)
val SafeGreen = Color(0xFF2E7D4F)
val CautionOrange = Color(0xFFD97706)
val ToxicRed = Color(0xFFC0392B)

private val LightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaSecondaryContainer,
    onSecondaryContainer = TerracottaOnSecondaryContainer,
    tertiary = SkyWaterTertiary,
    tertiaryContainer = SkyWaterContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = ToxicRed
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = Color(0xFF8CC8EC),
    tertiaryContainer = Color(0xFF184561),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFFF8A80)
)

private val FloraTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun FloraHomeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = FloraTypography,
        content = content
    )
}
