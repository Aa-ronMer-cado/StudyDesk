package com.studydesk.android.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.studydesk.android.MainActivity
import com.studydesk.android.R
import com.studydesk.android.data.classroom.ClassroomSync
import com.studydesk.android.data.local.TallyDatabase
import com.studydesk.android.data.repository.StudentRepository
import com.studydesk.android.ui.student.dashboard.classMeetings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

internal data class ReminderSettings(
    val classes: Boolean = false,
    val tasks: Boolean = false,
    val classLead: Int = 15,
    val taskLead: Int = 15,
)

private data class Reminder(
    val key: String,
    val destination: String,
    val channel: String,
    val title: String,
    val message: String,
    val trigger: Instant,
)

internal class Reminders private constructor(private val context: Context) {
    private val preferences = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val scheduled = context.getSharedPreferences("reminder_alarms", Context.MODE_PRIVATE)
    private val delivered = context.getSharedPreferences("reminder_deliveries", Context.MODE_PRIVATE)
    private val alarm = context.getSystemService(AlarmManager::class.java)
    private val lock = Mutex()
    private val mutableSettings = MutableStateFlow(ReminderSettings(
        classes = preferences.getBoolean("classes", false),
        tasks = preferences.getBoolean("tasks", false),
        classLead = preferences.getInt("classLead", 15),
        taskLead = preferences.getInt("taskLead", 15),
    ))
    val settings = mutableSettings.asStateFlow()

    fun exactAllowed() = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()

    fun notificationsAllowed() = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED)

    suspend fun save(change: (ReminderSettings) -> ReminderSettings) = lock.withLock {
        val settings = change(mutableSettings.value)
        require(settings.classLead in 0..1440 && settings.taskLead in 0..1440)
        preferences.edit().putBoolean("classes", settings.classes).putBoolean("tasks", settings.tasks)
            .putInt("classLead", settings.classLead).putInt("taskLead", settings.taskLead).apply()
        mutableSettings.value = settings
        rebuild()
    }

    suspend fun reconcile() = lock.withLock { rebuild() }

    private suspend fun candidates(after: Instant): List<Reminder> = buildList {
        val settings = settings.value
        if (settings.classes) {
            val classes = StudentRepository(context).data.first().classMeetings()
            classes.forEach { (subject, meeting) ->
                add(Reminder(
                    "class/" + subject.id + "/" + meeting.weekday + "/" + meeting.startsAt,
                    "class/" + subject.id,
                    ClassChannel, subject.code + " · " + subject.name,
                    context.getString(R.string.reminder_class_message),
                    nextClassReminder(after.minusSeconds(settings.classLead * 60L),
                        meeting.weekday, meeting.startsAt, settings.classLead),
                ))
            }
        }
        if (settings.tasks) {
            val classroom = ClassroomSync.get(context).status.value
            val tasks = TallyDatabase.get(context).studyTaskDao()
                .observeTasks(classroom.accountId, classroom.trackedCourseIds.orEmpty().toList()).first()
            tasks.forEach { task ->
                val at = taskReminder(after, task.dueAt, task.completed, settings.taskLead)
                if (at != null) add(Reminder(
                    "task/" + task.id, "task/" + task.id,
                    TaskChannel, task.title, task.subjectName.ifBlank { context.getString(R.string.task_reminders) }, at,
                ))
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private suspend fun rebuild() {
        val now = Instant.now()
        val desired = if (exactAllowed() && notificationsAllowed()) {
            candidates(now).map { reminder ->
                if (reminder.channel == ClassChannel &&
                    delivered.getLong(reminder.key, 0) == reminder.trigger.toEpochMilli()) {
                    reminder.copy(trigger = reminder.trigger.atZone(CampusTimeZone).plusWeeks(1).toInstant())
                } else reminder
            }.associateBy(Reminder::key)
        } else {
            emptyMap()
        }
        val before = scheduled.all
        val edit = scheduled.edit()
        val expired = delivered.edit()
        for (key in before.keys - desired.keys) {
            pendingAlarm(key, PendingIntent.FLAG_NO_CREATE)?.let(alarm::cancel)
            NotificationManagerCompat.from(context).cancel(key, 1)
            edit.remove(key)
            expired.remove(key)
        }
        expired.apply()
        for ((key, reminder) in desired) {
            val trigger = reminder.trigger.toEpochMilli()
            if (delivered.getLong(key, 0) == trigger) continue
            val intent = requireNotNull(pendingAlarm(key, PendingIntent.FLAG_UPDATE_CURRENT, trigger))
            try {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, maxOf(trigger, now.toEpochMilli() + 1), intent)
                if (before[key] != null && before[key] != trigger) {
                    NotificationManagerCompat.from(context).cancel(key, 1)
                }
                edit.putLong(key, trigger)
            } catch (_: SecurityException) {
                edit.remove(key)
            }
        }
        edit.apply()
    }

    private fun pendingAlarm(key: String, flag: Int, trigger: Long = 0) = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java).setAction(AlarmAction)
            .setData(Uri.Builder().scheme("studydesk-alarm").appendPath(key).build())
            .putExtra(TriggerExtra, trigger),
        flag or PendingIntent.FLAG_IMMUTABLE,
    )

    @SuppressLint("MissingPermission")
    suspend fun deliver(key: String, trigger: Long) = lock.withLock {
        if (scheduled.getLong(key, 0) != trigger || delivered.getLong(key, 0) == trigger) return@withLock
        val at = Instant.ofEpochMilli(trigger)
        val reminder = candidates(at.minusMillis(1)).firstOrNull { it.key == key && it.trigger == at }
        val lead = if (key.startsWith("class/")) settings.value.classLead else settings.value.taskLead
        if (reminder != null && Instant.now() < at.plusSeconds(lead * 60L + 1800) && notificationsAllowed()) {
            val target = Intent(context, MainActivity::class.java).setAction(ReminderOpenAction)
                .setData(Uri.Builder().scheme("studydesk-reminder").appendPath(reminder.destination).build())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val tap = PendingIntent.getActivity(context, 0, target,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            createChannels()
            val notification = NotificationCompat.Builder(context, reminder.channel)
                .setSmallIcon(R.drawable.study_notification_icon)
                .setContentTitle(reminder.title)
                .setContentText(reminder.message)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(tap)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(key, 1, notification)
            } catch (_: SecurityException) {
                // Notification permission can change between the check and delivery.
            }
        }
        delivered.edit().putLong(key, trigger).apply()
        if (key.startsWith("class/")) {
            scheduled.edit().remove(key).apply()
            rebuild()
        }
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannels(listOf(
                NotificationChannel(ClassChannel, context.getString(R.string.class_reminders), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(TaskChannel, context.getString(R.string.task_reminders), NotificationManager.IMPORTANCE_DEFAULT),
            ))
        }
    }

    companion object {
        private const val ClassChannel = "class_reminders"
        private const val TaskChannel = "task_reminders"
        @Volatile private var instance: Reminders? = null

        fun get(context: Context): Reminders = instance ?: synchronized(this) {
            instance ?: Reminders(context.applicationContext).also { instance = it }
        }
    }
}

internal const val ReminderOpenAction = "com.tallyo.android.OPEN_REMINDER"
private const val AlarmAction = "com.tallyo.android.REMINDER"
private const val TriggerExtra = "trigger"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val reminders = Reminders.get(context)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == AlarmAction) {
                    val key = intent.data?.lastPathSegment ?: return@launch
                    reminders.deliver(key, intent.getLongExtra(TriggerExtra, 0))
                } else {
                    reminders.reconcile()
                }
            } finally {
                result.finish()
            }
        }
    }
}
