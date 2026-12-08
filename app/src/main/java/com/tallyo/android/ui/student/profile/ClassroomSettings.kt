package com.tallyo.android.ui.student.profile

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallyo.android.R
import com.tallyo.android.data.classroom.ClassroomIssue
import com.tallyo.android.data.local.LinkedCourse
import com.tallyo.android.data.local.Subject
import com.tallyo.android.ui.components.ScreenHeader
import com.tallyo.android.ui.student.StudentBody
import com.tallyo.android.ui.student.checklist.SubjectPicker
import com.tallyo.android.ui.student.checklist.dueLabel
import com.tallyo.android.ui.student.dashboard.StudentViewModel
import com.tallyo.android.ui.theme.ScreenGutter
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

@Composable
internal fun ClassroomStatusCard(
    model: StudentViewModel, hasTimetableSubjects: Boolean, onConnect: () -> Unit, onCourses: () -> Unit,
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
        status.connected -> R.string.classroom_connected
        else -> R.string.classroom_disconnected
    }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.google_classroom), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
            status.lastSuccess?.let { Text(stringResource(R.string.classroom_last_sync, dueLabel(it)),
                style = MaterialTheme.typography.bodySmall) }
            val issue = when (status.issue) {
                ClassroomIssue.Offline -> R.string.classroom_offline
                ClassroomIssue.Consent -> R.string.classroom_consent_cancelled
                ClassroomIssue.Access -> R.string.classroom_access_blocked
                ClassroomIssue.Setup -> R.string.classroom_setup_needed
                ClassroomIssue.Error -> R.string.classroom_sync_error
                else -> null
            }
            if (!busy) issue?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!status.connected || reconnect) {
                Button(onConnect, enabled = !busy) {
                    Text(stringResource(if (reconnect || status.accountId != null) R.string.classroom_reconnect else R.string.classroom_connect))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(model::refreshClassroom, enabled = !busy) {
                        Text(stringResource(R.string.classroom_refresh))
                    }
                    TextButton(model::disconnectClassroom, enabled = !busy) {
                        Text(stringResource(R.string.classroom_disconnect))
                    }
                }
            }
            if (status.accountId != null && hasTimetableSubjects) {
                TextButton(onCourses) { Text(stringResource(R.string.manage_classroom_courses, courses.size)) }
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
