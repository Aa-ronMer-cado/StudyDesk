package com.studydesk.android.ui.student.dashboard

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.data.local.LinkedCourse
import com.studydesk.android.ui.components.*
import com.studydesk.android.ui.student.StudentAvatar
import com.studydesk.android.ui.student.StudentBody
import com.studydesk.android.ui.student.checklist.StudyTaskRow
import com.studydesk.android.ui.student.googleLink
import com.studydesk.android.ui.student.openLink
import com.studydesk.android.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudentDashboardScreen(
    model: StudentViewModel,
    onClasses: () -> Unit,
    onChecklist: () -> Unit,
    onReminders: () -> Unit,
    onSubject: (Long) -> Unit,
    onTask: (String) -> Unit,
    onAddTask: () -> Unit,
    onProfile: () -> Unit,
    onConnect: () -> Unit,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val schedule by model.schedule.collectAsStateWithLifecycle()
    val tasks by model.tasks.collectAsStateWithLifecycle()
    val courses by model.courses.collectAsStateWithLifecycle()
    val classroom by model.classroom.status.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()
    val collapseDistance = with(LocalDensity.current) { 112.dp.toPx() }
    val progress by remember(scroll, collapseDistance) {
        derivedStateOf { LinearOutSlowInEasing.transform((scroll.value / collapseDistance).coerceIn(0f, 1f)) }
    }
    val classCount = schedule?.today?.size
    Scaffold(
        topBar = { HomeHeader(model, classCount, { progress }, onProfile, onReminders) },
    ) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            val student = ready.data.student
            val name = student?.name?.substringBefore(' ')?.takeIf(String::isNotBlank)
            val hour = schedule?.now?.hour
            val greeting = when (hour) {
                in 0..11 -> R.string.good_morning
                in 12..17 -> R.string.good_afternoon
                else -> R.string.good_evening
            }
            var more by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Column(
                    Modifier.fillMaxWidth().background(studyHeroGlow())
                        .padding(start = ScreenGutter, end = ScreenGutter, top = 20.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(SmallGap),
                ) {
                    if (name != null && hour != null) StudyMuted(stringResource(greeting, name))
                    Text(
                        classCount?.let { pluralStringResource(R.plurals.study_classes_today, it, it) }
                            ?: stringResource(R.string.home),
                        Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0f, .5f)
                            scaleX = 1f - .18f * progress
                            scaleY = scaleX
                            alpha = (1f - progress).coerceIn(0f, 1f)
                        }.semantics { heading() },
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Spacer(Modifier.height(SmallGap))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SmallGap),
                        verticalArrangement = Arrangement.spacedBy(SmallGap),
                    ) {
                        StudyPill(stringResource(R.string.add_task), onAddTask, icon = R.drawable.study_add_icon)
                        StudyCircleButton(R.drawable.study_calendar_icon, stringResource(R.string.timetable), onClasses)
                        StudyCircleButton(
                            R.drawable.dashboard_classes, stringResource(R.string.google_classroom),
                            if (classroom.connected || classroom.authorizing || classroom.syncing) onProfile else onConnect,
                        )
                        Box {
                            StudyCircleButton(R.drawable.study_more_icon, stringResource(R.string.more_actions), { more = true })
                            DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                                DropdownMenuItem({ Text(stringResource(R.string.profile)) }, {
                                    more = false
                                    onProfile()
                                })
                                DropdownMenuItem({ Text(stringResource(R.string.notifications)) }, {
                                    more = false
                                    onReminders()
                                })
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = ScreenGutter).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SmallGap)) {
                        HomeSection(stringResource(R.string.student_today_classes), onClasses)
                        when {
                            student == null -> StudyMuted(stringResource(R.string.student_account_profile_unavailable))
                            schedule == null -> StudyMuted(stringResource(R.string.student_loading))
                            classCount == 0 -> StudyBanner(
                                stringResource(R.string.student_no_classes_today), R.drawable.study_calendar_icon,
                                stringResource(R.string.view_timetable), onClasses,
                            )
                            else -> schedule?.today.orEmpty().forEach { today ->
                                TodayCard(today, courses, onSubject)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(SmallGap)) {
                        HomeSection(stringResource(R.string.upcoming_deadlines), onChecklist)
                        val now = System.currentTimeMillis()
                        val upcoming = tasks.filter { !it.completed && (it.dueAt ?: 0L) >= now }.take(4)
                        if (upcoming.isEmpty()) {
                            if (classroom.connected || classroom.authorizing || classroom.syncing) {
                                StudyBanner(
                                    stringResource(R.string.no_upcoming_deadlines), R.drawable.study_checklist_icon,
                                    stringResource(R.string.add_task), onAddTask,
                                )
                            } else {
                                StudyBanner(
                                    stringResource(R.string.no_upcoming_deadlines), R.drawable.study_checklist_icon,
                                    stringResource(R.string.connect_google_classroom), onConnect,
                                )
                            }
                        }
                        upcoming.forEach { task ->
                            StudyTaskRow(task, onOpen = { onTask(task.id) },
                                onChecked = { model.completeTask(task, it) }, deadlineChip = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    model: StudentViewModel, count: Int?, progress: () -> Float, onProfile: () -> Unit, onReminders: () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    val glow = LocalStudyPalette.current.hero
    Box(Modifier.fillMaxWidth().drawBehind { drawRect(lerp(glow, background, progress())) },
        contentAlignment = Alignment.Center) {
        Row(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = ScreenGutter, vertical = SmallGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier.size(TouchTarget).clip(StudyPillShape).clickable(role = Role.Button, onClickLabel = stringResource(R.string.profile), onClick = onProfile),
                contentAlignment = Alignment.Center,
            ) { StudentAvatar(model, 40.dp) }
            if (count != null && progress() > .48f) {
                Box(Modifier.graphicsLayer {
                    val reveal = ((progress() - .48f) / .52f).coerceIn(0f, 1f)
                    alpha = reveal
                    scaleX = .85f + .15f * reveal
                    scaleY = scaleX
                }) {
                    StudyStatus(stringResource(R.string.study_today_compact, count), MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            StudyCircleButton(R.drawable.dashboard_bell, stringResource(R.string.notifications), onReminders)
        }
    }
}

@Composable
private fun HomeSection(title: String, onViewAll: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StudySectionTitle(title, Modifier.weight(1f))
        StudyPill(stringResource(R.string.view_all), onViewAll, style = PillStyle.Ghost)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayCard(today: TodayClass, courses: List<LinkedCourse>, onSubject: (Long) -> Unit) {
    val (subject, meeting) = today.scheduled
    val context = LocalContext.current
    val meet = googleLink(subject.meetUrl, meet = true)
    val classroomLinks = courses.filter { it.subjectId == subject.id }.mapNotNull { googleLink(it.link) }
    val colors = MaterialTheme.colorScheme
    val palette = LocalStudyPalette.current
    val status = when (today.status) {
        ClassStatus.Ongoing -> R.string.student_ongoing to palette.pending
        ClassStatus.Upcoming -> R.string.student_upcoming to colors.onPrimaryContainer
        ClassStatus.Done -> R.string.done to palette.success
    }
    StudyCard {
        Column(Modifier.fillMaxWidth().clickable { onSubject(subject.id) }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SmallGap),
                verticalArrangement = Arrangement.spacedBy(SmallGap),
            ) {
                Text(context.times(meeting.startsAt, meeting.endsAt), color = colors.onPrimaryContainer,
                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterVertically))
                StudyStatus(stringResource(status.first), status.second)
            }
            Text(subject.name, style = MaterialTheme.typography.titleMedium)
            val details = listOfNotNull(
                subject.code.takeIf { it.isNotBlank() && it != subject.name },
                meeting.room.takeIf(String::isNotBlank)?.let { context.roomLabel(it, withRoomPrefix = true) },
                subject.section.takeIf(String::isNotBlank),
            )
            if (details.isNotEmpty()) StudyMuted(details.joinToString(" · "))
        }
        if (meet != null || classroomLinks.isNotEmpty()) {
            StudyPill(
                stringResource(if (meet != null) R.string.join_google_meet else R.string.open_google_classroom),
                onClick = {
                    val link = meet ?: classroomLinks.singleOrNull()
                    if (link == null) onSubject(subject.id) else context.openLink(link)
                },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = SmallGap),
                style = PillStyle.Tonal,
            )
        }
    }
}
