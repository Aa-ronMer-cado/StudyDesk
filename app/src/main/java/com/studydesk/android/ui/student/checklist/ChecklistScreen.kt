package com.studydesk.android.ui.student.checklist

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.data.local.StudyTask
import com.studydesk.android.data.local.Subject
import com.studydesk.android.ui.components.ScreenHeader
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.student.googleLink
import com.studydesk.android.ui.student.openLink
import com.studydesk.android.ui.theme.ScreenGutter
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun ChecklistScreen(model: StudentViewModel, onTask: (String) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val tasks by model.tasks.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var selectedDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var monthStart by rememberSaveable { mutableLongStateOf(today.withDayOfMonth(1).toEpochDay()) }
    var undated by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val selected = LocalDate.ofEpochDay(selectedDay)
    val month = YearMonth.from(LocalDate.ofEpochDay(monthStart))
    val days = tasks.groupBy { it.dueAt?.let(::localDueDate) }
    val selectedTasks = days[selected.takeUnless { undated }].orEmpty()

    Scaffold(topBar = {
        ScreenHeader(
            stringResource(R.string.checklist),
            trailing = { TextButton({ editing = true }) { Text(stringResource(R.string.add_task)) } },
        )
    }) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            LazyColumn(
                contentPadding = PaddingValues(horizontal = ScreenGutter, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    TaskCalendar(month, selected.takeUnless { undated }, today, days.keys.filterNotNull().toSet(),
                        onMonth = {
                            val first = it.atDay(1)
                            monthStart = first.toEpochDay()
                            selectedDay = (today.takeIf { YearMonth.from(today) == it } ?: first).toEpochDay()
                            undated = false
                        },
                        onDay = { selectedDay = it.toEpochDay(); undated = false },
                    )
                }
                item {
                    FilterChip(
                        selected = undated,
                        onClick = { undated = !undated },
                        label = { Text(stringResource(R.string.no_due_date)) },
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (undated) stringResource(R.string.no_due_date)
                            else selected.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                            Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                        )
                        Text(pluralStringResource(R.plurals.study_task_count, selectedTasks.size, selectedTasks.size),
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (selectedTasks.isEmpty()) {
                    item { Text(stringResource(R.string.no_tasks_for_date), Modifier.padding(vertical = 12.dp)) }
                }
                items(selectedTasks, key = StudyTask::id) { task ->
                    StudyTaskRow(task, onOpen = { onTask(task.id) }, onChecked = { model.completeTask(task, it) })
                }
            }
            if (editing) TaskEditor(
                null, ready.data.classes, selected.takeUnless { undated }, model,
                onDismiss = { editing = false },
                onSaved = { deadline ->
                    undated = deadline == null
                    deadline?.let(::localDueDate)?.let {
                        selectedDay = it.toEpochDay()
                        monthStart = it.withDayOfMonth(1).toEpochDay()
                    }
                    editing = false
                },
            )
        }
    }
}

@Composable
private fun TaskCalendar(
    month: YearMonth, selected: LocalDate?, today: LocalDate, daysWithTasks: Set<LocalDate>,
    onMonth: (YearMonth) -> Unit, onDay: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value % 7
    val colors = MaterialTheme.colorScheme
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ onMonth(month.minusMonths(1)) }) {
                Icon(painterResource(R.drawable.arrow_back), stringResource(R.string.previous_month))
            }
            Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy")), Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton({ onMonth(month.plusMonths(1)) }) {
                Icon(painterResource(R.drawable.chevron_right), stringResource(R.string.next_month))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            for (index in 0..6) {
                val day = DayOfWeek.of(if (index == 0) 7 else index)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        val rows = (offset + month.lengthOfMonth() + 6) / 7
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val dayOfMonth = row * 7 + col - offset + 1
                    if (dayOfMonth in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayOfMonth)
                        val active = date == selected
                        val hasTasks = date in daysWithTasks
                        val label = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)) +
                            if (hasTasks) stringResource(R.string.calendar_has_tasks) else ""
                        Column(
                            Modifier.weight(1f).heightIn(min = 44.dp).clip(CircleShape)
                                .selectable(active, role = Role.Button) { onDay(date) }
                                .semantics { contentDescription = label },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(Modifier.size(30.dp).background(
                                when {
                                    active -> colors.primary
                                    date == today -> colors.primaryContainer
                                    else -> androidx.compose.ui.graphics.Color.Transparent
                                }, CircleShape,
                            ), contentAlignment = Alignment.Center) {
                                Text(dayOfMonth.toString(),
                                    color = if (active) colors.onPrimary else colors.onSurface,
                                    style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.size(4.dp).background(
                                if (hasTasks) colors.primary else androidx.compose.ui.graphics.Color.Transparent, CircleShape))
                        }
                    } else Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun StudyTaskRow(task: StudyTask, onOpen: () -> Unit, onChecked: (Boolean) -> Unit) {
    val label = stringResource(if (task.completed) R.string.mark_task_incomplete else R.string.mark_task_complete, task.title)
    OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(task.completed, onChecked, Modifier.semantics { contentDescription = label })
            Column(Modifier.weight(1f).padding(vertical = 9.dp)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null)
                Text(listOfNotNull(task.subjectName.takeIf(String::isNotBlank), dueLabel(task.dueAt)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun TaskDetailsScreen(model: StudentViewModel, id: String, onBack: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val tasks by model.tasks.collectAsStateWithLifecycle()
    val task = tasks.firstOrNull { it.id == id }
    val context = LocalContext.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { ScreenHeader(stringResource(R.string.task_details), onBack = onBack) }) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenGutter),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (task == null) {
                    Text(stringResource(R.string.task_unavailable))
                } else {
                    Text(task.title, style = MaterialTheme.typography.headlineSmall)
                    if (task.subjectName.isNotBlank()) Text(task.subjectName)
                    Text(dueLabel(task.dueAt))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(task.completed, { model.completeTask(task, it) })
                        Text(stringResource(if (task.completed) R.string.task_complete else R.string.task_incomplete))
                    }
                    googleLink(task.classroomUrl)?.let { link ->
                        OutlinedButton({ context.openLink(link) }) { Text(stringResource(R.string.open_classroom_assignment)) }
                    }
                    if (task.personal) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ editing = true }) { Text(stringResource(R.string.edit_task)) }
                            TextButton({ deleting = true }) { Text(stringResource(R.string.delete_task)) }
                        }
                    }
                }
            }
            if (task != null && editing) TaskEditor(task, ready.data.classes, null, model,
                onDismiss = { editing = false }, onSaved = { editing = false })
            if (task != null && deleting) {
                AlertDialog(
                    onDismissRequest = { deleting = false },
                    title = { Text(stringResource(R.string.delete_task_question)) },
                    text = { Text(task.title) },
                    confirmButton = { TextButton({ model.deleteTask(task) { deleting = false; onBack() } }) {
                        Text(stringResource(R.string.delete_task))
                    } },
                    dismissButton = { TextButton({ deleting = false }) { Text(stringResource(R.string.cancel)) } },
                )
            }
        }
    }
}

