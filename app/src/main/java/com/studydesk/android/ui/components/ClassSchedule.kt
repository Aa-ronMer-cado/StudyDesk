package com.studydesk.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.studydesk.android.R
import com.studydesk.android.data.local.Subject
import com.studydesk.android.data.local.WeeklyMeeting
import com.studydesk.android.ui.theme.Late
import com.studydesk.android.ui.theme.Muted
import com.studydesk.android.ui.theme.Present
import com.studydesk.android.ui.theme.Sand
import java.time.LocalDateTime

data class ScheduledClass(val subject: Subject, val meeting: WeeklyMeeting) {
    val key: String get() = "${subject.id}:${meeting.weekday}:${meeting.startsAt}"
}

enum class ClassStatus { Ongoing, Upcoming, Done }

data class TodayClass(val scheduled: ScheduledClass, val status: ClassStatus)

internal fun todaysClasses(classes: List<ScheduledClass>, now: LocalDateTime): List<TodayClass> {
    val minute = now.hour * 60 + now.minute
    return classes.filter { it.meeting.weekday == now.dayOfWeek.value }
        .map { scheduled ->
            val status = when {
                minute >= scheduled.meeting.endsAt -> ClassStatus.Done
                minute >= scheduled.meeting.startsAt -> ClassStatus.Ongoing
                else -> ClassStatus.Upcoming
            }
            TodayClass(scheduled, status)
        }
        .sortedWith(compareBy({ it.status }, { it.scheduled.meeting.startsAt }, { it.scheduled.subject.code }))
}

@Composable
internal fun ClassStatusPill(status: ClassStatus) {
    when (status) {
        ClassStatus.Ongoing -> StatusPill(stringResource(R.string.student_ongoing), Late)
        ClassStatus.Upcoming -> StatusPill(stringResource(R.string.student_upcoming), Muted, Sand)
        ClassStatus.Done -> StatusPill(stringResource(R.string.done), Present)
    }
}
