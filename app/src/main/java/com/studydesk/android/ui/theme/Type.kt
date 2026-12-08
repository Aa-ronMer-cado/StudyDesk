package com.studydesk.android.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studydesk.android.R

internal val Wordmark = TextStyle(
    fontFamily = FontFamily(Font(R.font.tac_one)),
    fontSize = 24.sp,
    lineHeight = 30.sp,
)

@OptIn(ExperimentalTextApi::class)
internal val DashboardText = TextStyle(
    fontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        FontFamily(
            listOf(
                FontWeight.ExtraLight, FontWeight.Normal, FontWeight.Medium,
                FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold,
            ).map { weight ->
                Font(
                    R.font.inter_variable,
                    weight,
                    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
                )
            },
        )
    } else {
        FontFamily.SansSerif
    },
)

internal val WeeklyScheduleLabel = DashboardText.copy(fontWeight = FontWeight.Medium)

private fun inter(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    DashboardText.copy(fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

internal val TallyTypography = Typography(
    displaySmall = inter(44, 47, FontWeight.ExtraBold).copy(letterSpacing = (-1.5).sp),
    headlineLarge = inter(36, 40, FontWeight.Bold).copy(letterSpacing = (-1).sp),
    headlineSmall = inter(24, 30, FontWeight.Bold),
    titleLarge = inter(20, 26, FontWeight.Bold),
    titleMedium = inter(16, 22, FontWeight.SemiBold),
    titleSmall = inter(14, 20, FontWeight.SemiBold),
    bodyLarge = inter(16, 24),
    bodyMedium = inter(14, 20),
    bodySmall = inter(12, 17),
    labelLarge = inter(13, 18, FontWeight.SemiBold),
    labelMedium = inter(11, 16, FontWeight.Medium),
    labelSmall = inter(10, 14, FontWeight.Medium),
)
