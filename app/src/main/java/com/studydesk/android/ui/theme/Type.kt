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

private val Poppins = FontFamily(
    Font(R.font.poppins_regular),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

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
                FontWeight.SemiBold, FontWeight.ExtraBold,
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

private fun poppins(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Poppins, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

internal val TallyTypography = Typography(
    headlineSmall = poppins(24, 32, FontWeight.Bold),
    titleLarge = poppins(18, 24, FontWeight.SemiBold),
    titleMedium = poppins(15, 21, FontWeight.SemiBold),
    titleSmall = poppins(13, 19, FontWeight.SemiBold),
    bodyLarge = poppins(16, 24),
    bodyMedium = poppins(14, 20),
    bodySmall = poppins(12, 17),
    labelLarge = poppins(13, 18, FontWeight.SemiBold),
    labelMedium = poppins(11, 16),
    labelSmall = poppins(10, 14),
)
