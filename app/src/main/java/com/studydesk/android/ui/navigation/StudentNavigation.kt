package com.studydesk.android.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.MutableState
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.studydesk.android.R
import com.studydesk.android.ui.student.classes.StudentClassesScreen
import com.studydesk.android.ui.student.classes.ClassDetailsScreen
import com.studydesk.android.ui.student.checklist.ChecklistScreen
import com.studydesk.android.ui.student.checklist.TaskDetailsScreen
import com.studydesk.android.ui.student.dashboard.StudentDashboardScreen
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.student.profile.StudentProfileScreen
import com.studydesk.android.ui.student.profile.CourseLinksScreen
import com.studydesk.android.ui.student.profile.CourseSelectionScreen
import com.studydesk.android.ui.student.profile.ReminderSettingsScreen
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable internal data object StudentFlow
@Serializable internal data object StudentDashboard
@Serializable internal data object StudentClasses
@Serializable internal data object StudentProfile
@Serializable internal data object StudentChecklist
@Serializable internal data object StudentReminders
@Serializable internal data object StudentCourseLinks
@Serializable internal data object StudentCourseSelection
@Serializable internal data class StudentClassDetails(val id: Long)
@Serializable internal data class StudentTaskDetails(val id: String)

internal enum class StudentTab(
    override val title: Int,
    override val icon: Int,
    val route: Any,
) : RoleTab {
    HOME(R.string.home, R.drawable.dashboard_home, StudentDashboard),
    CLASSES(R.string.classes, R.drawable.dashboard_classes, StudentClasses),
    CHECKLIST(R.string.checklist, R.drawable.study_checklist_icon, StudentChecklist),
    PROFILE(R.string.profile, R.drawable.dashboard_profile, StudentProfile),
}

internal fun NavDestination?.studentTab(): StudentTab? =
    StudentTab.entries.firstOrNull { this?.hasRoute(it.route::class) == true }

internal fun NavHostController.openStudentTab(tab: StudentTab) {
    if (currentDestination?.hasRoute(tab.route::class) == true) return
    navigate(tab.route) {
        popUpTo<StudentDashboard>()
        launchSingleTop = true
    }
}

private fun NavDestination.isInStudentFlow() = hierarchy.any { it.hasRoute<StudentFlow>() }

internal fun NavGraphBuilder.studentNavigation(
    navigator: NavHostController,
    model: StudentViewModel,
    onConnect: () -> Unit,
    editingTask: MutableState<Boolean>,
) {
    val back: () -> Unit = { navigator.popBackStack() }
    val onSubject: (Long) -> Unit = { navigator.navigate(StudentClassDetails(it)) }
    val onTask: (String) -> Unit = { navigator.navigate(StudentTaskDetails(it)) }
    val onReminders: () -> Unit = { navigator.navigate(StudentReminders) }
    navigation<StudentFlow>(
        startDestination = StudentDashboard,
        enterTransition = {
            if (initialState.destination.isInStudentFlow()) fadeIn(tween(RoleTransitionMillis)) else null
        },
        exitTransition = {
            if (targetState.destination.isInStudentFlow()) fadeOut(tween(RoleTransitionMillis)) else null
        },
    ) {
        composable<StudentDashboard> {
            StudentDashboardScreen(
                model,
                onClasses = { navigator.openStudentTab(StudentTab.CLASSES) },
                onChecklist = { navigator.openStudentTab(StudentTab.CHECKLIST) },
                onReminders = onReminders,
                onSubject = onSubject,
                onTask = onTask,
                onAddTask = { editingTask.value = true },
                onProfile = { navigator.openStudentTab(StudentTab.PROFILE) },
                onConnect = onConnect,
            )
        }
        composable<StudentClasses> {
            StudentClassesScreen(model, back, onSubject) { navigator.openStudentTab(StudentTab.PROFILE) }
        }
        composable<StudentChecklist> {
            ChecklistScreen(model, onTask, editingTask.value, onDismissEditor = { editingTask.value = false })
        }
        composable<StudentProfile> {
            StudentProfileScreen(
                model, onConnect,
                onCourses = { navigator.navigate(StudentCourseLinks) },
                onSelectCourses = { navigator.navigate(StudentCourseSelection) { launchSingleTop = true } },
                onReminders = onReminders,
            )
        }
        composable<StudentClassDetails> {
            ClassDetailsScreen(model, it.toRoute<StudentClassDetails>().id, back)
        }
        composable<StudentTaskDetails> {
            TaskDetailsScreen(model, it.toRoute<StudentTaskDetails>().id, back)
        }
        composable<StudentCourseLinks> { CourseLinksScreen(model, back) }
        composable<StudentCourseSelection> {
            CourseSelectionScreen(model, onBack = back, onSaved = {
                if (navigator.currentDestination?.hasRoute<StudentCourseSelection>() == true) back()
            })
        }
        composable<StudentReminders> { ReminderSettingsScreen(model, back) }
    }
}
