package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.R
import com.example.data.HomeworkTask
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_ID = "scofamille_daily_reminders"
    const val DEADLINE_CHANNEL_ID = "scofamille_homework_deadlines"
    private const val UNIQUE_WORK_NAME = "scofamille_daily_reminder_work"
    private const val PREFS_NAME = "scofamille_deadline_notified"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val dailyChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
            }
            val deadlineChannel = NotificationChannel(
                DEADLINE_CHANNEL_ID,
                context.getString(R.string.deadline_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.deadline_channel_desc)
            }
            manager.createNotificationChannel(dailyChannel)
            manager.createNotificationChannel(deadlineChannel)
        }
    }

    fun scheduleDailyReminder(
        context: Context,
        familyId: String,
        studentName: String,
        hour: Int,
        minute: Int
    ) {
        if (familyId.isBlank()) return
        ensureNotificationChannel(context)

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val initialDelayMillis = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)

        val inputData = Data.Builder()
            .putString(ReminderWorker.KEY_FAMILY_ID, familyId)
            .putString(ReminderWorker.KEY_STUDENT_NAME, studentName)
            .build()

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
    }

    fun cancelDailyReminder(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun scheduleHomeworkDeadlineReminders(
        context: Context,
        familyId: String,
        studentName: String,
        homeworks: List<HomeworkTask>,
        deadlineAlertsEnabled: Boolean,
        advanceHours: Int
    ) {
        if (familyId.isBlank()) return
        ensureNotificationChannel(context)
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val safeAdvanceMillis = advanceHours.coerceIn(1, 72) * 3_600_000L

        homeworks.forEach { hw ->
            if (hw.id.isBlank()) return@forEach
            val uniqueWorkName = "hw_deadline_${hw.id}"
            if (!deadlineAlertsEnabled || hw.completed) {
                workManager.cancelUniqueWork(uniqueWorkName)
                return@forEach
            }

            val triggerAtMillis = hw.dueDateMillis - safeAdvanceMillis
            val delayMillis = triggerAtMillis - now
            val notifKey = "${hw.id}_${hw.dueDateMillis}_$advanceHours"

            if (delayMillis > 30_000L) {
                val data = Data.Builder()
                    .putString(HomeworkDeadlineWorker.KEY_HOMEWORK_ID, hw.id)
                    .putString(ReminderWorker.KEY_STUDENT_NAME, studentName)
                    .putString(HomeworkDeadlineWorker.KEY_SUBJECT, hw.subject)
                    .putString(HomeworkDeadlineWorker.KEY_TITLE, hw.title)
                    .putLong(HomeworkDeadlineWorker.KEY_DUE_MILLIS, hw.dueDateMillis)
                    .build()

                val request = OneTimeWorkRequestBuilder<HomeworkDeadlineWorker>()
                    .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                    .setInputData(data)
                    .build()

                workManager.enqueueUniqueWork(
                    uniqueWorkName,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            } else {
                // Due within the reminder window (or recently overdue): trigger once if not already sent
                workManager.cancelUniqueWork(uniqueWorkName)
                val withinWindow = hw.dueDateMillis >= now - 48 * 3_600_000L
                if (withinWindow && !prefs.getBoolean(notifKey, false)) {
                    if (ReminderWorker.hasNotificationPermission(appContext)) {
                        ReminderWorker.postDeadlineNotification(
                            context = appContext,
                            homeworkId = hw.id,
                            subject = hw.subject,
                            title = hw.title,
                            dueMillis = hw.dueDateMillis,
                            studentName = studentName
                        )
                        prefs.edit().putBoolean(notifKey, true).apply()
                    }
                }
            }
        }
    }

    fun sendInstantReminderPreview(
        context: Context,
        pendingHomeworks: List<HomeworkTask>,
        activeGoals: Int,
        studentName: String
    ) {
        ReminderWorker.postReminderNotification(
            context = context,
            pendingHomeworks = pendingHomeworks,
            activeGoals = activeGoals,
            studentName = studentName
        )
    }
}
