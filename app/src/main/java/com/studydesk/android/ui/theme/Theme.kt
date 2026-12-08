package com.studydesk.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TallyColors = lightColorScheme(
    primary = Color(0xFF0057D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E7FF),
    onPrimaryContainer = Color(0xFF093572),
    secondary = Color(0xFF3B5E8E),
    secondaryContainer = Color(0xFFD7E7FF),
    onSecondaryContainer = Color(0xFF093572),
    background = Color(0xFFEDF4FC),
    onBackground = Color(0xFF101A35),
    surface = Color(0xFFF7FAFE),
    onSurface = Color(0xFF101A35),
    surfaceVariant = Color(0xFFE2ECF9),
    onSurfaceVariant = Color(0xFF405371),
    outline = Color(0xFF59708F),
    outlineVariant = Color(0xFFBCCDE6),
    error = Absent,
)

private val TallyDarkColors = darkColorScheme(
    primary = Color(0xFF8ABDFF),
    onPrimary = Color(0xFF082449),
    primaryContainer = Color(0xFF163B70),
    onPrimaryContainer = Color(0xFFDAE9FF),
    secondary = Color(0xFF9CBCE5),
    secondaryContainer = Color(0xFF23456C),
    onSecondaryContainer = Color(0xFFD9E9FF),
    background = Color(0xFF0B1018),
    onBackground = Color(0xFFEDF4FF),
    surface = Color(0xFF141E2B),
    onSurface = Color(0xFFEDF4FF),
    surfaceVariant = Color(0xFF1E2F46),
    onSurfaceVariant = Color(0xFFB9CDE8),
    outline = Color(0xFF8FA7C7),
    outlineVariant = Color(0xFF334C69),
)

private val TallyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

internal val ScreenGutter = 16.dp
internal val SmallGap = 8.dp
internal val MediumGap = 12.dp
internal val SectionGap = 20.dp
internal val TouchTarget = 48.dp
internal val HeaderHeight = 58.dp

@Composable
internal fun TallyTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) TallyDarkColors else TallyColors,
        typography = TallyTypography,
        shapes = TallyShapes,
        content = content,
    )
}
