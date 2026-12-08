package com.studydesk.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.constrainHeight
import com.studydesk.android.R
import com.studydesk.android.ui.theme.*

@Composable
internal fun DashboardHomeContent(onClasses: () -> Unit, content: @Composable (compact: Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 590.dp
        Layout(content = {
            Column(Modifier.fillMaxWidth().padding(top = if (compact) 4.dp else 9.dp, bottom = 8.dp)) {
                content(compact)
                DashboardWeeklySchedule(onClasses, Modifier.padding(top = 12.dp))
            }
        }) { measurables, constraints ->
            // Measure the complete dashboard before fitting it into a particularly short viewport.
            val page = measurables.single().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            val height = constraints.constrainHeight(page.height)
            layout(page.width, height) {
                if (page.height <= height) {
                    page.placeRelative(0, 0)
                } else {
                    val scale = height.toFloat() / page.height
                    page.placeRelativeWithLayer(0, 0) {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DashboardBrandHeader(onNotifications: () -> Unit) {
    Box(Modifier.padding(top = 10.dp)) {
        ScreenHeader(
            title = stringResource(R.string.app_name),
            leading = { Icon(painterResource(R.drawable.study_notification_icon), null, Modifier.size(27.dp),
                tint = MaterialTheme.colorScheme.primary) },
            trailing = {
                IconButton(onClick = onNotifications) {
                    Icon(painterResource(R.drawable.dashboard_bell), stringResource(R.string.notifications), Modifier.size(20.dp))
                }
            },
            wordmarkStyle = MaterialTheme.typography.titleLarge,
            contentPadding = PaddingValues(start = 12.dp),
        )
    }
}

@Composable
internal fun DashboardGreeting(
    name: String?,
    hour: Int?,
    classCount: Int?,
    compact: Boolean,
    teacher: Boolean = false,
    avatar: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = when {
            teacher -> if (compact) 76.dp else 114.dp
            compact -> 92.dp
            else -> 165.dp
        })
            .padding(start = if (teacher) 18.dp else 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(if (teacher) 19.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (teacher) 8.dp else 7.dp)) {
            val title = when {
                name != null && hour != null -> {
                    val greeting = when (hour) {
                        in 0..11 -> R.string.good_morning
                        in 12..17 -> R.string.good_afternoon
                        else -> R.string.good_evening
                    }
                    stringResource(greeting, name)
                }
                teacher -> stringResource(R.string.teacher)
                else -> stringResource(R.string.student_dashboard)
            }
            Text(title, color = MaterialTheme.colorScheme.onBackground,
                style = DashboardText,
                fontSize = if (teacher) 18.sp else 20.sp,
                lineHeight = if (teacher) 22.sp else 25.sp,
                fontWeight = if (teacher) FontWeight.SemiBold else FontWeight.Medium)
            if (classCount != null) {
                Text(
                    pluralStringResource(R.plurals.student_classes_today, classCount, classCount),
                    color = MaterialTheme.colorScheme.onBackground, fontSize = if (teacher) 10.sp else 12.sp,
                    style = DashboardText, fontWeight = FontWeight.ExtraLight, lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
internal fun DashboardHeading(title: String, modifier: Modifier = Modifier, small: Boolean = false) {
    Text(
        title, modifier.semantics { heading() }, color = MaterialTheme.colorScheme.onBackground, style = DashboardText,
        fontWeight = FontWeight.ExtraBold, fontSize = if (small) 13.sp else 19.sp,
        lineHeight = if (small) 16.sp else 23.sp,
    )
}

@Composable
private fun DashboardWeeklySchedule(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(horizontal = SectionGap),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, DashboardCardLine),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                Art(R.drawable.dashboard_week_calendar_background, Modifier.matchParentSize())
                Art(R.drawable.dashboard_week_calendar, Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.dashboard_weekly_schedule), color = Ink,
                    style = DashboardText, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.dashboard_weekly_schedule_subtitle), color = Muted,
                    style = DashboardText, fontSize = 11.sp, lineHeight = 13.sp)
            }
            Art(R.drawable.dashboard_week_chevron, Modifier.size(27.dp))
        }
    }
}
