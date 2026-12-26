package com.datagasto.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Paleta de marca extraída de DGSTicon.jpeg. */
object Brand {
    val Cyan = Color(0xFF00A8E8)
    val Green = Color(0xFF14D39A)
    val Lime = Color(0xFF5BE07F)
    val Navy = Color(0xFF0B1633)
    val NavyMid = Color(0xFF123A62)
    val Heaven = Color(0xFF57D3FF)
    val Mint = Color(0xFF6BE3B6)
    val Amber = Color(0xFFF5A524)
    val Coral = Color(0xFFF07167)

    val AccentGradient = listOf(Cyan, Green)
    val SoftAccentGradient = listOf(Color(0xFF3CC9F2), Color(0xFF63DF9B))
    val HeroGradient = listOf(Color(0xFF0A1530), Color(0xFF113459), Color(0xFF0D2848))
    val WarningGradient = listOf(Color(0xFFF6A723), Color(0xFFEF6C57))
    val UnlimitedBrush = Brush.horizontalGradient(listOf(Color(0xFF2BB8DE), Color(0xFF3FC6E8)))
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF006C99),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9EEFF),
    onPrimaryContainer = Color(0xFF00293B),
    secondary = Color(0xFF0A876A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2F4E4),
    onSecondaryContainer = Color(0xFF00382A),
    tertiary = Color(0xFF0B7EA6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDEFFF),
    onTertiaryContainer = Color(0xFF003548),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0B1633),
    surface = Color(0xFFFCFDFF),
    onSurface = Color(0xFF0B1633),
    surfaceVariant = Color(0xFFE5ECF5),
    onSurfaceVariant = Color(0xFF4A5A72),
    outline = Color(0xFFB9C6D8),
    outlineVariant = Color(0xFFDCE5F0),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFD),
    surfaceContainer = Color(0xFFEFF4FA),
    surfaceContainerHigh = Color(0xFFE8EFF7),
    surfaceContainerHighest = Color(0xFFE1E9F3),
    inverseSurface = Color(0xFF1B2942),
    inverseOnSurface = Color(0xFFF0F3FA),
    inversePrimary = Color(0xFF57D3FF),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5BD0FF),
    onPrimary = Color(0xFF00344B),
    primaryContainer = Color(0xFF0B4C6B),
    onPrimaryContainer = Color(0xFFC9EEFF),
    secondary = Color(0xFF45DDB4),
    onSecondary = Color(0xFF003829),
    secondaryContainer = Color(0xFF0B5141),
    onSecondaryContainer = Color(0xFFC2F4E4),
    tertiary = Color(0xFF6FD2F5),
    onTertiary = Color(0xFF00364A),
    tertiaryContainer = Color(0xFF0B4C68),
    onTertiaryContainer = Color(0xFFC9EEFF),
    background = Color(0xFF07101F),
    onBackground = Color(0xFFE8F0FB),
    surface = Color(0xFF0C1930),
    onSurface = Color(0xFFE8F0FB),
    surfaceVariant = Color(0xFF172842),
    onSurfaceVariant = Color(0xFF9FB2CC),
    outline = Color(0xFF3A4E6B),
    outlineVariant = Color(0xFF20324D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF050C18),
    surfaceContainerLow = Color(0xFF0A1529),
    surfaceContainer = Color(0xFF0F1E38),
    surfaceContainerHigh = Color(0xFF152643),
    surfaceContainerHighest = Color(0xFF1B2E4E),
    inverseSurface = Color(0xFFE8F0FB),
    inverseOnSurface = Color(0xFF1B2942),
    inversePrimary = Color(0xFF006C99),
    scrim = Color(0xFF000000),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
    ),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun DatagastoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
