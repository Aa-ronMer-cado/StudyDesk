package com.studydesk.android.ui.student.profile

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studydesk.android.R
import com.studydesk.android.ui.components.ScreenHeader
import com.studydesk.android.ui.student.dashboard.StudentViewModel
import com.studydesk.android.ui.theme.ScreenGutter

@Composable
internal fun ReminderSettingsScreen(model: StudentViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by model.reminders.settings.collectAsStateWithLifecycle()
    var notificationsAllowed by remember { mutableStateOf(model.reminders.notificationsAllowed()) }
    var exactAllowed by remember { mutableStateOf(model.reminders.exactAllowed()) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = model.reminders.notificationsAllowed()
        model.updateReminderAlarms()
    }
    fun requestNotifications() {
        if (!notificationsAllowed && Build.VERSION.SDK_INT >= 33) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = model.reminders.notificationsAllowed()
        exactAllowed = model.reminders.exactAllowed()
        model.updateReminderAlarms()
        onPauseOrDispose { }
    }
    Scaffold(topBar = { ScreenHeader(stringResource(R.string.notifications), onBack = onBack) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(ScreenGutter),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReminderOption(stringResource(R.string.class_reminders), settings.classes, settings.classLead,
                onToggle = { enabled ->
                    model.saveReminders { it.copy(classes = enabled) }
                    if (enabled) requestNotifications()
                }, onLead = { minutes -> model.saveReminders { it.copy(classLead = minutes) } })
            ReminderOption(stringResource(R.string.task_reminders), settings.tasks, settings.taskLead,
                onToggle = { enabled ->
                    model.saveReminders { it.copy(tasks = enabled) }
                    if (enabled) requestNotifications()
                }, onLead = { minutes -> model.saveReminders { it.copy(taskLead = minutes) } })
            if (settings.classes || settings.tasks) {
                if (!notificationsAllowed) {
                    Text(stringResource(R.string.reminder_notifications_disabled))
                    OutlinedButton({
                        val app = Uri.fromParts("package", context.packageName, null)
                        val intent = if (Build.VERSION.SDK_INT >= 26) {
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        } else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)
                        context.startActivity(intent)
                    }) { Text(stringResource(R.string.notification_settings)) }
                }
                if (!exactAllowed && Build.VERSION.SDK_INT >= 31) {
                    Text(stringResource(R.string.reminder_exact_disabled))
                    OutlinedButton({
                        val app = Uri.fromParts("package", context.packageName, null)
                        try {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app))
                        } catch (_: ActivityNotFoundException) {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                        }
                    }) { Text(stringResource(R.string.alarm_settings)) }
                }
            }
            Text(stringResource(R.string.reminder_timing_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ReminderOption(title: String, checked: Boolean, lead: Int, onToggle: (Boolean) -> Unit, onLead: (Int) -> Unit) {
    var changing by rememberSaveable { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked, onToggle, Modifier.semantics { contentDescription = title })
            }
            TextButton({ changing = true }) { Text(stringResource(R.string.reminder_minute_setting, lead)) }
        }
    }
    if (changing) {
        var minutes by rememberSaveable { mutableStateOf(lead.toString()) }
        val value = minutes.toIntOrNull()?.takeIf { it in 0..1440 }
        AlertDialog(
            onDismissRequest = { changing = false },
            title = { Text(title) },
            text = { OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                isError = minutes.isNotEmpty() && value == null,
                label = { Text(stringResource(R.string.reminder_lead_label)) }) },
            confirmButton = { TextButton({ onLead(requireNotNull(value)); changing = false }, enabled = value != null) {
                Text(stringResource(R.string.save))
            } },
            dismissButton = { TextButton({ changing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
