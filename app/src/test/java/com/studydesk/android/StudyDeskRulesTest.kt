package com.studydesk.android

import com.studydesk.android.data.classroom.ClassroomDate
import com.studydesk.android.data.classroom.ClassroomIssue
import com.studydesk.android.data.classroom.ClassroomStatus
import com.studydesk.android.data.classroom.ClassroomTime
import com.studydesk.android.data.classroom.classroomDeadline
import com.studydesk.android.data.classroom.isInsufficientClassroomScope
import com.studydesk.android.data.local.LinkedCourse
import com.studydesk.android.reminders.nextClassReminder
import com.studydesk.android.reminders.taskReminder
import com.studydesk.android.ui.student.googleLink
import com.studydesk.android.ui.student.checklist.TaskStatus
import com.studydesk.android.ui.student.checklist.taskStatus
import com.studydesk.android.ui.student.classes.trackedClassroomCourses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StudyDeskRulesTest {
    @Test
    fun classesReflectTheCurrentAccountsSavedSelectionEvenOffline() {
        val current = LinkedCourse("student", "current", "Computing", "Current term", null, null)
        val older = current.copy(courseId = "older", section = "Previous term")
        val courses = listOf(current.copy(accountId = "other"), current, older)
        val saved = ClassroomStatus(
            accountId = "student", connected = true, issue = ClassroomIssue.Offline, trackedCourseIds = setOf("current"),
        )

        assertEquals(listOf(current), trackedClassroomCourses(courses, saved))
        assertEquals(listOf(older), trackedClassroomCourses(courses, saved.copy(trackedCourseIds = setOf("older"))))
        assertTrue(trackedClassroomCourses(courses, saved.copy(trackedCourseIds = emptySet())).isEmpty())
        assertTrue(trackedClassroomCourses(courses, saved.copy(trackedCourseIds = null)).isEmpty())
    }

    @Test
    fun checklistBadgesDistinguishCompletedOverdueAndUpcomingTasks() {
        val now = 1_000_000L
        val tomorrow = now + 86_400_000L
        assertEquals(TaskStatus.Completed, taskStatus(true, now - 1, now))
        assertEquals(TaskStatus.Overdue, taskStatus(false, now - 1, now))
        assertEquals(TaskStatus.DueSoon, taskStatus(false, now, now))
        assertEquals(TaskStatus.DueSoon, taskStatus(false, tomorrow, now))
        assertEquals(TaskStatus.Pending, taskStatus(false, tomorrow + 1, now))
        assertEquals(TaskStatus.Pending, taskStatus(false, null, now))
    }

    @Test
    fun firstClassroomSyncRequiresAnExplicitSelectionEvenWhenItIsEmpty() {
        val firstConnection = ClassroomStatus(accountId = "student", connected = true)
        assertTrue(firstConnection.needsCourseConfirmation)
        assertNull(firstConnection.confirmedCoursesForRefresh(reconnecting = false))

        val confirmedNone = firstConnection.copy(trackedCourseIds = emptySet())
        assertFalse(confirmedNone.needsCourseConfirmation)
        assertEquals(emptySet<String>(), confirmedNone.confirmedCoursesForRefresh(reconnecting = false))
    }

    @Test
    fun reconnectPausesCourseworkUntilTheSavedSelectionIsConfirmedOrChanged() {
        val saved = ClassroomStatus(
            accountId = "student", connected = true, trackedCourseIds = setOf("current", "older-active"),
        )
        assertNull(saved.confirmedCoursesForRefresh(reconnecting = true))
        val pending = saved.copy(courseConfirmationPending = true)
        assertTrue(pending.needsCourseConfirmation)
        assertNull(pending.confirmedCoursesForRefresh(reconnecting = false))

        val updated = pending.copy(trackedCourseIds = setOf("current"), courseConfirmationPending = false)
        assertFalse(updated.needsCourseConfirmation)
        assertEquals(setOf("current"), updated.confirmedCoursesForRefresh(reconnecting = false))
    }

    @Test
    fun classroomPermissionDenialsDistinguishMissingScopesFromSchoolPolicy() {
        assertTrue(isInsufficientClassroomScope(403, "Bearer error=\"insufficient_scope\"", null))
        assertTrue(isInsufficientClassroomScope(403, null, """{"reason":"ACCESS_TOKEN_SCOPE_INSUFFICIENT"}"""))
        assertTrue(isInsufficientClassroomScope(403, null, """{"reason":"insufficientPermissions"}"""))
        assertFalse(isInsufficientClassroomScope(403, null, """{"reason":"ClassroomDisabled"}"""))
    }

    @Test
    fun classroomDeadlinesUseUtcAndDateOnlyDefaultsTo2359() {
        val date = ClassroomDate(2026, 12, 7)
        assertEquals(Instant.parse("2026-12-07T21:05:00Z").toEpochMilli(),
            classroomDeadline(date, ClassroomTime(hours = 21, minutes = 5)))
        val default = requireNotNull(classroomDeadline(date, null))
        assertEquals(Instant.parse("2026-12-07T23:59:00Z").toEpochMilli(), default)
        assertEquals(LocalDate.of(2026, 12, 8), Instant.ofEpochMilli(default).atZone(ZoneId.of("Asia/Manila")).toLocalDate())
        assertNull(classroomDeadline(null, null))
    }

    @Test
    fun deadlineChangesRescheduleAndCompletionOrRemovingADateCancel() {
        val now = Instant.parse("2026-12-07T10:00:00Z")
        val due = now.plusSeconds(3600)
        assertEquals(due.minusSeconds(900), taskReminder(now, due.toEpochMilli(), false, 15))
        assertEquals(due.plusSeconds(2700), taskReminder(now, due.plusSeconds(3600).toEpochMilli(), false, 15))
        assertEquals(due.minusSeconds(1800), taskReminder(now, due.toEpochMilli(), false, 30))
        assertEquals(due.minusSeconds(7200), taskReminder(now, due.toEpochMilli(), false, 120))
        assertNull(taskReminder(due, due.toEpochMilli(), false, 15))
        assertNull(taskReminder(now, due.toEpochMilli(), true, 15))
        assertNull(taskReminder(now, null, false, 15))
    }

    @Test
    fun classRemindersUseCampusTimeAndRollOverToNextWeek() {
        val monday = Instant.parse("2026-12-06T22:00:00Z")
        val alarm = Instant.parse("2026-12-06T22:45:00Z")
        assertEquals(alarm, nextClassReminder(monday, weekday = 1, startsAt = 7 * 60, lead = 15))
        assertEquals(alarm.plusSeconds(7 * 86_400L), nextClassReminder(alarm, 1, 7 * 60, 15))
        assertEquals(alarm.plusSeconds(600), nextClassReminder(monday, 1, 7 * 60 + 10, 15))
    }

    @Test
    fun onlyValidGoogleHostsAndMeetingPathsAreAccepted() {
        val link = "https://meet.google.com/abc-defg-hij?authuser=1"
        assertEquals(link, googleLink(link, meet = true))
        assertNull(googleLink("https://meet.google.com.example.com/abc-defg-hij", meet = true))
        assertNull(googleLink("https://someone@meet.google.com/abc-defg-hij", meet = true))
        assertNull(googleLink("http://meet.google.com/abc-defg-hij", meet = true))
        assertNull(googleLink("https://meet.google.com/landing", meet = true))
        assertNull(googleLink("https://www.google.com"))
    }
}
