package com.tallyo.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TallyColors = lightColorScheme(
    primary = Maroon,
    onPrimary = Cream,
    primaryContainer = Sand,
    onPrimaryContainer = Maroon,
    secondary = Teal,
    onSecondary = CardWhite,
    secondaryContainer = Sand,
    onSecondaryContainer = Ink,
    background = Cream,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = Muted,
    outline = Muted,
    outlineVariant = Line,
    error = Absent,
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
internal fun TallyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TallyColors,
        typography = TallyTypography,
        shapes = TallyShapes,
        content = content,
    )
}
