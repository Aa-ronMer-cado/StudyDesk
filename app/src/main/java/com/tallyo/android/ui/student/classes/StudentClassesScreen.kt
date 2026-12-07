package com.tallyo.android.ui.student.classes

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallyo.android.R
import com.tallyo.android.ui.components.LoadingContent
import com.tallyo.android.ui.components.WeeklySchedule
import com.tallyo.android.ui.components.WeeklyScheduleScaffold
import com.tallyo.android.ui.components.roomLabel
import com.tallyo.android.ui.components.times
import com.tallyo.android.ui.student.StudentBody
import com.tallyo.android.ui.student.dashboard.StudentUiState
import com.tallyo.android.ui.student.dashboard.StudentViewModel

@Composable
internal fun StudentClassesScreen(model: StudentViewModel, onBack: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val schedule by model.schedule.collectAsStateWithLifecycle()
    val name = (state as? StudentUiState.Ready)?.data?.student?.name
    val context = LocalContext.current

    WeeklyScheduleScaffold(name, onBack) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            val weekly = schedule?.weekly
            if (weekly == null) {
                LoadingContent()
            } else {
                WeeklySchedule(
                    meetings = weekly,
                    emptyMessage = stringResource(
                        if (ready.data.classes.isEmpty()) R.string.student_no_enrollments
                        else R.string.weekly_schedule_empty,
                    ),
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
