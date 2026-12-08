package com.studydesk.android.ui.student.classes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.data.classroom.ClassroomStatus
import com.studydesk.android.data.local.LinkedCourse
import com.studydesk.android.ui.components.LoadingContent
import com.studydesk.android.ui.components.WeeklySchedule
import com.studydesk.android.ui.components.WeeklyScheduleScaffold
import com.studydesk.android.ui.components.roomLabel
import com.studydesk.android.ui.components.times
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.dashboard.StudentUiState
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.student.googleLink
import com.studydesk.android.ui.student.openLink
import com.studydesk.android.ui.theme.ScreenGutter

@Composable
internal fun StudentClassesScreen(
    model: StudentViewModel, onBack: () -> Unit, onSubject: (Long) -> Unit, onClassroomSettings: () -> Unit,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val schedule by model.schedule.collectAsStateWithLifecycle()
    val courses by model.courses.collectAsStateWithLifecycle()
    val classroom by model.classroom.status.collectAsStateWithLifecycle()
    val name = (state as? StudentUiState.Ready)?.data?.student?.name
    val context = LocalContext.current

    WeeklyScheduleScaffold(name, onBack) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) {
            val weekly = schedule?.weekly
            if (weekly == null) {
                LoadingContent()
            } else if (weekly.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(ScreenGutter),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    classroomCourses(courses, classroom, onClassroomSettings)
                }
            } else {
                WeeklySchedule(
                    meetings = weekly,
                    onSubject = onSubject,
                    emptyMessage = stringResource(R.string.weekly_schedule_empty),
                    footer = { classroomCourses(courses, classroom, onClassroomSettings) },
                ) { (_, meeting) ->
                    listOf(
                        meeting.instructor,
                        context.times(meeting.startsAt, meeting.endsAt),
                        meeting.room.takeIf(String::isNotBlank)?.let { context.roomLabel(it, withRoomPrefix = true) }.orEmpty(),
                    ).filter(String::isNotBlank).joinToString(" · ")
                }
            }
        }
    }
}

private fun LazyListScope.classroomCourses(
    courses: List<LinkedCourse>, status: ClassroomStatus, onSettings: () -> Unit,
) {
    item("classroom-courses-title") {
        Text(stringResource(R.string.google_classroom), style = MaterialTheme.typography.titleLarge)
    }
    if (courses.isEmpty()) {
        item("classroom-courses-empty") {
            val message = when {
                status.syncing -> R.string.classroom_syncing
                status.connected -> R.string.no_classroom_courses
                else -> R.string.connect_to_show_classes
            }
            Column {
                Text(stringResource(message))
                TextButton(onSettings) { Text(stringResource(R.string.classroom_settings)) }
            }
        }
    }
    items(courses, key = { "classroom/" + it.accountId + "/" + it.courseId }) { course ->
        val context = LocalContext.current
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 6.dp)) {
                Text(course.name, style = MaterialTheme.typography.titleMedium)
                course.section?.takeIf(String::isNotBlank)?.let { Text(it) }
                googleLink(course.link)?.let { link ->
                    TextButton({ context.openLink(link) }) { Text(stringResource(R.string.open_google_classroom)) }
                }
            }
        }
    }
}
