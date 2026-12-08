package com.studydesk.android.ui.student.dashboard

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.studydesk.android.data.classroom.ClassroomSync
import com.studydesk.android.data.local.ClassroomLink
import com.studydesk.android.data.local.LinkedCourse
import com.studydesk.android.data.local.PersonalTask
import com.studydesk.android.data.local.StudyTask
import com.studydesk.android.data.local.TallyDatabase
import com.studydesk.android.data.repository.StudentData
import com.studydesk.android.data.repository.StudentRepository
import com.studydesk.android.reminders.ReminderSettings
import com.studydesk.android.reminders.Reminders
import com.studydesk.android.ui.student.googleLink
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal sealed interface StudentUiState {
    data object Loading : StudentUiState
    data object Failed : StudentUiState
    data class Ready(val data: StudentData) : StudentUiState
}

internal enum class StudentProfileSave { Idle, Saving, Saved, Failed }

internal data class StudentPhoto(val bitmap: Bitmap?)

@OptIn(ExperimentalCoroutinesApi::class)
internal class StudentViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)
    private val taskDao = TallyDatabase.get(application).studyTaskDao()
    val classroom = ClassroomSync.get(application)
    val reminders = Reminders.get(application)
    private val appearance = application.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val mutableLightMode = MutableStateFlow(
        appearance.getBoolean("light_mode", false).takeIf { appearance.contains("light_mode") },
    )
    val lightMode = mutableLightMode.asStateFlow()
    private val account = classroom.status.map { it.accountId }.distinctUntilChanged()
    val tasks = classroom.status.map { it.accountId to it.trackedCourseIds }.distinctUntilChanged()
        .flatMapLatest { (id, tracked) ->
            taskDao.observeTasks(id, tracked.orEmpty().toList()).onStart { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val courses = account.flatMapLatest { id -> observeClassroomCourses(id).onStart { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val mutableActionFailed = MutableStateFlow(false)
    val actionFailed = mutableActionFailed.asStateFlow()
    private val attempts = MutableStateFlow(0)
    private val mutableSaveState = MutableStateFlow(StudentProfileSave.Idle)
    val saveState = mutableSaveState.asStateFlow()
    val state = attempts.flatMapLatest {
        repository.data.map<StudentData, StudentUiState> { StudentUiState.Ready(it) }
            .onStart { emit(StudentUiState.Loading) }
            .catch { emit(StudentUiState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StudentUiState.Loading)

    private val data = state.filterIsInstance<StudentUiState.Ready>().map { it.data }
    val schedule = combine(
        data.map(StudentData::classMeetings).distinctUntilChanged(), currentTime(), ::studentSchedule,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    val photo = data.map { it.student?.photoFile }.distinctUntilChanged().mapLatest { file ->
        val bitmap = try {
            repository.readPhoto(file)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        StudentPhoto(bitmap)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun retry() {
        attempts.update { it + 1 }
    }

    fun refreshClassroom() = launchAction { classroom.refresh() }
    fun connectClassroom(result: AuthorizationResult) = launchAction { classroom.connect(result) }
    fun disconnectClassroom() = launchAction { classroom.disconnect() }
    fun observeClassroomCourses(accountId: String?) = taskDao.observeCourses(accountId)
    fun saveTrackedCourses(accountId: String, courseIds: Set<String>, onSaved: () -> Unit) = launchAction {
        classroom.saveTrackedCourses(accountId, courseIds)
        onSaved()
        classroom.refresh()
    }
    fun updateReminderAlarms() = launchAction { reminders.reconcile() }
    fun saveReminders(change: (ReminderSettings) -> ReminderSettings) = launchAction { reminders.save(change) }
    fun clearActionError() { mutableActionFailed.value = false }

    fun setLightMode(enabled: Boolean) {
        appearance.edit().putBoolean("light_mode", enabled).apply()
        mutableLightMode.value = enabled
    }

    fun saveTask(task: StudyTask?, title: String, subjectId: Long?, dueAt: Long?, onSaved: () -> Unit) = launchAction {
        require(title.isNotBlank() && title.length <= 200)
        if (subjectId != null && subjectId != task?.subjectId) requireSubject(subjectId)
        if (task == null) {
            taskDao.insertPersonal(PersonalTask(UUID.randomUUID().toString(), title.trim(), subjectId, dueAt))
        } else {
            require(task.personal)
            taskDao.editPersonal(task.id.substringAfter('/'), title.trim(), subjectId, dueAt)
        }
        onSaved()
        reminders.reconcile()
    }

    fun deleteTask(task: StudyTask, onDeleted: () -> Unit) = launchAction {
        require(task.personal)
        taskDao.deletePersonal(task.id.substringAfter('/'))
        onDeleted()
        reminders.reconcile()
    }

    fun completeTask(task: StudyTask, completed: Boolean) = launchAction {
        val id = task.id.substringAfter('/')
        if (task.personal) taskDao.completePersonal(id, completed)
        else taskDao.completeCoursework(id.toLong(), classroom.status.value.accountId, completed)
        reminders.reconcile()
    }

    fun setMeetLink(subjectId: Long, link: String, onSaved: () -> Unit) = launchAction {
        requireSubject(subjectId)
        val valid = link.trim().ifEmpty { null }?.let { requireNotNull(googleLink(it, meet = true)) }
        taskDao.setMeetUrl(subjectId, valid)
        onSaved()
    }

    fun mapCourse(course: LinkedCourse, subjectId: Long?) = launchAction {
        require(course.accountId == classroom.status.value.accountId)
        if (subjectId == null) {
            taskDao.unlinkCourse(course.accountId, course.courseId)
        } else {
            requireSubject(subjectId)
            taskDao.linkCourse(ClassroomLink(course.accountId, course.courseId, subjectId))
        }
    }

    private fun requireSubject(id: Long) {
        require((state.value as? StudentUiState.Ready)?.data?.classes?.any { it.id == id } == true)
    }

    private fun launchAction(operation: suspend () -> Unit) = viewModelScope.launch {
        try {
            operation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            mutableActionFailed.value = true
        }
    }

    fun saveProfile(name: String, department: String, year: String) = save {
        repository.saveProfile(name, department, year)
    }

    fun savePhoto(uri: Uri) = save { repository.savePhoto(uri) }

    fun acknowledgeSave() {
        if (mutableSaveState.value != StudentProfileSave.Saving) mutableSaveState.value = StudentProfileSave.Idle
    }

    private fun save(operation: suspend () -> Unit) {
        if (mutableSaveState.value == StudentProfileSave.Saving) return
        mutableSaveState.value = StudentProfileSave.Saving
        viewModelScope.launch {
            mutableSaveState.value = try {
                operation()
                StudentProfileSave.Saved
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                StudentProfileSave.Failed
            }
        }
    }
}
