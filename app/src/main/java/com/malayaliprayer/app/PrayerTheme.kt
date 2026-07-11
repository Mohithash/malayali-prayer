package com.malayaliprayer.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightPrayerColors = lightColorScheme(
    primary = Color(0xFF0C866C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF5EA),
    onPrimaryContainer = Color(0xFF053C30),
    secondary = Color(0xFF2A68E8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE8FF),
    onSecondaryContainer = Color(0xFF11306C),
    tertiary = Color(0xFF1292A3),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1F3F7),
    onTertiaryContainer = Color(0xFF053C44),
    background = Color(0xFFF4F8FB),
    onBackground = Color(0xFF15212A),
    surface = Color(0xFFF4F8FB),
    onSurface = Color(0xFF15212A),
    surfaceVariant = Color(0xFFDCE5EC),
    onSurfaceVariant = Color(0xFF41505A),
    outline = Color(0xFF73828C),
    outlineVariant = Color(0xFFC6D0D7),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEEF4F7),
    surfaceContainer = Color(0xFFE8EFF3),
    surfaceContainerHigh = Color(0xFFE1E9EE),
    surfaceContainerHighest = Color(0xFFDCE5EB),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkPrayerColors = darkColorScheme(
    primary = Color(0xFF7CE5C5),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF075443),
    onPrimaryContainer = Color(0xFFB0F7E0),
    secondary = Color(0xFFB6C8FF),
    onSecondary = Color(0xFF17316A),
    secondaryContainer = Color(0xFF284998),
    onSecondaryContainer = Color(0xFFE0E8FF),
    tertiary = Color(0xFF8CDEEA),
    onTertiary = Color(0xFF003741),
    tertiaryContainer = Color(0xFF005A68),
    onTertiaryContainer = Color(0xFFB2F0F8),
    background = Color(0xFF09131A),
    onBackground = Color(0xFFDCE6EC),
    surface = Color(0xFF09131A),
    onSurface = Color(0xFFDCE6EC),
    surfaceVariant = Color(0xFF3C4A54),
    onSurfaceVariant = Color(0xFFBECAD3),
    outline = Color(0xFF8997A1),
    outlineVariant = Color(0xFF32414A),
    surfaceContainerLowest = Color(0xFF050C11),
    surfaceContainerLow = Color(0xFF111B22),
    surfaceContainer = Color(0xFF16212A),
    surfaceContainerHigh = Color(0xFF1F2B34),
    surfaceContainerHighest = Color(0xFF283640),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

internal data class PrayerSemanticColors(
    val completed: Color,
    val missed: Color,
    val upcoming: Color,
    val current: Color
)

internal val LocalPrayerSemanticColors = staticCompositionLocalOf {
    PrayerSemanticColors(Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified)
}

private val PrayerTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 46.sp,
        lineHeight = 52.sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val PrayerShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
)

@Composable
internal fun PrayerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkPrayerColors else LightPrayerColors
    val semanticColors = if (dark) {
        PrayerSemanticColors(
            completed = Color(0xFF76E0C2),
            missed = Color(0xFFFFB4AB),
            upcoming = Color(0xFFADC7FF),
            current = Color(0xFF84D7E5)
        )
    } else {
        PrayerSemanticColors(
            completed = Color(0xFF0C866C),
            missed = Color(0xFFB3261E),
            upcoming = Color(0xFF2A68E8),
            current = Color(0xFF1292A3)
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalPrayerSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = PrayerTypography,
            shapes = PrayerShapes,
            content = content
        )
    }
}
