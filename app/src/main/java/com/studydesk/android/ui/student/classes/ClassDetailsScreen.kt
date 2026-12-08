package com.studydesk.android.ui.student.classes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.ui.components.ScreenHeader
import com.studydesk.android.ui.components.roomLabel
import com.studydesk.android.ui.components.times
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.student.googleLink
import com.studydesk.android.ui.student.openLink
import com.studydesk.android.ui.theme.ScreenGutter
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun ClassDetailsScreen(model: StudentViewModel, id: Long, onBack: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val courses by model.courses.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editing by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { ScreenHeader(stringResource(R.string.class_details), onBack = onBack) }) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            val subject = ready.data.classes.firstOrNull { it.id == id }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenGutter),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (subject == null) {
                    Text(stringResource(R.string.class_unavailable))
                } else {
                    Text(subject.code + " · " + subject.name, style = MaterialTheme.typography.headlineSmall)
                    subject.section.takeIf(String::isNotBlank)?.let { Text(it) }
                    ready.data.meetings.filter { it.subjectId == id }.forEach { meeting ->
                        val day = DayOfWeek.of(meeting.weekday).getDisplayName(TextStyle.FULL, Locale.getDefault())
                        val room = meeting.room.takeIf(String::isNotBlank)?.let { context.roomLabel(it, withRoomPrefix = true) }
                        Text(listOfNotNull(day, context.times(meeting.startsAt, meeting.endsAt), room).joinToString(" · "))
                    }
                    HorizontalDivider()
                    val classrooms = courses.filter { it.subjectId == id }.mapNotNull { course ->
                        googleLink(course.link)?.let { course.name to it }
                    }
                    classrooms.forEach { (name, link) ->
                        OutlinedButton({ context.openLink(link) }) {
                            Text(if (classrooms.size == 1) stringResource(R.string.open_google_classroom)
                                else stringResource(R.string.open_named_classroom, name))
                        }
                    }
                    googleLink(subject.meetUrl, meet = true)?.let { link ->
                        Button({ context.openLink(link) }) { Text(stringResource(R.string.join_google_meet)) }
                    }
                    TextButton({ editing = true }) { Text(stringResource(R.string.edit_meet_link)) }
                }
            }
            if (subject != null && editing) {
                var url by rememberSaveable { mutableStateOf(subject.meetUrl.orEmpty()) }
                val invalid = url.isNotBlank() && googleLink(url.trim(), meet = true) == null
                AlertDialog(
                    onDismissRequest = { editing = false },
                    title = { Text(stringResource(R.string.edit_meet_link)) },
                    text = {
                        OutlinedTextField(url, { url = it.take(500) }, singleLine = true, isError = invalid,
                            label = { Text(stringResource(R.string.meet_link)) },
                            supportingText = { Text(stringResource(
                                if (invalid) R.string.invalid_meet_link else R.string.meet_link_hint)) })
                    },
                    confirmButton = { TextButton({ model.setMeetLink(id, url) { editing = false } }, enabled = !invalid) {
                        Text(stringResource(R.string.save))
                    } },
                    dismissButton = { TextButton({ editing = false }) { Text(stringResource(R.string.cancel)) } },
                )
            }
        }
    }
}
