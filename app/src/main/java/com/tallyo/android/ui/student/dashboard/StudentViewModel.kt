package com.tallyo.android.ui.student.dashboard

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tallyo.android.data.repository.StudentData
import com.tallyo.android.data.repository.StudentRepository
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
