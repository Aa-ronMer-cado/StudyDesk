package com.tallyo.android.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tallyo.android.ui.student.dashboard.StudentViewModel
import com.tallyo.android.ui.theme.Cream
import com.tallyo.android.ui.theme.DashboardBackground

internal const val RoleTransitionMillis = 140

@Composable
internal fun TallyOApp(model: StudentViewModel = viewModel()) {
    val navigator = rememberNavController()
    val entry by navigator.currentBackStackEntryAsState()
    val tab = entry?.destination.studentTab()
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        Modifier.safeDrawingPadding(),
        containerColor = if (tab == StudentTab.PROFILE) Cream else DashboardBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!keyboardOpen && tab != null) {
                RoleTabBar(StudentTab.entries, tab, navigator::openStudentTab)
            }
        },
    ) { padding ->
        NavHost(
            navigator, startDestination = StudentFlow,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
        ) {
            studentNavigation(navigator, model)
        }
    }
}
