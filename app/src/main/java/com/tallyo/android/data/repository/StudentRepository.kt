package com.tallyo.android.data.repository

import android.content.Context
import android.net.Uri
import com.tallyo.android.data.local.CachedGoogleSession
import com.tallyo.android.data.local.DefaultStudentId
import com.tallyo.android.data.local.ProfilePhotoStore
import com.tallyo.android.data.local.Student
import com.tallyo.android.data.local.Subject
import com.tallyo.android.data.local.TallyDatabase
import com.tallyo.android.data.local.WeeklyMeeting
import com.tallyo.android.data.local.academicSubjectIds
import com.tallyo.android.data.local.seedAcademicCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class StudentData(
    val student: Student?,
    val classes: List<Subject>,
    val meetings: List<WeeklyMeeting>,
)

internal class StudentRepository(
    context: Context,
) {
    private val cachedSession = CachedGoogleSession(context)
    private val database = TallyDatabase.get(context)
    private val photos = ProfilePhotoStore(context.applicationContext, "student-photos")
    private val dao = database.studentDao()

    private suspend fun studentId(): String {
        val previousId = cachedSession.readStudentId()
        return previousId?.takeIf { dao.observeStudent(it).first() != null } ?: DefaultStudentId
    }

    val data = flow {
        database.seedAcademicCatalog()
        val id = studentId()
        emitAll(combine(
            dao.observeStudent(id),
            dao.observeClasses(id).map { classes -> classes.filter { it.id in academicSubjectIds } },
            database.academicCatalogDao().observeStudentMeetings(id),
            ::StudentData,
        ))
    }

    suspend fun saveProfile(name: String, department: String, year: String) {
        val displayName = name.trim()
        require(displayName.isNotEmpty() && displayName.length <= 80)
        require(department.trim().length <= 80 && year.trim().length <= 40)
        check(dao.updateProfile(
            studentId(), displayName, department.trim().ifEmpty { null }, year.trim().ifEmpty { null },
        ) == 1)
    }

    suspend fun readPhoto(fileName: String?) = photos.read(fileName)

    suspend fun savePhoto(uri: Uri) = photoLock.withLock {
        withContext(Dispatchers.IO + NonCancellable) {
            val studentId = studentId()
            val previous = dao.getPhoto(studentId)
            val file = photos.copy(uri)
            try {
                check(dao.updatePhoto(studentId, file) == 1)
            } catch (error: Exception) {
                photos.delete(file)
                throw error
            }
            photos.delete(previous)
        }
    }

    private companion object {
        val photoLock = Mutex()
    }
}
