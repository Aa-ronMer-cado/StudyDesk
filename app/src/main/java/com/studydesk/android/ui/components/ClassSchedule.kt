package com.studydesk.android.ui.components

import com.studydesk.android.data.local.Subject
import com.studydesk.android.data.local.WeeklyMeeting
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
