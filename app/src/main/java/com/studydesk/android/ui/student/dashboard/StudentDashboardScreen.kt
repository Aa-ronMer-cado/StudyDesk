package com.studydesk.android.ui.student.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.ui.components.Caption
import com.studydesk.android.ui.components.DashboardGreeting
import com.studydesk.android.ui.components.DashboardHeading
import com.studydesk.android.ui.components.TodayClassDeck
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.StudentBrandHeader
import com.studydesk.android.ui.student.checklist.StudyTaskRow
import com.studydesk.android.ui.theme.DashboardText
import com.studydesk.android.ui.theme.ScreenGutter

@Composable
internal fun StudentDashboardScreen(
    model: StudentViewModel,
    onClasses: () -> Unit,
    onChecklist: () -> Unit,
    onReminders: () -> Unit,
    onSubject: (Long) -> Unit,
    onTask: (String) -> Unit,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val today by model.schedule.collectAsStateWithLifecycle()
    val tasks by model.tasks.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { StudentBrandHeader(onReminders) },
    ) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            val student = ready.data.student
            val schedule = today
            val dividerPadding = Modifier.padding(horizontal = ScreenGutter, vertical = 8.dp)
            val dividerColor = MaterialTheme.colorScheme.outline
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                DashboardGreeting(
                    name = student?.name?.substringBefore(' '),
                    hour = schedule?.now?.hour,
                    classCount = schedule?.today?.size?.takeIf { student != null },
                    compact = true,
                ) {}
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = ScreenGutter),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DashboardHeading(stringResource(R.string.student_today_classes), Modifier.weight(1f))
                    TextButton(onClick = onClasses) {
                        Text(stringResource(R.string.view_all), style = DashboardText, fontSize = 12.sp)
                    }
                }
                val message = when {
                    student == null -> R.string.student_account_profile_unavailable
                    schedule == null -> R.string.student_loading
                    schedule.today.isEmpty() -> R.string.student_no_classes_today
                    else -> null
                }
                if (message != null) {
                    Caption(stringResource(message), Modifier.padding(horizontal = ScreenGutter, vertical = 16.dp))
                } else {
                    TodayClassDeck(schedule?.today.orEmpty(), compact = true, onSubject = onSubject)
                }
                HorizontalDivider(dividerPadding, color = dividerColor)
                Column(Modifier.fillMaxWidth().padding(horizontal = ScreenGutter),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        DashboardHeading(stringResource(R.string.upcoming_deadlines), Modifier.weight(1f))
                        TextButton(onChecklist) {
                            Text(stringResource(R.string.view_all), style = DashboardText, fontSize = 12.sp)
                        }
                    }
                    val now = System.currentTimeMillis()
                    val upcoming = tasks.filter { !it.completed && (it.dueAt ?: 0L) >= now }.take(4)
                    if (upcoming.isEmpty()) {
                        Text(stringResource(R.string.no_upcoming_deadlines), style = MaterialTheme.typography.bodySmall)
                    }
                    upcoming.forEach { task ->
                        StudyTaskRow(task, onOpen = { onTask(task.id) }, onChecked = { model.completeTask(task, it) })
                    }
                }
                HorizontalDivider(dividerPadding, color = dividerColor)
            }
        }
    }
}
