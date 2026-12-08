package com.studydesk.android.ui.student.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.data.local.Student
import com.studydesk.android.ui.components.*
import com.studydesk.android.ui.student.StudentAvatar
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.StudentMessage
import com.studydesk.android.ui.student.dashboard.StudentProfileSave
import com.studydesk.android.ui.student.dashboard.StudentUiState
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.theme.*

@Composable
internal fun StudentProfileScreen(
    model: StudentViewModel, onConnect: () -> Unit, onCourses: () -> Unit,
    onSelectCourses: () -> Unit, onReminders: () -> Unit,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val lightMode by model.lightMode.collectAsStateWithLifecycle()
    val useLightMode = lightMode ?: !isSystemInDarkTheme()
    val saveResult by model.saveState.collectAsStateWithLifecycle()
    val saving = saveResult == StudentProfileSave.Saving
    var editing by rememberSaveable { mutableStateOf(false) }
    var helping by rememberSaveable { mutableStateOf(false) }
    val snackbars = remember { SnackbarHostState() }
    val saveError = stringResource(R.string.save_error)
    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.savePhoto(uri)
    }

    LaunchedEffect(saveResult, editing) {
        when (saveResult) {
            StudentProfileSave.Saved -> {
                model.acknowledgeSave()
                editing = false
            }
            StudentProfileSave.Failed -> if (!editing) {
                model.acknowledgeSave()
                snackbars.showSnackbar(saveError)
            }
            else -> Unit
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbars) }) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            val student = ready.data.student
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            ) {
                Column(
                    Modifier.fillMaxWidth().background(studyHeroGlow()).padding(horizontal = ScreenGutter, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (student != null) {
                        ProfilePhotoButton(
                            enabled = !saving,
                            showBadge = true,
                            onClick = { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                        ) { StudentAvatar(model, ProfilePhotoSize) }
                    }
                    Text(
                        student?.name ?: stringResource(R.string.profile), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center,
                    )
                    if (student == null) StudyMuted(stringResource(R.string.student_account_profile_unavailable))
                }
                Column(
                    Modifier.fillMaxWidth().padding(start = ScreenGutter, end = ScreenGutter, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (saving && !editing) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (student != null) {
                        StudyCard {
                            Column(Modifier.padding(horizontal = ScreenGutter, vertical = SmallGap)) {
                                ProfileFact(R.drawable.profile_id, R.string.student_id, student.id)
                                HorizontalDivider()
                                ProfileFact(
                                    R.drawable.profile_department, R.string.department,
                                    student.department ?: stringResource(R.string.student_not_set),
                                )
                                HorizontalDivider()
                                ProfileFact(
                                    R.drawable.student_year, R.string.student_year,
                                    student.year ?: stringResource(R.string.student_not_set),
                                )
                                HorizontalDivider()
                                ProfileAction(R.drawable.profile_settings, R.string.settings, enabled = !saving) {
                                    editing = true
                                }
                            }
                        }
                        if (editing) {
                            StudentProfileEditor(
                                student, saveResult, onSave = model::saveProfile,
                                onDismiss = {
                                    model.acknowledgeSave()
                                    editing = false
                                },
                            )
                        }
                    }
                    ClassroomStatusCard(model, ready.data.classes.isNotEmpty(), onConnect, onCourses, onSelectCourses)
                    StudyCard {
                        Column(Modifier.padding(horizontal = ScreenGutter, vertical = SmallGap)) {
                            StudyRow(
                                stringResource(R.string.light_mode),
                                Modifier.toggleable(useLightMode, role = Role.Switch, onValueChange = model::setLightMode)
                                    .padding(vertical = 6.dp),
                                leading = { StudyIcon(R.drawable.study_light_mode_icon) },
                                trailing = { Switch(checked = useLightMode, onCheckedChange = null) },
                            )
                            HorizontalDivider()
                            ProfileAction(R.drawable.dashboard_bell, R.string.notifications, onClick = onReminders)
                            HorizontalDivider()
                            ProfileAction(R.drawable.profile_help, R.string.help_support) { helping = true }
                        }
                    }
                }
            }
        }
    }
    if (helping) {
        StudentMessage(R.string.help_support, R.string.student_account_support) { helping = false }
    }
}

@Composable
private fun StudentProfileEditor(
    student: Student,
    saveResult: StudentProfileSave,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(student.id) { mutableStateOf(student.name) }
    var department by rememberSaveable(student.id) { mutableStateOf(student.department.orEmpty()) }
    var year by rememberSaveable(student.id) { mutableStateOf(student.year.orEmpty()) }
    val saving = saveResult == StudentProfileSave.Saving
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SmallGap)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(80) },
                    enabled = !saving, singleLine = true, label = { Text(stringResource(R.string.student_display_name)) },
                )
                OutlinedTextField(
                    value = department, onValueChange = { department = it.take(80) },
                    enabled = !saving, singleLine = true, label = { Text(stringResource(R.string.department)) },
                )
                OutlinedTextField(
                    value = year, onValueChange = { year = it.take(40) },
                    enabled = !saving, singleLine = true, label = { Text(stringResource(R.string.student_year)) },
                )
                if (saveResult == StudentProfileSave.Failed) {
                    Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = { TextButton(onDismiss, enabled = !saving) { Text(stringResource(R.string.cancel)) } },
        confirmButton = {
            TextButton(onClick = { onSave(name, department, year) }, enabled = name.isNotBlank() && !saving) {
                Text(stringResource(if (saving) R.string.saving else R.string.save))
            }
        },
    )
}
