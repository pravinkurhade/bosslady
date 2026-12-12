package com.example.bosslady.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Velvet,
    onPrimary = Ivory,
    primaryContainer = Color(0xFFD7E6DE),
    onPrimaryContainer = VelvetDeep,
    secondary = Gold,
    onSecondary = Color(0xFFFFF8EA),
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Color(0xFF3D2E10),
    tertiary = Color(0xFF6B4E2E),
    onTertiary = Ivory,
    tertiaryContainer = Color(0xFFF0E2CC),
    onTertiaryContainer = Color(0xFF2C2114),
    background = Ivory,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFE6D4),
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3EEE4),
    surfaceContainer = Color(0xFFEBE4D6),
    surfaceContainerHigh = Color(0xFFE4DCCB),
    surfaceContainerHighest = Color(0xFFDDD3BF),
    outline = Color(0xFFD0C2AC),
    outlineVariant = Color(0xFFE4D9C6),
    inverseSurface = VelvetDeep,
    inverseOnSurface = Ivory,
    inversePrimary = GoldBright,
)

private val DarkColors = darkColorScheme(
    primary = GoldOnDark,
    onPrimary = Color(0xFF2A210C),
    primaryContainer = Color(0xFF3A3220),
    onPrimaryContainer = GoldSoft,
    secondary = Color(0xFFD7C4A0),
    onSecondary = Color(0xFF2A2418),
    secondaryContainer = Color(0xFF24382F),
    onSecondaryContainer = Cream,
    tertiary = GoldBright,
    onTertiary = Color(0xFF2A210C),
    tertiaryContainer = Color(0xFF3A3024),
    onTertiaryContainer = GoldSoft,
    background = Night,
    onBackground = Cream,
    surface = NightSurface,
    onSurface = Cream,
    surfaceVariant = Color(0xFF1C2E26),
    onSurfaceVariant = Color(0xFFCDBFA8),
    surfaceContainerLowest = Color(0xFF050C0A),
    surfaceContainerLow = Color(0xFF0C1914),
    surfaceContainer = Color(0xFF12241C),
    surfaceContainerHigh = Color(0xFF1A3026),
    surfaceContainerHighest = Color(0xFF223C30),
    outline = Color(0xFF4A5E54),
    outlineVariant = Color(0xFF2A4036),
    inverseSurface = Cream,
    inverseOnSurface = VelvetDeep,
    inversePrimary = Velvet,
)

private val ShopShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BossLadyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = ShopShapes,
        content = content,
    )
}
