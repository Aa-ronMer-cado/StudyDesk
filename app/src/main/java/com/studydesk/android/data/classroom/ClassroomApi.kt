package com.studydesk.android.data.classroom

import androidx.room.withTransaction
import com.studydesk.android.data.local.ClassroomCourse
import com.studydesk.android.data.local.ClassroomWork
import com.studydesk.android.data.local.TallyDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import javax.net.ssl.HttpsURLConnection

@Serializable internal data class ClassroomDate(val year: Int, val month: Int, val day: Int)
@Serializable internal data class ClassroomTime(
    val hours: Int = 0, val minutes: Int = 0, val seconds: Int = 0, val nanos: Int = 0,
)

internal fun classroomDeadline(date: ClassroomDate?, time: ClassroomTime?): Long? = date?.let {
    val clock = time?.let { LocalTime.of(it.hours, it.minutes, it.seconds, it.nanos) } ?: LocalTime.of(23, 59)
    LocalDate.of(it.year, it.month, it.day).atTime(clock).toInstant(ZoneOffset.UTC).toEpochMilli()
}

private val classroomJson = Json { ignoreUnknownKeys = true }
private const val ClassroomEndpoint = "https://classroom.googleapis.com/v1"
private const val UserInfoEndpoint = "https://www.googleapis.com/oauth2/v3/userinfo"

@Serializable private data class GoogleAccount(val sub: String)
@Serializable private data class RemoteCourse(
    val id: String, val name: String, val section: String? = null, val alternateLink: String? = null,
)
@Serializable private data class RemoteWork(
    val id: String, val title: String, val updateTime: String, val alternateLink: String? = null,
    val dueDate: ClassroomDate? = null, val dueTime: ClassroomTime? = null,
)
@Serializable private data class CoursesPage(val courses: List<RemoteCourse> = emptyList(), val nextPageToken: String? = null)
@Serializable private data class WorkPage(val courseWork: List<RemoteWork> = emptyList(), val nextPageToken: String? = null)

internal class ClassroomHttpError(val code: Int, val insufficientScope: Boolean = false) : IOException()

internal fun isInsufficientClassroomScope(code: Int, challenge: String?, body: String?): Boolean =
    code == 403 && (challenge.orEmpty().contains("insufficient_scope", ignoreCase = true) ||
        body.orEmpty().contains("ACCESS_TOKEN_SCOPE_INSUFFICIENT") ||
        body.orEmpty().contains("\"insufficientPermissions\""))

internal class ClassroomApi(
    private val token: String,
    private val fetch: suspend (String, String) -> String = ::readGoogleResource,
) {
    suspend fun identify(): String =
        classroomJson.decodeFromString<GoogleAccount>(fetch(UserInfoEndpoint, token)).sub.also {
            check(it.isNotBlank())
        }

    suspend fun courses(account: String): List<ClassroomCourse> =
        pages("$ClassroomEndpoint/courses?studentId=me&courseStates=ACTIVE&fields=nextPageToken,courses(id,name,section,alternateLink)") { body ->
            val page = classroomJson.decodeFromString<CoursesPage>(body)
            page.courses.map { ClassroomCourse(account, it.id, it.name, it.section, it.alternateLink) } to page.nextPageToken
        }

    suspend fun coursework(course: ClassroomCourse): List<ClassroomWork> =
        pages("$ClassroomEndpoint/courses/" + encode(course.courseId) +
            "/courseWork?courseWorkStates=PUBLISHED&fields=nextPageToken,courseWork(id,title,updateTime,dueDate,dueTime,alternateLink)") { body ->
            val page = classroomJson.decodeFromString<WorkPage>(body)
            page.courseWork.map {
                ClassroomWork(accountId = course.accountId, courseId = course.courseId, workId = it.id,
                    title = it.title, updatedAt = it.updateTime, dueAt = classroomDeadline(it.dueDate, it.dueTime),
                    link = it.alternateLink)
            } to page.nextPageToken
        }

    private suspend fun <T> pages(url: String, decode: (String) -> Pair<List<T>, String?>): List<T> {
        val results = mutableListOf<T>()
        val seen = mutableSetOf<String>()
        var next: String? = null
        do {
            val pageUrl = next?.let { url + "&pageToken=" + encode(it) } ?: url
            val (items, cursor) = decode(fetch(pageUrl, token))
            results += items
            next = cursor?.takeIf(String::isNotBlank)
            check(next == null || seen.add(next))
        } while (next != null)
        return results
    }
}

private fun encode(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

private suspend fun readGoogleResource(url: String, token: String): String = withContext(Dispatchers.IO) {
    val request = URL(url).openConnection() as HttpsURLConnection
    try {
        request.instanceFollowRedirects = false
        request.connectTimeout = 15_000
        request.readTimeout = 20_000
        request.setRequestProperty("Authorization", "Bearer $token")
        request.setRequestProperty("Accept", "application/json")
        val code = request.responseCode
        if (code != 200) {
            val insufficientScope = code == 403 && isInsufficientClassroomScope(
                code, request.getHeaderField("WWW-Authenticate"),
                request.errorStream?.bufferedReader()?.use { it.readText() },
            )
            throw ClassroomHttpError(code, insufficientScope)
        }
        request.inputStream.bufferedReader().use { it.readText() }
    } finally {
        request.disconnect()
    }
}

internal suspend fun TallyDatabase.refreshCourseCatalog(
    account: String, api: ClassroomApi, trackedCourseIds: Set<String>,
): List<ClassroomCourse> {
    val courses = api.courses(account)
    withTransaction {
        val dao = studyTaskDao()
        dao.deactivateCourses(account)
        dao.upsertCourses(courses)
    }
    return courses.filter { it.courseId in trackedCourseIds }
}

internal suspend fun TallyDatabase.refreshCoursework(course: ClassroomCourse, api: ClassroomApi) {
    val work = api.coursework(course)
    withTransaction {
        val dao = studyTaskDao()
        dao.markWorkUnavailable(course.accountId, course.courseId)
        dao.insertWork(work)
        work.forEach {
            dao.updateWork(it.accountId, it.courseId, it.workId, it.title, it.updatedAt, it.dueAt, it.link)
        }
    }
}
