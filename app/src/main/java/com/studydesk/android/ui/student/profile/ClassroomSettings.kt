package com.studydesk.android.ui.student.profile

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.data.classroom.ClassroomIssue
import com.studydesk.android.data.local.LinkedCourse
import com.studydesk.android.data.local.Subject
import com.studydesk.android.ui.components.*
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.checklist.SubjectPicker
import com.studydesk.android.ui.student.checklist.dueLabel
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.theme.ScreenGutter
import com.studydesk.android.ui.theme.LocalStudyPalette
import com.studydesk.android.ui.theme.SmallGap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun rememberClassroomConnect(model: StudentViewModel): () -> Unit {
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val intent = result.data
        if (result.resultCode != Activity.RESULT_OK || intent == null) {
            model.classroom.consentCancelled()
        } else {
            try {
                model.connectClassroom(model.classroom.accessResult(intent))
            } catch (error: Exception) {
                model.classroom.authorizationFailed(error)
            }
        }
    }
    return {
        if (model.classroom.beginAuthorization()) {
            scope.launch {
                try {
                    val outcome = model.classroom.requestInteractiveAccess()
                    val resolution = outcome.pendingIntent
                    if (outcome.hasResolution()) {
                        launcher.launch(IntentSenderRequest.Builder(requireNotNull(resolution)).build())
                    } else {
                        model.connectClassroom(outcome)
                    }
                } catch (cancelled: CancellationException) {
                    model.classroom.cancelAuthorization()
                    throw cancelled
                } catch (error: Exception) {
                    model.classroom.authorizationFailed(error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClassroomStatusCard(
    model: StudentViewModel, hasTimetableSubjects: Boolean, onConnect: () -> Unit, onCourses: () -> Unit,
    onSelectCourses: () -> Unit,
) {
    val status by model.classroom.status.collectAsStateWithLifecycle()
    val courses by model.courses.collectAsStateWithLifecycle()
    val reconnect = status.issue in listOf(
        ClassroomIssue.Reconnect, ClassroomIssue.Permissions, ClassroomIssue.Access, ClassroomIssue.Setup,
    )
    val busy = status.authorizing || status.syncing
    val message = when {
        status.authorizing -> R.string.classroom_contacting_google
        status.syncing -> R.string.classroom_syncing
        status.issue == ClassroomIssue.Reconnect -> R.string.classroom_reconnect_needed
        status.issue == ClassroomIssue.Permissions -> R.string.classroom_permission_missing
        status.connected && status.needsCourseConfirmation -> R.string.classroom_course_confirmation_needed
        status.connected -> R.string.classroom_connected
        else -> R.string.classroom_disconnected
    }
    StudyCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(SmallGap)) {
            StudyRow(
                stringResource(R.string.google_classroom),
                leading = { StudyIcon(R.drawable.dashboard_classes) },
                trailing = if (status.connected) {
                    { StudyStatus(stringResource(R.string.classroom_connected), LocalStudyPalette.current.success) }
                } else null,
            )
            if (message != R.string.classroom_connected) StudyMuted(stringResource(message))
            status.lastSuccess?.let { StudyMuted(stringResource(R.string.classroom_last_sync, dueLabel(it))) }
            val issue = when (status.issue) {
                ClassroomIssue.Offline -> R.string.classroom_offline
                ClassroomIssue.Consent -> R.string.classroom_consent_cancelled
                ClassroomIssue.Access -> R.string.classroom_access_blocked
                ClassroomIssue.Setup -> R.string.classroom_setup_needed
                ClassroomIssue.Error -> R.string.classroom_sync_error
                else -> null
            }
            if (!busy) issue?.let { StudyMuted(stringResource(it)) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!status.connected || reconnect) {
                StudyPill(
                    stringResource(if (reconnect || status.accountId != null) R.string.classroom_reconnect else R.string.classroom_connect),
                    onConnect, enabled = !busy,
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(SmallGap)) {
                    StudyPill(stringResource(R.string.classroom_refresh), model::refreshClassroom, enabled = !busy)
                    StudyPill(stringResource(R.string.classroom_disconnect), model::disconnectClassroom,
                        style = PillStyle.Ghost, enabled = !busy)
                }
            }
            if (status.accountId != null) {
                StudyPill(stringResource(R.string.classroom_choose_courses), onSelectCourses,
                    style = PillStyle.Tonal, enabled = !busy)
                if (hasTimetableSubjects) {
                    StudyPill(stringResource(R.string.manage_classroom_courses, courses.size), onCourses,
                        style = PillStyle.Ghost)
                }
            }
        }
    }
}

@Composable
internal fun CourseSelectionScreen(model: StudentViewModel, onBack: () -> Unit, onSaved: () -> Unit) {
    val status by model.classroom.status.collectAsStateWithLifecycle()
    val account = status.accountId
    val courseFlow = remember(account) { model.observeClassroomCourses(account) }
    val courses by courseFlow.collectAsStateWithLifecycle(initialValue = null)
    var selection by rememberSaveable(account) { mutableStateOf(ArrayList(status.trackedCourseIds.orEmpty())) }
    Scaffold(
        topBar = { ScreenHeader(stringResource(R.string.classroom_choose_courses), onBack = onBack) },
        bottomBar = {
            Button(
                onClick = { account?.let { model.saveTrackedCourses(it, selection.toSet(), onSaved) } },
                modifier = Modifier.fillMaxWidth().padding(ScreenGutter),
                enabled = account != null && courses != null && !status.authorizing && !status.syncing,
            ) { Text(stringResource(R.string.classroom_save_course_selection)) }
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(horizontal = ScreenGutter)) {
            item {
                Text(stringResource(R.string.classroom_choose_courses_description), Modifier.padding(bottom = 12.dp))
            }
            val available = courses
            when {
                available == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                available.isEmpty() -> item { Text(stringResource(R.string.no_classroom_courses)) }
                else -> items(available, key = { it.courseId }) { course ->
                    val checked = course.courseId in selection
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .toggleable(checked, role = Role.Checkbox) { selected ->
                                selection = ArrayList(
                                    if (selected) selection + course.courseId else selection - course.courseId,
                                )
                            }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Checkbox(checked, onCheckedChange = null)
                        Column {
                            Text(course.name, style = MaterialTheme.typography.bodyLarge)
                            course.section?.takeIf(String::isNotBlank)?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
internal fun CourseLinksScreen(model: StudentViewModel, onBack: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val courses by model.courses.collectAsStateWithLifecycle()
    Scaffold(topBar = { ScreenHeader(stringResource(R.string.course_links), onBack = onBack) }) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            LazyColumn(
                contentPadding = PaddingValues(ScreenGutter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (courses.isEmpty()) {
                    item { Text(stringResource(R.string.no_classroom_courses)) }
                }
                items(courses, key = { it.accountId + "/" + it.courseId }) { course ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(course.name, style = MaterialTheme.typography.titleMedium)
                            course.section?.takeIf(String::isNotBlank)?.let { Text(it) }
                            if (course.subjectId == null) Text(stringResource(R.string.course_not_linked))
                            SubjectPicker(
                                ready.data.classes, course.subjectId,
                                noneLabel = R.string.unlink_course.takeIf { course.subjectId != null },
                                suggested = suggestedSubject(course, ready.data.classes),
                                onSelect = { model.mapCourse(course, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun suggestedSubject(course: LinkedCourse, subjects: List<Subject>): Long? {
    val title = course.name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
    return subjects.filter { subject ->
        val name = subject.name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
        val code = subject.code.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
        val nameOrCode = listOf(name, code)
        nameOrCode.any { it.isNotEmpty() && (" " + title + " ").contains(" " + it + " ") }
    }.singleOrNull()?.id
}
