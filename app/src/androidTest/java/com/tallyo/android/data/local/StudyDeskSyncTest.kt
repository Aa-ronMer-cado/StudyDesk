package com.tallyo.android.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tallyo.android.data.classroom.ClassroomApi
import com.tallyo.android.data.classroom.refreshCourses
import com.tallyo.android.data.classroom.refreshCoursework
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
            val courses = db.refreshCourses("student-a", api)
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
            val firstImport = dao.observeTasks("student-a").first()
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
                assertEquals(listOf("Assignment", "Other"), dao.observeTasks("student-a").first().map(StudyTask::title))
            }

            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> workPage("Revised", day = 8) })
            val revised = dao.observeTasks("student-a").first().single()
            assertEquals(first.id, revised.id)
            assertEquals(FixtureSubjectId, revised.subjectId)
            assertEquals(Instant.parse("2026-12-08T23:59:00Z").toEpochMilli(), revised.dueAt)
            assertTrue(revised.completed)
            assertTrue(dao.observeTasks("student-b").first().isEmpty())

            db.refreshCourses("student-a", api)
            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> workPage("Revised") })
            val undated = dao.observeTasks("student-a").first().single()
            assertNull(undated.dueAt)
            assertTrue(undated.completed)
            assertEquals(FixtureSubjectId, undated.subjectId)

            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> "{}" })
            assertTrue(dao.observeTasks("student-a").first().isEmpty())
            db.refreshCoursework(course, ClassroomApi("fixture") { _, _ -> workPage("Restored") })
            assertTrue(dao.observeTasks("student-a").first().single().completed)

            dao.unlinkCourse("student-a", "course")
            assertNull(dao.observeTasks("student-a").first().single().subjectId)
            db.refreshCourses("student-a", ClassroomApi("fixture") { _, _ -> "{}" })
            assertTrue(dao.observeTasks("student-a").first().isEmpty())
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
                val tasks = db.studyTaskDao().observeTasks(null).first()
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
