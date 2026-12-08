package com.studydesk.android.ui.student.classes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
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
import com.studydesk.android.ui.components.*
import com.studydesk.android.ui.student.StudentAvatar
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
    val trackedCourses = trackedClassroomCourses(courses, classroom)
    val name = (state as? StudentUiState.Ready)?.data?.student?.name
    val context = LocalContext.current

    Scaffold(topBar = {
        StudyPageHeading(
            stringResource(R.string.classes), name,
            leading = { StudyCircleButton(R.drawable.arrow_back, stringResource(R.string.back), onBack) },
            trailing = { StudentAvatar(model, 48.dp) },
        )
    }) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) {
            val weekly = schedule?.weekly
            if (weekly == null) {
                LoadingContent()
            } else if (weekly.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(ScreenGutter),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item("schedule-empty") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudySectionTitle(stringResource(R.string.weekly_schedule))
                            StudyCard {
                                StudyRow(
                                    stringResource(R.string.weekly_schedule_empty), Modifier.padding(16.dp),
                                    leading = { StudyIcon(R.drawable.study_calendar_icon) },
                                )
                            }
                        }
                    }
                    classroomCourses(trackedCourses, classroom, onClassroomSettings)
                }
            } else {
                WeeklySchedule(
                    meetings = weekly,
                    onSubject = onSubject,
                    emptyMessage = stringResource(R.string.weekly_schedule_empty),
                    footer = { classroomCourses(trackedCourses, classroom, onClassroomSettings) },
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

internal fun trackedClassroomCourses(courses: List<LinkedCourse>, status: ClassroomStatus): List<LinkedCourse> {
    val trackedIds = status.trackedCourseIds.orEmpty()
    return courses.filter { it.accountId == status.accountId && it.courseId in trackedIds }
}

private fun LazyListScope.classroomCourses(
    courses: List<LinkedCourse>, status: ClassroomStatus, onSettings: () -> Unit,
) {
    item("classroom-courses-title") {
        StudySectionTitle(stringResource(R.string.google_classroom), Modifier.padding(top = 8.dp))
    }
    if (courses.isEmpty()) {
        item("classroom-courses-empty") {
            val message = when {
                status.syncing -> R.string.classroom_syncing
                status.accountId == null -> R.string.connect_to_show_classes
                status.trackedCourseIds.isNullOrEmpty() -> R.string.no_tracked_classroom_courses
                else -> R.string.no_available_tracked_classroom_courses
            }
            StudyBanner(
                stringResource(message), R.drawable.dashboard_classes,
                stringResource(R.string.classroom_settings), onSettings,
            )
        }
    }
    items(courses, key = { "classroom/" + it.accountId + "/" + it.courseId }) { course ->
        val context = LocalContext.current
        StudyCard {
            StudyRow(
                title = course.name, label = course.section?.takeIf(String::isNotBlank),
                modifier = Modifier.padding(16.dp),
                leading = { StudyIcon(R.drawable.dashboard_classes) },
            )
            googleLink(course.link)?.let { link ->
                StudyPill(
                    stringResource(R.string.open_google_classroom), { context.openLink(link) },
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), style = PillStyle.Tonal,
                )
            }
        }
    }
}
