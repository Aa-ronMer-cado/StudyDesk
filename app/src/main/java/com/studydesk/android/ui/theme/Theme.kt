package com.studydesk.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TallyColors = lightColorScheme(
    primary = Color(0xFF1B5ED7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4EDFF),
    onPrimaryContainer = Color(0xFF164FAF),
    secondaryContainer = Color(0xFFE7EBF1),
    onSecondaryContainer = Color(0xFF363E4B),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF131821),
    surface = Color.White,
    onSurface = Color(0xFF131821),
    surfaceVariant = Color(0xFFE7EBF1),
    onSurfaceVariant = Color(0xFF525D6E),
    surfaceContainer = Color(0xFFEEF1F7),
    surfaceContainerHigh = Color(0xFFE7EBF1),
    outline = Color(0xFF69758A),
    outlineVariant = Color(0xFFDCE2EB),
    error = Absent,
)

private val TallyDarkColors = darkColorScheme(
    primary = Color(0xFF2F7BFF),
    onPrimary = Color(0xFF030C1B),
    primaryContainer = Color(0xFF172E52),
    onPrimaryContainer = Color(0xFF91BBFF),
    secondaryContainer = Color(0xFF2A2E36),
    onSecondaryContainer = Color(0xFFE2E6EE),
    background = Color.Black,
    onBackground = Color(0xFFF5F7FB),
    surface = Color(0xFF1B1E23),
    onSurface = Color(0xFFF5F7FB),
    surfaceVariant = Color(0xFF2A2E36),
    onSurfaceVariant = Color(0xFFA7AFBE),
    surfaceContainer = Color(0xFF1B1E23),
    surfaceContainerHigh = Color(0xFF242830),
    outline = Color(0xFF7E8797),
    outlineVariant = Color(0xFF333841),
    error = Color(0xFFFFA09C),
)

internal data class StudyPalette(val hero: Color, val success: Color, val pending: Color)

private val LightPalette = StudyPalette(Color(0xFFC4D8FD), Color(0xFF17634A), Color(0xFF7D4A06))
private val DarkPalette = StudyPalette(Color(0xFF102E68), Color(0xFF91DEBB), Color(0xFFF7C46E))
internal val LocalStudyPalette = staticCompositionLocalOf { LightPalette }

internal val StudyCardShape = RoundedCornerShape(24.dp)
internal val StudyPillShape = CircleShape
internal const val StudyMotionMillis = 200

private val TallyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = StudyCardShape,
)

internal val ScreenGutter = 16.dp
internal val SmallGap = 8.dp
internal val MediumGap = 12.dp
internal val SectionGap = 20.dp
internal val TouchTarget = 48.dp
internal val HeaderHeight = 58.dp

@Composable
internal fun TallyTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStudyPalette provides if (darkTheme) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (darkTheme) TallyDarkColors else TallyColors,
            typography = TallyTypography,
            shapes = TallyShapes,
            content = content,
        )
    }
}
