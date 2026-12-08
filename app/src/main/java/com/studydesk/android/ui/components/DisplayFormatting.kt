package com.studydesk.android.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.studydesk.android.R
import com.studydesk.android.data.local.Subject
import com.studydesk.android.data.local.WeeklyMeeting
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

internal fun Context.courseTitle(subject: Subject) =
    if (subject.code == subject.name) subject.name else getString(R.string.course_title, subject.code, subject.name)

@Composable
internal fun dashboardCourseTitle(code: String, name: String): String =
    if (code == name) name else stringResource(R.string.dashboard_course_title, code, name)

internal fun Context.schedule(subject: Subject) = getString(
    R.string.course_schedule,
    if (subject.testRole == null) DayOfWeek.of(subject.weekday).displayDay() else getString(R.string.daily_schedule),
    times(subject.startsAt, subject.endsAt),
)

internal fun Context.schedule(meeting: WeeklyMeeting) = getString(
    R.string.class_meeting_schedule,
    DayOfWeek.of(meeting.weekday).displayDay(),
    times(meeting.startsAt, meeting.endsAt),
    roomLabel(meeting.room),
)

internal fun Context.roomLabel(room: String, withRoomPrefix: Boolean = false): String = when (room) {
    "OL", "Online Class" -> getString(R.string.online_class_room)
    "LAB 3" -> room
    else -> if (withRoomPrefix) getString(R.string.student_meeting_room, room) else room
}

internal fun DayOfWeek.displayDay(): String = getDisplayName(TextStyle.FULL, Locale.getDefault())
internal fun Context.times(start: Int, end: Int) = getString(R.string.time_range, time(start), time(end))
internal fun time(value: Int): String = LocalTime.of((value / 60) % 24, value % 60)
    .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
internal fun LocalDate.displayDate(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
