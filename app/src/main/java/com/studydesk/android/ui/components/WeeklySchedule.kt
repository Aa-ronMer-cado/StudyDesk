package com.studydesk.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studydesk.android.R
import com.studydesk.android.ui.theme.CardWhite
import com.studydesk.android.ui.theme.DashboardBackground
import com.studydesk.android.ui.theme.Ink
import com.studydesk.android.ui.theme.WeeklyScheduleCardOutline
import com.studydesk.android.ui.theme.WeeklyScheduleCardTitle
import com.studydesk.android.ui.theme.WeeklyScheduleLabel
import com.studydesk.android.ui.theme.WeeklyScheduleMetadata
import com.studydesk.android.ui.theme.WeeklyScheduleSelected
import com.studydesk.android.ui.theme.WeeklyScheduleTabOutline
import com.studydesk.android.ui.theme.WeeklyScheduleTabText
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private val ScheduleShape = RoundedCornerShape(9.dp)
private val ScheduleSpacing = 18.dp
private val ScheduleShadow = Color.Black.copy(alpha = 0.55f)

@Composable
internal fun WeeklyScheduleScaffold(
    name: String?,
    onBack: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { ScreenHeader(stringResource(R.string.classes), name, onBack) },
        content = content,
    )
}

@Composable
internal fun WeeklySchedule(
    meetings: List<ScheduledClass>,
    emptyMessage: String,
    onSubject: ((Long) -> Unit)? = null,
    subjectContent: (@Composable (ScheduledClass) -> Unit)? = null,
    footer: LazyListScope.() -> Unit = {},
    metadata: @Composable (ScheduledClass) -> String,
) {
    var selectedDay by rememberSaveable { mutableStateOf(DayOfWeek.MONDAY) }
    val meetingsByDay = remember(meetings) {
        meetings.sortedWith(compareBy({ it.meeting.startsAt }, { it.subject.code }))
            .groupBy { DayOfWeek.of(it.meeting.weekday) }
    }
    val dayMeetings = meetingsByDay[selectedDay].orEmpty()
    val listState = key(selectedDay) { rememberLazyListState() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(ScheduleSpacing),
    ) {
        item(key = "schedule-title") {
            Box(Modifier.heightIn(min = 30.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                    stringResource(R.string.weekly_schedule),
                    Modifier.semantics { heading() },
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 20.sp,
                    lineHeight = 30.sp,
                )
            }
        }
        item(key = "schedule-days") {
            WeekdaySelector(selectedDay, onSelect = { selectedDay = it })
        }
        item(key = "schedule-day-title") {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.weekly_schedule_day_classes, selectedDay.displayDay()),
                    Modifier.weight(1f).semantics { heading() },
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 16.sp,
                )
                Text(
                    pluralStringResource(R.plurals.weekly_schedule_class_count, dayMeetings.size, dayMeetings.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = WeeklyScheduleLabel,
                    fontSize = 11.sp,
                )
            }
        }
        if (dayMeetings.isEmpty()) {
            item(key = "schedule-empty") {
                Text(
                    if (meetings.isEmpty()) emptyMessage else stringResource(R.string.weekly_schedule_day_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = WeeklyScheduleLabel,
                    fontSize = 13.sp,
                )
            }
        }
        items(dayMeetings, key = { it.key }) { scheduled ->
            WeeklyScheduleCard(
                title = dashboardCourseTitle(scheduled.subject.code, scheduled.subject.name),
                subtitle = metadata(scheduled),
                onClick = onSubject?.let { select -> { select(scheduled.subject.id) } },
                content = { subjectContent?.invoke(scheduled) },
            )
        }
        footer()
    }
}

@Composable
private fun WeekdaySelector(selectedDay: DayOfWeek, onSelect: (DayOfWeek) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val days = DayOfWeek.entries
        val tabWidth = ((maxWidth - 24.dp) / days.size).coerceAtMost(42.dp)
        val locale = Locale.getDefault()
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            days.forEach { day ->
                val selected = day == selectedDay
                val colors = MaterialTheme.colorScheme
                Box(
                    modifier = Modifier.width(tabWidth).heightIn(min = 48.dp).clip(ScheduleShape)
                        .background(if (selected) colors.primary else colors.surface)
                        .border(1.dp, if (selected) colors.primary else colors.outlineVariant, ScheduleShape)
                        .selectable(selected, role = Role.Tab, onClick = { onSelect(day) })
                        .semantics { contentDescription = day.displayDay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        day.getDisplayName(TextStyle.SHORT, locale).uppercase(locale),
                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                        style = WeeklyScheduleLabel,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyScheduleCard(
    title: String, subtitle: String, onClick: (() -> Unit)?, content: @Composable () -> Unit,
) {
    TallyCard(
        modifier = Modifier.fillMaxWidth()
            .shadow(2.dp, ScheduleShape, ambientColor = ScheduleShadow, spotColor = ScheduleShadow),
        border = MaterialTheme.colorScheme.outlineVariant,
        onClick = onClick,
        elevation = 0.dp,
        shape = ScheduleShape,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(horizontal = 17.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
        ) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, lineHeight = 27.sp)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = WeeklyScheduleLabel, fontSize = 13.sp, lineHeight = 16.sp)
            content()
        }
    }
}
