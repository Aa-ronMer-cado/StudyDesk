package com.tallyo.android.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.tallyo.android.R
import com.tallyo.android.ui.student.classes.StudentClassesScreen
import com.tallyo.android.ui.student.dashboard.StudentDashboardScreen
import com.tallyo.android.ui.student.dashboard.StudentViewModel
import com.tallyo.android.ui.student.profile.StudentProfileScreen
import kotlinx.serialization.Serializable

@Serializable internal data object StudentFlow
@Serializable internal data object StudentDashboard
@Serializable internal data object StudentClasses
@Serializable internal data object StudentProfile

internal enum class StudentTab(
    override val title: Int,
    override val icon: Int,
    val route: Any,
) : RoleTab {
    HOME(R.string.home, R.drawable.dashboard_home, StudentDashboard),
    CLASSES(R.string.classes, R.drawable.dashboard_classes, StudentClasses),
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
) {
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
            )
        }
        composable<StudentClasses> {
            StudentClassesScreen(model) { navigator.popBackStack() }
        }
        composable<StudentProfile> { StudentProfileScreen(model) }
    }
}
