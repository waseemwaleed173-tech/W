package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CinemaGold,
    onPrimary = Color(0xFF1A1100),
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = Color(0xFFFFE0A6),
    secondary = RenderTeal,
    onSecondary = Color(0xFF00201C),
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF0A1D37),
    background = ObsidianBg,
    onBackground = InkLight,
    surface = CharcoalSurface,
    onSurface = InkLight,
    surfaceVariant = StudioCard,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = StudioCard,
    surfaceContainerHigh = StudioElevated,
    outline = HairlineSlate,
    error = AlertCoral,
    onError = Color(0xFF2B040C),
    errorContainer = AlertContainerDark,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val LightColorScheme = lightColorScheme(
    primary = CinemaGoldDark,
    onPrimary = Color.White,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = Color(0xFF451A03),
    secondary = RenderTealDark,
    onSecondary = Color.White,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = Color(0xFF042F2E),
    background = PaperBg,
    onBackground = InkDark,
    surface = PaperSurface,
    onSurface = InkDark,
    surfaceVariant = PaperVariant,
    onSurfaceVariant = InkMutedLight,
    outline = Color(0xFFD6D3C9),
    error = AlertRedDark,
    onError = Color.White
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WaleedStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
