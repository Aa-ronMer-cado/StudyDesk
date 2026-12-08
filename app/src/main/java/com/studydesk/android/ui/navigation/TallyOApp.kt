package com.studydesk.android.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.studydesk.android.R
import com.studydesk.android.ui.student.checklist.TaskEditor
import com.studydesk.android.ui.student.dashboard.StudentUiState
import com.studydesk.android.ui.theme.StudyMotionMillis
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.student.profile.rememberClassroomConnect

internal const val RoleTransitionMillis = StudyMotionMillis

@Composable
internal fun TallyOApp(
    reminderTarget: String? = null,
    onReminderOpened: () -> Unit = {},
    model: StudentViewModel = viewModel(),
) {
    val navigator = rememberNavController()
    val connect = rememberClassroomConnect(model)
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("study_desk", 0) }
    var welcomed by rememberSaveable { mutableStateOf(preferences.getBoolean("welcomed", false)) }
    var openProfile by rememberSaveable { mutableStateOf(false) }
    var shownCoursePrompt by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbars = remember { SnackbarHostState() }
    val issue by model.actionFailed.collectAsStateWithLifecycle()
    val classroom by model.classroom.status.collectAsStateWithLifecycle()
    val issueMessage = stringResource(R.string.save_error)
    LifecycleStartEffect(model) {
        model.updateReminderAlarms()
        model.refreshClassroom()
        onStopOrDispose { }
    }
    LaunchedEffect(issue) {
        if (issue) {
            snackbars.showSnackbar(issueMessage)
            model.clearActionError()
        }
    }
    if (!welcomed && reminderTarget == null) {
        Welcome(onContinue = { useGoogle ->
            preferences.edit().putBoolean("welcomed", true).apply()
            welcomed = true
            openProfile = useGoogle
            if (useGoogle) connect()
        })
        return
    }
    val entry by navigator.currentBackStackEntryAsState()
    val tab = entry?.destination.studentTab()
    val editingTask = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(entry?.destination) {
        if (entry != null && tab == null) editingTask.value = false
    }
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val coursePrompt = classroom.accountId.takeIf { classroom.connected && classroom.needsCourseConfirmation }
        ?.let { "$it/${classroom.courseConfirmationRequest}" }
    val classroomBusy = classroom.authorizing || classroom.syncing
    LaunchedEffect(entry != null, reminderTarget, openProfile, coursePrompt, classroomBusy) {
        if (entry == null) return@LaunchedEffect
        if (openProfile) {
            navigator.openStudentTab(StudentTab.PROFILE)
            openProfile = false
        }
        if (reminderTarget != null) {
            shownCoursePrompt = coursePrompt
            welcomed = true
            preferences.edit().putBoolean("welcomed", true).apply()
            val id = reminderTarget.substringAfter('/')
            when (reminderTarget.substringBefore('/')) {
                "class" -> id.toLongOrNull()?.let {
                    navigator.openStudentTab(StudentTab.CLASSES)
                    navigator.navigate(StudentClassDetails(it)) { launchSingleTop = true }
                }
                "task" -> if (id.startsWith("personal/") || id.startsWith("classroom/")) {
                    navigator.openStudentTab(StudentTab.CHECKLIST)
                    navigator.navigate(StudentTaskDetails(id)) { launchSingleTop = true }
                }
            }
            onReminderOpened()
        } else if (!classroomBusy && coursePrompt != null && shownCoursePrompt != coursePrompt) {
            shownCoursePrompt = coursePrompt
            navigator.navigate(StudentCourseSelection) { launchSingleTop = true }
        }
    }

    Scaffold(
        Modifier.safeDrawingPadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            if (!keyboardOpen && tab != null) {
                RoleTabBar(StudentTab.entries, tab, navigator::openStudentTab) { editingTask.value = true }
            }
        },
    ) { padding ->
        NavHost(
            navigator, startDestination = StudentFlow,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
        ) {
            studentNavigation(navigator, model, connect, editingTask)
        }
    }
    if (editingTask.value && tab != null && tab != StudentTab.CHECKLIST) {
        val state by model.state.collectAsStateWithLifecycle()
        (state as? StudentUiState.Ready)?.let { ready ->
            TaskEditor(
                null, ready.data.classes, null, model,
                onDismiss = { editingTask.value = false },
                onSaved = { editingTask.value = false },
            )
        }
    }
}

@Composable
private fun Welcome(onContinue: (Boolean) -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding().fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.study_notification_icon), null, Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.welcome_description), textAlign = TextAlign.Center)
                Spacer(Modifier.height(30.dp))
                Button({ onContinue(true) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.welcome_google)) }
                OutlinedButton({ onContinue(false) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.welcome_offline)) }
            }
        }
    }
}
