package com.studydesk.android

import android.graphics.Color
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studydesk.android.reminders.ReminderOpenAction
import com.studydesk.android.ui.navigation.TallyOApp
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.theme.TallyTheme

class MainActivity : ComponentActivity() {
    private var reminderTarget by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) acceptReminder(intent)
        setContent {
            val model: StudentViewModel = viewModel()
            val lightMode by model.lightMode.collectAsStateWithLifecycle()
            val darkTheme = lightMode?.not() ?: isSystemInDarkTheme()
            LaunchedEffect(darkTheme) {
                val bars = if (darkTheme) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            TallyTheme(darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TallyOApp(reminderTarget = reminderTarget, onReminderOpened = { reminderTarget = null }, model = model)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        acceptReminder(intent)
    }

    private fun acceptReminder(intent: Intent) {
        if (intent.action == ReminderOpenAction && intent.data?.scheme == "studydesk-reminder") {
            reminderTarget = intent.data?.lastPathSegment
        }
    }
}
