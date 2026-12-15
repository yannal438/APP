package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_SCHOOL_SUBJECTS
import com.example.data.Family
import com.example.data.HomeworkTask
import com.example.data.UserProfile
import com.example.data.WeeklyGoal
import com.example.reminders.ReminderScheduler
import com.example.reminders.ReminderWorker
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.AnimatedRoundedProgressBar
import com.example.ui.components.DateFormatters
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.subjectAccentColor
import kotlinx.coroutines.delay

@Composable
fun GoalsScreen(
    goals: List<WeeklyGoal>,
    onOpenAddGoal: () -> Unit,
    onStepGoal: (WeeklyGoal, Int) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Objectifs de la semaine", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${goals.count { it.completed }}/${goals.size} accomplis",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onOpenAddGoal,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("goals_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Objectif")
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text("Aucun objectif cette semaine", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Fixez des objectifs simples (ex : 4 séances de lecture, réviser l'anglais 3 fois) avec un mot d'encouragement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                val completedGoals = goals.count { it.completed }
                val totalRatio = completedGoals.toFloat() / goals.size.toFloat()
                StaggeredEntrance(delayMillis = 40) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedCircularProgressRing(
                                targetProgress = totalRatio,
                                centerText = "$completedGoals/${goals.size}",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.surface,
                                size = 58.dp,
                                strokeWidth = 6.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (completedGoals == goals.size) {
                                        "Semaine réussie !"
                                    } else {
                                        "Cap sur la semaine"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (completedGoals == goals.size) {
                                        "Tous les objectifs familiaux sont validés."
                                    } else {
                                        "${goals.size - completedGoals} objectif(s) en cours de progression"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            items(goals, key = { it.id }) { goal ->
                val ratio = if (goal.targetCount > 0) {
                    (goal.currentCount.toFloat() / goal.targetCount.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val cardContainer by animateColorAsState(
                    targetValue = if (goal.completed) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.32f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    label = "goal_card_container"
                )
                val starScale by animateFloatAsState(
                    targetValue = if (goal.completed) 1.15f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "goal_star_scale"
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = cardContainer),
                    shape = MaterialTheme.shapes.large,
                    border = if (goal.completed) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${goal.weekLabel} • ${goal.subject}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (goal.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                    )
                                    if (goal.completed) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Accompli ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            IconButton(
                                onClick = { onDeleteGoal(goal.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Supprimer l'objectif"
                                )
                            }
                        }

                        AnimatedRoundedProgressBar(
                            targetProgress = ratio,
                            color = if (goal.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            height = 10.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${goal.currentCount} / ${goal.targetCount} séances",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = { onStepGoal(goal, -1) },
                                    enabled = goal.currentCount > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Retirer 1 séance")
                                }
                                FilledTonalButton(
                                    onClick = { onStepGoal(goal, 1) },
                                    enabled = goal.currentCount < goal.targetCount,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("goal_increment_${goal.id}")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+1")
                                }
                            }
                        }

                        if (!goal.rewardNote.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .scale(starScale)
                                    )
                                    Text(
                                        text = goal.rewardNote,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersAndFamilyScreen(
    family: Family,
    profile: UserProfile?,
    homeworks: List<HomeworkTask>,
    goals: List<WeeklyGoal>,
    onUpdateReminderSettings: (
        enabled: Boolean,
        hour: Int,
        minute: Int,
        deadlineAlertsEnabled: Boolean,
        advanceReminderHours: Int
    ) -> Unit,
    onOpenAddSubject: () -> Unit,
    onRemoveCustomSubject: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val enabled = profile?.remindersEnabled ?: true
    val hour = (profile?.reminderHour ?: 17L).toInt()
    val minute = (profile?.reminderMinute ?: 30L).toInt()
    val deadlineAlertsEnabled = profile?.deadlineAlertsEnabled ?: true
    val advanceHours = (profile?.advanceReminderHours ?: 24L).toInt()

    val pendingHomeworks = remember(homeworks) {
        homeworks.filter { !it.completed }.sortedBy { it.dueDateMillis }
    }

    var hasNotifPermission by remember {
        mutableStateOf(ReminderWorker.hasNotificationPermission(context))
    }

    val pendingTestAfterGrant = remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            if (enabled) {
                ReminderScheduler.scheduleDailyReminder(context, family.id, family.studentName, hour, minute)
            }
            ReminderScheduler.scheduleHomeworkDeadlineReminders(
                context = context,
                familyId = family.id,
                studentName = family.studentName,
                homeworks = homeworks,
                deadlineAlertsEnabled = deadlineAlertsEnabled,
                advanceHours = advanceHours
            )
            if (pendingTestAfterGrant.value) {
                pendingTestAfterGrant.value = false
                ReminderScheduler.sendInstantReminderPreview(
                    context = context,
                    pendingHomeworks = pendingHomeworks,
                    activeGoals = goals.count { !it.completed },
                    studentName = family.studentName
                )
            }
            onShowMessage("Notifications autorisées et rappels programmés !")
        } else {
            pendingTestAfterGrant.value = false
            onShowMessage("Permission de notification refusée sur cet appareil.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Rappels & Matières", style = MaterialTheme.typography.headlineSmall)
        }

        // Automatic Reminders & Homework Deadline Notifications Card
        item {
            StaggeredEntrance(delayMillis = 40) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Daily summary toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("Rappel automatique quotidien", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Résumé des devoirs à rendre et des objectifs du jour",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { checked ->
                                    onUpdateReminderSettings(checked, hour, minute, deadlineAlertsEnabled, advanceHours)
                                    if (checked) {
                                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            ReminderScheduler.scheduleDailyReminder(context, family.id, family.studentName, hour, minute)
                                        }
                                    } else {
                                        ReminderScheduler.cancelDailyReminder(context)
                                    }
                                },
                                modifier = Modifier.testTag("reminders_toggle_switch")
                            )
                        }

                        AnimatedVisibility(
                            visible = enabled,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Heure du bilan quotidien", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(16 to 30, 17 to 0, 17 to 30, 18 to 0, 18 to 30, 19 to 0, 20 to 0).forEach { (h, m) ->
                                        val isSelected = hour == h && minute == m
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                onUpdateReminderSettings(true, h, m, deadlineAlertsEnabled, advanceHours)
                                                ReminderScheduler.scheduleDailyReminder(context, family.id, family.studentName, h, m)
                                            },
                                            label = { Text("%02d:%02d".format(h, m)) }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Per-homework deadline alerts toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text("Alertes avant échéance", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Notification automatique pour chaque devoir non terminé",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = deadlineAlertsEnabled,
                                onCheckedChange = { checked ->
                                    onUpdateReminderSettings(enabled, hour, minute, checked, advanceHours)
                                    if (checked && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        ReminderScheduler.scheduleHomeworkDeadlineReminders(
                                            context = context,
                                            familyId = family.id,
                                            studentName = family.studentName,
                                            homeworks = homeworks,
                                            deadlineAlertsEnabled = checked,
                                            advanceHours = advanceHours
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("deadline_alerts_switch")
                            )
                        }

                        AnimatedVisibility(
                            visible = deadlineAlertsEnabled,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Délai avant la date limite", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        2 to "2 h avant",
                                        12 to "12 h avant",
                                        24 to "Veille (24 h)",
                                        48 to "2 jours avant"
                                    ).forEach { (h, label) ->
                                        FilterChip(
                                            selected = advanceHours == h,
                                            onClick = {
                                                onUpdateReminderSettings(enabled, hour, minute, true, h)
                                                ReminderScheduler.scheduleHomeworkDeadlineReminders(
                                                    context = context,
                                                    familyId = family.id,
                                                    studentName = family.studentName,
                                                    homeworks = homeworks,
                                                    deadlineAlertsEnabled = true,
                                                    advanceHours = h
                                                )
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }

                    // Upcoming scheduled homework notifications preview
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Prochains devoirs surveillés (${pendingHomeworks.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (pendingHomeworks.isEmpty()) {
                                Text(
                                    text = "Aucun devoir en attente à notifier.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                pendingHomeworks.take(3).forEach { hw ->
                                    val (dueLabel, isLate) = DateFormatters.formatDueBadge(hw.dueDateMillis)
                                    val dueTime = DateFormatters.formatShortTime(hw.dueDateMillis)
                                    Text(
                                        text = "• ${hw.subject} : ${hw.title} ($dueLabel à $dueTime)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isLate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingTestAfterGrant.value = true
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ReminderScheduler.sendInstantReminderPreview(
                                    context = context,
                                    pendingHomeworks = pendingHomeworks,
                                    activeGoals = goals.count { !it.completed },
                                    studentName = family.studentName
                                )
                                onShowMessage("Notification des devoirs envoyée !")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_reminder_button")
                    ) {
                        Text("Envoyer un rappel des devoirs maintenant")
                    }
                }
            }
            }
        }

        // Custom School Subjects Card
        item {
            val defaultLower = remember { DEFAULT_SCHOOL_SUBJECTS.map { it.lowercase() }.toSet() }
            StaggeredEntrance(delayMillis = 90) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subjects_management_card")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("Matières du foyer", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Ajoutez vos propres matières pour les devoirs et les notes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onOpenAddSubject,
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("reminders_add_subject_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ajouter")
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            family.allSubjects.forEach { subject ->
                                val isCustom = subject.lowercase() !in defaultLower
                                val accent = subjectAccentColor(subject)
                                InputChip(
                                    selected = false,
                                    onClick = {
                                        if (isCustom) onRemoveCustomSubject(subject)
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    },
                                    trailingIcon = if (isCustom) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Retirer $subject",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text(subject) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Family Sharing & Multi-Device Sync Card
        item {
            var copiedRecently by remember { mutableStateOf(false) }
            LaunchedEffect(copiedRecently) {
                if (copiedRecently) {
                    delay(2000)
                    copiedRecently = false
                }
            }

            StaggeredEntrance(delayMillis = 140) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Column {
                                Text("Partage familial temps réel", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${family.name} • Élève(s) : ${family.allChildren.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "Utilisez ce code sur le téléphone du second parent ou sur l'ordinateur/tablette de l'élève pour synchroniser instantanément devoirs, notes et objectifs :",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = family.inviteCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilledTonalButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(family.inviteCode))
                                        copiedRecently = true
                                        onShowMessage("Code foyer ${family.inviteCode} copié !")
                                    },
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("copy_invite_code_button")
                                ) {
                                    Icon(
                                        imageVector = if (copiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (copiedRecently) "Copié !" else "Copier")
                                }
                            }
                        }

                        Text(
                            text = "${family.memberUids.size} compte(s) Google connecté(s) à ce foyer.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

