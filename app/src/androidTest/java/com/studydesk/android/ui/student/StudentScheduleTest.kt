package com.studydesk.android.ui.student

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.studydesk.android.data.local.Subject
import com.studydesk.android.data.local.WeeklyMeeting
import com.studydesk.android.data.repository.StudentData
import com.studydesk.android.ui.components.ClassStatus
import com.studydesk.android.ui.components.ScheduledClass
import com.studydesk.android.ui.components.TodayClass
import com.studydesk.android.ui.student.dashboard.classMeetings
import com.studydesk.android.ui.student.dashboard.studentSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class StudentScheduleTest {
    @Test
    fun classStatusSwitchesAtScheduleBoundariesOnlyOnTheClassDay() {
        val start = LocalDateTime.of(2026, 11, 19, 9, 0)
        val subject = Subject(1, "CS 312", "Mobile Computing", "", 4, 540, 630)
        val meeting = WeeklyMeeting(subject.id, start.dayOfWeek.value, 540, 630, "OL", "Instructor")
        val classes = listOf(ScheduledClass(subject, meeting))
        fun status(at: LocalDateTime) = studentSchedule(classes, at).today.single().status
        assertEquals(ClassStatus.Upcoming, status(start.minusMinutes(1)))
        assertEquals(ClassStatus.Ongoing, status(start))
        assertEquals(ClassStatus.Ongoing, status(start.plusMinutes(89)))
        assertEquals(ClassStatus.Done, status(start.plusMinutes(90)))
        assertEquals(emptyList<TodayClass>(), studentSchedule(classes, start.plusDays(1)).today)
    }

    @Test
    fun weeklyScheduleUsesEveryEnrolledMeetingInChronologicalOrder() {
        val subject = Subject(1, "CS 312", "Mobile Computing", "", 2, 780, 960)
        val tuesday = WeeklyMeeting(subject.id, 2, 780, 960, "LAB 3", "Instructor")
        val thursday = WeeklyMeeting(subject.id, 4, 840, 960, "OL", "Instructor")
        val data = StudentData(
            student = null,
            classes = listOf(subject),
            meetings = listOf(thursday, tuesday, tuesday.copy(subjectId = 2)),
        )
        val weekly = data.classMeetings()
        assertEquals(listOf(ScheduledClass(subject, tuesday), ScheduledClass(subject, thursday)), weekly)

        val now = LocalDateTime.of(2026, 11, 17, 14, 0) // Tuesday, during the first meeting.
        val schedule = studentSchedule(weekly, now)
        assertEquals(listOf(TodayClass(ScheduledClass(subject, tuesday), ClassStatus.Ongoing)), schedule.today)
        assertEquals(emptyList<TodayClass>(), studentSchedule(weekly, now.plusDays(3)).today)
    }
}
