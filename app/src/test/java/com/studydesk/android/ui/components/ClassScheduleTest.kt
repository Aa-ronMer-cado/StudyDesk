package com.studydesk.android.ui.components

import com.studydesk.android.data.local.Subject
import com.studydesk.android.data.local.WeeklyMeeting
import com.studydesk.android.ui.student.dashboard.studentSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ClassScheduleTest {
    private val monday = LocalDateTime.of(2026, 11, 23, 0, 0)
    private val weekly = listOf(
        meeting(4, 13 * 60 + 30, 15 * 60),
        meeting(2, 8 * 60 + 30, 10 * 60),
        meeting(1, 7 * 60, 8 * 60 + 30),
        meeting(5, 7 * 60, 8 * 60 + 30, weekday = 2),
        meeting(3, 12 * 60, 13 * 60 + 30),
    )

    @Test
    fun studentDashboardGroupsTodaysClassesByStatusAndKeepEachGroupChronological() {
        val now = monday.withHour(12)
        val expected = listOf(
            3L to ClassStatus.Ongoing,
            4L to ClassStatus.Upcoming,
            1L to ClassStatus.Done,
            2L to ClassStatus.Done,
        )

        val student = studentSchedule(weekly, now)
        assertEquals(expected, student.today.courseStatuses())
        assertEquals(weekly, student.weekly)
    }

    @Test
    fun statusesAndOrderingChangeAtTheExactClassBoundary() {
        val transition = monday.withHour(13).withMinute(30)
        val before = todaysClasses(weekly, transition.minusMinutes(1)).courseStatuses()
        val atBoundary = todaysClasses(weekly, transition).courseStatuses()
        val after = todaysClasses(weekly, transition.withHour(15).withMinute(0)).courseStatuses()

        assertEquals(3L to ClassStatus.Ongoing, before.first())
        assertEquals(4L to ClassStatus.Ongoing, atBoundary.first())
        assertEquals(3L to ClassStatus.Done, atBoundary.last())
        assertEquals(listOf(1L, 2L, 3L, 4L).map { it to ClassStatus.Done }, after)
    }

    @Test
    fun midnightReplacesYesterdaysMeetingsAndADayWithoutClassesIsEmpty() {
        assertEquals(listOf(5L to ClassStatus.Upcoming), todaysClasses(weekly, monday.plusDays(1)).courseStatuses())
        assertEquals(emptyList<TodayClass>(), todaysClasses(weekly, monday.plusDays(2)))
    }

    private fun List<TodayClass>.courseStatuses() = map { it.scheduled.subject.id to it.status }

    private fun meeting(id: Long, start: Int, end: Int, weekday: Int = 1) = ScheduledClass(
        Subject(id, "CS$id", "Computing", "A", weekday, start, end),
        WeeklyMeeting(id, weekday, start, end, "103", "Instructor"),
    )
}
