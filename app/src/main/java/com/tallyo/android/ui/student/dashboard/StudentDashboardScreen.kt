package com.tallyo.android.ui.student.dashboard

import androidx.compose.foundation.layout.*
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
import com.tallyo.android.R
import com.tallyo.android.ui.components.Caption
import com.tallyo.android.ui.components.DashboardGreeting
import com.tallyo.android.ui.components.DashboardHeading
import com.tallyo.android.ui.components.DashboardHomeContent
import com.tallyo.android.ui.components.TodayClassDeck
import com.tallyo.android.ui.student.StudentAvatar
import com.tallyo.android.ui.student.StudentBody
import com.tallyo.android.ui.student.StudentBrandHeader
import com.tallyo.android.ui.theme.DashboardBackground
import com.tallyo.android.ui.theme.DashboardText
import com.tallyo.android.ui.theme.Maroon
import com.tallyo.android.ui.theme.ScreenGutter

@Composable
internal fun StudentDashboardScreen(model: StudentViewModel, onClasses: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val today by model.schedule.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = DashboardBackground,
        topBar = { StudentBrandHeader() },
    ) { padding ->
        StudentBody(Modifier.padding(padding), state, model::retry) { ready ->
            val student = ready.data.student
            val schedule = today
            DashboardHomeContent(onClasses) { compact ->
                DashboardGreeting(
                    name = student?.name?.substringBefore(' '),
                    hour = schedule?.now?.hour,
                    classCount = schedule?.today?.size?.takeIf { student != null },
                    compact = compact,
                ) {
                    StudentAvatar(model, if (compact) 80.dp else 120.dp, R.drawable.dashboard_student_avatar)
                }
                val headingPadding = if (compact) 0.dp else 5.dp
                Row(
                    Modifier.fillMaxWidth().padding(start = 14.dp, end = 26.dp, top = headingPadding, bottom = headingPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DashboardHeading(stringResource(R.string.student_today_classes), Modifier.weight(1f))
                    TextButton(onClick = onClasses) {
                        Text(stringResource(R.string.view_all), color = Maroon, style = DashboardText, fontSize = 12.sp)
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
                    TodayClassDeck(schedule?.today.orEmpty(), compact = compact)
                }

            }
        }
    }
}