@Composable
private fun TaskEditor(
    task: StudyTask?,
    subjects: List<Subject>,
    date: LocalDate?,
    model: StudentViewModel,
    onDismiss: () -> Unit,
    onSaved: (Long?) -> Unit,
) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf(task?.title.orEmpty()) }
    var subjectId by rememberSaveable { mutableStateOf(task?.subjectId) }
    var dueAt by rememberSaveable { mutableStateOf(task?.dueAt ?: date?.atTime(23, 59)
        ?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()) }
    var saving by remember { mutableStateOf(false) }
    val failed by model.actionFailed.collectAsStateWithLifecycle()
    LaunchedEffect(failed) { if (failed) saving = false }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(if (task == null) R.string.add_task else R.string.edit_task)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it.take(200) }, enabled = !saving, singleLine = true,
                    label = { Text(stringResource(R.string.task_title)) })
                SubjectPicker(
                    subjects, subjectId, enabled = !saving, noneLabel = R.string.no_subject,
                    fallbackLabel = task?.takeIf { subjectId != null && it.subjectId == subjectId }
                        ?.subjectName?.takeIf(String::isNotBlank),
                    onSelect = { subjectId = it },
                )
                OutlinedButton(enabled = !saving, onClick = {
                    val zone = ZoneId.systemDefault()
                    val existing = dueAt?.let { Instant.ofEpochMilli(it).atZone(zone) }
                    val initial = existing?.toLocalDate() ?: LocalDate.now(zone)
                    DatePickerDialog(context, { _, year, month, day ->
                        TimePickerDialog(context, { _, hour, minute ->
                            dueAt = LocalDate.of(year, month + 1, day).atTime(hour, minute)
                                .atZone(zone).toInstant().toEpochMilli()
                        }, existing?.hour ?: 23, existing?.minute ?: 59, DateFormat.is24HourFormat(context)).show()
                    }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
                }) { Text(dueLabel(dueAt)) }
                if (dueAt != null) TextButton({ dueAt = null }, enabled = !saving) {
                    Text(stringResource(R.string.clear_due_date))
                }
            }
        },
        confirmButton = { TextButton(enabled = !saving && title.isNotBlank(),
            onClick = {
                saving = true
                val deadline = dueAt
                model.saveTask(task, title, subjectId, deadline) { onSaved(deadline) }
            }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss, enabled = !saving) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun SubjectPicker(
    subjects: List<Subject>,
    selected: Long?,
    enabled: Boolean = true,
    noneLabel: Int? = null,
    fallbackLabel: String? = null,
    suggested: Long? = null,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val current = subjects.firstOrNull { it.id == selected }
    Box {
        OutlinedButton({ expanded = true }, enabled = enabled && (subjects.isNotEmpty() || selected != null)) {
            Text(current?.let { it.code + " · " + it.name }
                ?: fallbackLabel ?: stringResource(noneLabel ?: R.string.choose_subject))
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            if (noneLabel != null) DropdownMenuItem({ Text(stringResource(noneLabel)) },
                onClick = { expanded = false; onSelect(null) })
            subjects.forEach { subject ->
                DropdownMenuItem(
                    text = { Text(subject.code + " · " + subject.name +
                        if (subject.id == suggested) stringResource(R.string.suggested_subject_suffix) else "") },
                    onClick = { expanded = false; onSelect(subject.id) },
                )
            }
        }
    }
}

internal fun localDueDate(at: Long): LocalDate =
    Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()

@Composable
internal fun dueLabel(at: Long?): String = at?.let {
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
} ?: stringResource(R.string.no_due_date)
