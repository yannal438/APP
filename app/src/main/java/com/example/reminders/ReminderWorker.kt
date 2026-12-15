package com.example.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.AppTab
import com.example.data.HomeworkTask
import com.example.data.OperationType
import com.example.data.WeeklyGoal
import com.example.data.handleFirestoreError
import com.example.ui.components.DateFormatters
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid
        val familyId = inputData.getString(KEY_FAMILY_ID)
        if (uid.isNullOrBlank() || familyId.isNullOrBlank()) {
            return Result.success()
        }

        val studentName = inputData.getString(KEY_STUDENT_NAME).orEmpty().ifBlank { "l'élève" }
        ReminderScheduler.ensureNotificationChannel(applicationContext)

        return try {
            val db = FirebaseFirestore.getInstance(
                applicationContext.getString(R.string.firestore_database_id)
            )
            val hwSnap = db.collection("homeworks")
                .whereEqualTo("familyId", familyId)
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val pendingHomeworks = hwSnap.toObjects(
                HomeworkTask::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { !it.completed }

            val goalsSnap = db.collection("weekly_goals")
                .whereEqualTo("familyId", familyId)
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val activeGoals = goalsSnap.toObjects(
                WeeklyGoal::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).count { !it.completed }

            if (pendingHomeworks.isNotEmpty() || activeGoals > 0) {
                postReminderNotification(
                    context = applicationContext,
                    pendingHomeworks = pendingHomeworks,
                    activeGoals = activeGoals,
                    studentName = studentName
                )
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "homeworks")
            Result.retry()
        }
    }

    companion object {
        const val KEY_FAMILY_ID = "family_id"
        const val KEY_STUDENT_NAME = "student_name"
        const val EXTRA_TARGET_TAB = "extra_target_tab"
        private const val SUMMARY_NOTIFICATION_ID = 1042

        fun hasNotificationPermission(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }

        private fun createHomeworksPendingIntent(context: Context, requestCode: Int): PendingIntent {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TARGET_TAB, AppTab.HOMEWORKS.name)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun postReminderNotification(
            context: Context,
            pendingHomeworks: List<HomeworkTask>,
            activeGoals: Int,
            studentName: String
        ) {
            if (!hasNotificationPermission(context)) return
            ReminderScheduler.ensureNotificationChannel(context)

            val sortedPending = pendingHomeworks.sortedBy { it.dueDateMillis }
            val endOfTomorrowMillis = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val dueSoon = sortedPending.filter { it.dueDateMillis <= endOfTomorrowMillis }
            val title = when {
                dueSoon.isNotEmpty() -> {
                    val count = dueSoon.size
                    "$count devoir${if (count > 1) "s" else ""} à rendre bientôt"
                }
                sortedPending.isNotEmpty() -> {
                    "${sortedPending.size} devoir${if (sortedPending.size > 1) "s" else ""} en cours"
                }
                else -> "Rappel ScoFamille"
            }

            val summaryParts = buildList {
                if (sortedPending.isNotEmpty()) {
                    add("${sortedPending.size} devoir${if (sortedPending.size > 1) "s" else ""}")
                }
                if (activeGoals > 0) {
                    add("$activeGoals objectif${if (activeGoals > 1) "s" else ""}")
                }
            }

            val summaryText = if (summaryParts.isEmpty()) {
                "Bravo $studentName ! Tous les devoirs sont à jour."
            } else {
                "Pour $studentName : ${summaryParts.joinToString(" et ")}."
            }

            val inboxStyle = NotificationCompat.InboxStyle()
                .setBigContentTitle(title)
                .setSummaryText("Foyer $studentName")

            val previewItems = (if (dueSoon.isNotEmpty()) dueSoon else sortedPending).take(4)
            previewItems.forEach { hw ->
                val (dueLabel, _) = DateFormatters.formatDueBadge(hw.dueDateMillis)
                inboxStyle.addLine("• ${hw.subject} : ${hw.title} ($dueLabel)")
            }
            if (sortedPending.size > previewItems.size) {
                inboxStyle.addLine("… et ${sortedPending.size - previewItems.size} autre(s) devoir(s)")
            }
            if (activeGoals > 0) {
                inboxStyle.addLine("Objectifs actifs : $activeGoals cette semaine")
            }

            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(summaryText)
                .setStyle(inboxStyle)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(createHomeworksPendingIntent(context, 1001))
                .build()

            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, notification)
        }

        fun postDeadlineNotification(
            context: Context,
            homeworkId: String,
            subject: String,
            title: String,
            dueMillis: Long,
            studentName: String
        ) {
            if (!hasNotificationPermission(context)) return
            ReminderScheduler.ensureNotificationChannel(context)

            val (dueLabel, isLate) = DateFormatters.formatDueBadge(dueMillis)
            val dueTime = DateFormatters.formatShortTime(dueMillis)
            val notifTitle = if (isLate) {
                "Devoir en retard • $subject"
            } else {
                "Devoir à rendre ($dueLabel) • $subject"
            }
            val notifBody = "$title — Pour $studentName (échéance : $dueLabel à $dueTime)."
            val notificationId = 2000 + (homeworkId.hashCode() and 0x0FFF)

            val notification = NotificationCompat.Builder(context, ReminderScheduler.DEADLINE_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(notifTitle)
                .setContentText(notifBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(notifBody))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(createHomeworksPendingIntent(context, notificationId))
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

class HomeworkDeadlineWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        val homeworkId = inputData.getString(KEY_HOMEWORK_ID) ?: return Result.success()
        val studentName = inputData.getString(ReminderWorker.KEY_STUDENT_NAME).orEmpty().ifBlank { "l'élève" }
        val fallbackSubject = inputData.getString(KEY_SUBJECT).orEmpty().ifBlank { "Devoir" }
        val fallbackTitle = inputData.getString(KEY_TITLE).orEmpty().ifBlank { "Tâche à rendre" }
        val fallbackDueMillis = inputData.getLong(KEY_DUE_MILLIS, System.currentTimeMillis())

        return try {
            val db = FirebaseFirestore.getInstance(
                applicationContext.getString(R.string.firestore_database_id)
            )
            val snap = db.collection("homeworks").document(homeworkId).get().await()
            if (!snap.exists()) return Result.success()

            val hw = snap.toObject(
                HomeworkTask::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (hw != null && !hw.completed && uid in hw.memberUids) {
                ReminderWorker.postDeadlineNotification(
                    context = applicationContext,
                    homeworkId = homeworkId,
                    subject = hw.subject.ifBlank { fallbackSubject },
                    title = hw.title.ifBlank { fallbackTitle },
                    dueMillis = hw.dueDateMillis.takeIf { it > 0L } ?: fallbackDueMillis,
                    studentName = studentName
                )
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "homeworks/$homeworkId")
            Result.retry()
        }
    }

    companion object {
        const val KEY_HOMEWORK_ID = "homework_id"
        const val KEY_SUBJECT = "hw_subject"
        const val KEY_TITLE = "hw_title"
        const val KEY_DUE_MILLIS = "hw_due_millis"
    }
}
