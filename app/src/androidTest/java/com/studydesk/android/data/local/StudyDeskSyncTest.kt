package com.studydesk.android.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studydesk.android.data.classroom.ClassroomApi
import com.studydesk.android.data.classroom.ClassroomStatus
import com.studydesk.android.data.classroom.refreshCourseCatalog
import com.studydesk.android.data.classroom.refreshCoursework
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class StudyDeskSyncTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun fullPagesUpdateLocalCacheAndPreserveCompletionAndMappings() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, TallyDatabase::class.java).build().useDatabase { db ->
            db.insertTimetableFixture()
            val dao = db.studyTaskDao()
            val api = ClassroomApi("fixture") { url, _ ->
                when {
                    url.contains("pageToken=next%2Bpage") -> """{"courses":[{"id":"other","name":"Other course"}]}"""
                    url.contains("courses?studentId=me&courseStates=ACTIVE") ->
                        """{"courses":[{"id":"course","name":"Mobile Computing","alternateLink":"https://classroom.google.com/c/fixture"}],"nextPageToken":"next+page"}"""
                    else -> error("Unexpected fixture URL")
                }
            }
            val tracked = setOf("course", "other")
            val courses = db.refreshCourseCatalog("student-a", api, tracked)
            assertEquals(listOf("course", "other"), courses.map { it.courseId })
            val course = courses.first()
            assertEquals("https://classroom.google.com/c/fixture", dao.observeCourses("student-a").first().first().link)
            val bothPages = ClassroomApi("fixture") { url, _ ->
                check(url.contains("courseWorkStates=PUBLISHED"))
                if (url.contains("pageToken=next")) workPage("Other", id = "2")
                else workPage("Assignment", day = 7, next = true)
            }
            db.refreshCoursework(course, bothPages)
            db.refreshCoursework(course, bothPages)
            val firstImport = dao.observeTasks("student-a", tracked.toList()).first()
            assertEquals(2, firstImport.size)
            assertEquals("Mobile Computing", firstImport.first().subjectName)
            val first = firstImport.first()
            assertEquals(Instant.parse("2026-12-07T23:59:00Z").toEpochMilli(), first.dueAt)
            dao.linkCourse(ClassroomLink("student-a", "course", FixtureSubjectId))
            dao.completeCoursework(first.id.substringAfter('/').toLong(), "student-a", true)

            val incompleteFetch = ClassroomApi("fixture") { url, _ ->
                if (url.contains("pageToken=")) throw IOException("Simulated connection drop")
                workPage("Uncommitted", day = 8, next = true)
            }
            try {
                db.refreshCoursework(course, incompleteFetch)
                fail("Expected second-page failure")
            } catch (_: IOException) {
                assertEquals(listOf("Assignment", "Other"), dao.observeTasks("student-a", tracked.toList()).first().map(StudyTask::title))
            }

            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> workPage("Revised", day = 8) })
            val revised = dao.observeTasks("student-a", tracked.toList()).first().single()
            assertEquals(first.id, revised.id)
            assertEquals(FixtureSubjectId, revised.subjectId)
            assertEquals(Instant.parse("2026-12-08T23:59:00Z").toEpochMilli(), revised.dueAt)
            assertTrue(revised.completed)
            assertTrue(dao.observeTasks("student-b", tracked.toList()).first().isEmpty())

            db.refreshCourseCatalog("student-a", api, tracked)
            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> workPage("Revised") })
            val undated = dao.observeTasks("student-a", tracked.toList()).first().single()
            assertNull(undated.dueAt)
            assertTrue(undated.completed)
            assertEquals(FixtureSubjectId, undated.subjectId)

            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> "{}" })
            assertTrue(dao.observeTasks("student-a", tracked.toList()).first().isEmpty())
            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> workPage("Restored") })
            assertTrue(dao.observeTasks("student-a", tracked.toList()).first().single().completed)

            dao.unlinkCourse("student-a", "course")
            assertNull(dao.observeTasks("student-a", tracked.toList()).first().single().subjectId)
            db.refreshCourseCatalog("student-a", ClassroomApi("fixture") { _, _ -> "{}" }, tracked)
            assertTrue(dao.observeTasks("student-a", tracked.toList()).first().isEmpty())
        }
    }

    @Test
    fun firstSyncAndReconnectWaitForConfirmationAndExcludeUncheckedCoursework() = runBlocking {
        Room.inMemoryDatabaseBuilder(context, TallyDatabase::class.java).build().useDatabase { db ->
            val account = "student-a"
            val recent = setOf("recent")
            val both = recent + "older"
            val requests = mutableListOf<String>()
            val api = ClassroomApi("fixture") { url, _ ->
                when {
                    url.contains("courses?studentId=me&courseStates=ACTIVE") ->
                        """{"courses":[{"id":"recent","name":"Computing","section":"Current term"},{"id":"older","name":"Computing","section":"Previous term"}]}"""
                    else -> url.substringAfter("/courses/").substringBefore('/').let { id ->
                        requests += id
                        workPage("$id assignment", day = 7)
                    }
                }
            }
            val dao = db.studyTaskDao()
            suspend fun refresh(status: ClassroomStatus, reconnecting: Boolean = false) {
                val selected = status.confirmedCoursesForRefresh(reconnecting).orEmpty()
                db.refreshCourseCatalog(account, api, selected).forEach { db.refreshCoursework(it, api) }
            }
            suspend fun activeTasks(ids: Set<String>) = dao.observeTasks(account, ids.toList()).first()

            val pending = ClassroomStatus(accountId = account, connected = true, courseConfirmationPending = true)
            refresh(pending, reconnecting = true)
            assertEquals(setOf("Current term", "Previous term"), dao.observeCourses(account).first().map { it.section }.toSet())
            assertTrue(requests.isEmpty())
            assertTrue(activeTasks(emptySet()).isEmpty())

            val confirmed = pending.copy(trackedCourseIds = recent, courseConfirmationPending = false)
            refresh(confirmed)
            assertEquals(listOf("recent"), requests)
            assertEquals("recent assignment", activeTasks(recent).single().title)

            val previous = confirmed.copy(trackedCourseIds = both)
            refresh(previous)
            val older = activeTasks(both).single { it.title == "older assignment" }
            dao.completeCoursework(older.id.substringAfter('/').toLong(), account, true)
            requests.clear()

            refresh(previous, reconnecting = true)
            refresh(previous.copy(courseConfirmationPending = true))
            assertTrue(requests.isEmpty())
            refresh(confirmed)
            assertEquals(listOf("recent"), requests)
            assertEquals("recent assignment", activeTasks(recent).single().title)

            refresh(previous)
            val restored = activeTasks(both).single { it.title == "older assignment" }
            assertEquals(older.id, restored.id)
            assertTrue(restored.completed)
        }
    }

    @Test
    fun localCompletionAndMeetLinkSurviveReopenWithoutAClassroomAccount() = runBlocking {
        val name = "study-task-test-" + UUID.randomUUID() + ".db"
        try {
            Room.databaseBuilder(context, TallyDatabase::class.java, name).build().useDatabase { db ->
                db.insertTimetableFixture()
                val dao = db.studyTaskDao()
                dao.insertPersonal(PersonalTask("one", "My task", FixtureSubjectId, null))
                dao.insertPersonal(PersonalTask("unfiled", "Personal task", null, null))
                dao.completePersonal("one", true)
                dao.editPersonal("one", "Renamed task", FixtureSubjectId, 123)
                dao.setMeetUrl(FixtureSubjectId, "https://meet.google.com/abc-defg-hij")
            }
            Room.databaseBuilder(context, TallyDatabase::class.java, name).build().useDatabase { db ->
                val tasks = db.studyTaskDao().observeTasks(null, emptyList()).first()
                val task = tasks.single { it.id == "personal/one" }
                assertNull(tasks.single { it.id == "personal/unfiled" }.subjectId)
                assertEquals("Renamed task", task.title)
                assertEquals(123L, task.dueAt)
                assertTrue(task.completed)
                assertEquals("https://meet.google.com/abc-defg-hij",
                    db.studentDao().observeClasses(DefaultStudentId).first().single().meetUrl)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private fun workPage(title: String, day: Int? = null, id: String = "1", next: Boolean = false): String {
        val row = org.json.JSONObject().put("id", id).put("title", title).put("updateTime", "2026-12-06T07:00:00Z")
        if (day != null) row.put("dueDate", org.json.JSONObject().put("year", 2026).put("month", 12).put("day", day))
        val page = org.json.JSONObject().put("courseWork", org.json.JSONArray().put(row))
        if (next) page.put("nextPageToken", "next")
        return page.toString()
    }

    private inline fun TallyDatabase.useDatabase(block: (TallyDatabase) -> Unit) {
        try {
            block(this)
        } finally {
            close()
        }
    }

    private suspend fun TallyDatabase.insertTimetableFixture() {
        academicCatalogDao().insertStudent(defaultStudent)
        openHelper.writableDatabase.execSQL("""
            INSERT INTO subjects (id, code, name, section, weekday, startsAt, endsAt)
            VALUES ($FixtureSubjectId, 'CS 312', 'Mobile Computing', '', 1, 420, 510)
        """.trimIndent())
        openHelper.writableDatabase.execSQL(
            "INSERT INTO enrollments (subjectId, studentId) VALUES (?, ?)", arrayOf(FixtureSubjectId, DefaultStudentId),
        )
    }
}

private const val FixtureSubjectId = 10001L
