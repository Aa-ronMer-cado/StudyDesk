package com.studydesk.android.ui.student.dashboard

import com.studydesk.android.data.local.Subject
import com.studydesk.android.data.repository.StudentData
import com.studydesk.android.ui.components.ScheduledClass
import com.studydesk.android.ui.components.TodayClass
import com.studydesk.android.ui.components.todaysClasses
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import java.time.LocalDateTime
import com.studydesk.android.reminders.CampusTimeZone
import java.time.temporal.ChronoUnit

internal data class StudentSchedule(
    val now: LocalDateTime,
    val weekly: List<ScheduledClass>,
    val today: List<TodayClass>,
)

internal fun StudentData.classMeetings(): List<ScheduledClass> {
    val subjects = classes.associateBy(Subject::id)
    return meetings.mapNotNull { meeting ->
        subjects[meeting.subjectId]?.let { ScheduledClass(it, meeting) }
    }.sortedWith(compareBy({ it.meeting.weekday }, { it.meeting.startsAt }, { it.subject.code }))
}

internal fun studentSchedule(weekly: List<ScheduledClass>, now: LocalDateTime): StudentSchedule =
    StudentSchedule(now, weekly, todaysClasses(weekly, now))

// Weekly meetings follow campus time.
internal fun currentTime() = flow {
    while (true) {
        val now = LocalDateTime.now(CampusTimeZone)
        emit(now.truncatedTo(ChronoUnit.MINUTES))
        delay(60_000L - now.second * 1_000L - now.nano / 1_000_000L)
    }
}
